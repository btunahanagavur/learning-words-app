import assert from 'node:assert/strict';
import test from 'node:test';
import worker, { resetJwksCacheForTests } from './worker.js';

function b64url(input) {
  const raw = typeof input === 'string' ? Buffer.from(input, 'utf8') : Buffer.from(input);
  return raw.toString('base64').replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/g, '');
}

async function generateTestKeyPair() {
  return crypto.subtle.generateKey(
    {
      name: 'RSASSA-PKCS1-v1_5',
      modulusLength: 2048,
      publicExponent: new Uint8Array([1, 0, 1]),
      hash: 'SHA-256'
    },
    true,
    ['sign', 'verify']
  );
}

async function signJwt(privateKey, payload, kid = 'test-kid-1', alg = 'RS256') {
  const header = { alg, typ: 'JWT', kid };
  const h = b64url(JSON.stringify(header));
  const p = b64url(JSON.stringify(payload));
  const data = new TextEncoder().encode(`${h}.${p}`);
  const sig = await crypto.subtle.sign({ name: 'RSASSA-PKCS1-v1_5' }, privateKey, data);
  return `${h}.${p}.${b64url(new Uint8Array(sig))}`;
}

function createMockDb() {
  const rows = new Map();
  return {
    rows,
    prepare(sql) {
      return {
        bind(...args) {
          return {
            async first() {
              if (sql.includes('INSERT INTO usage')) {
                const [id, day, limit] = args;
                const key = `${id}|${day}`;
                const cur = rows.get(key) ?? 0;
                if (cur >= limit) return null;
                rows.set(key, cur + 1);
                return { n: cur + 1 };
              }
              return null;
            },
            async run() {
              if (sql.includes('DELETE FROM usage WHERE day <')) {
                const [cutoff] = args;
                for (const key of [...rows.keys()]) {
                  const day = key.split('|')[1];
                  if (day < cutoff) rows.delete(key);
                }
              }
              return { success: true };
            }
          };
        }
      };
    }
  };
}

function makeEnv(db, overrides = {}) {
  return {
    DB: db,
    GEMINI_KEY: 'test-secret-never-log',
    CLIENT_IDS: 'app-client-1,app-client-2',
    MODEL: 'gemini-2.5-flash-lite',
    DAILY_LIMIT: '2',
    TOTAL_LIMIT: '3',
    JWKS_URL: 'https://jwks.example/certs',
    GEMINI_BASE_URL: 'https://gemini.example',
    ...overrides
  };
}

function makeRequest(body, token, method = 'POST', path = '/') {
  const headers = { 'content-type': 'application/json' };
  if (token) headers.authorization = `Bearer ${token}`;
  return new Request(`https://proxy.example${path}`, {
    method,
    headers,
    body: method === 'POST' ? JSON.stringify(body) : undefined
  });
}

async function withMockFetch(publicJwk, geminiResponder, fn) {
  resetJwksCacheForTests();
  const originalFetch = globalThis.fetch;
  let geminiCalls = 0;
  let lastGeminiHeaders = null;
  globalThis.fetch = async (url, init = {}) => {
    const u = String(url);
    if (u === 'https://jwks.example/certs') {
      return new Response(JSON.stringify({ keys: [{ ...publicJwk, kid: 'test-kid-1', alg: 'RS256', use: 'sig' }] }), {
        status: 200,
        headers: { 'content-type': 'application/json' }
      });
    }
    if (u.startsWith('https://gemini.example/')) {
      geminiCalls++;
      lastGeminiHeaders = init.headers;
      return geminiResponder(u, init);
    }
    throw new Error(`Unexpected fetch URL: ${u}`);
  };
  try {
    return await fn({ getGeminiCalls: () => geminiCalls, getLastGeminiHeaders: () => lastGeminiHeaders });
  } finally {
    globalThis.fetch = originalFetch;
  }
}

test('rejects fake signature, expired token, wrong aud, and wrong iss with 401', async () => {
  const kp = await generateTestKeyPair();
  const other = await generateTestKeyPair();
  const pubJwk = await crypto.subtle.exportKey('jwk', kp.publicKey);
  const nowSec = Math.floor(Date.now() / 1000);
  const db = createMockDb();
  const env = makeEnv(db);

  await withMockFetch(pubJwk, () => new Response('{}'), async ({ getGeminiCalls }) => {
    const fakeSig = await signJwt(other.privateKey, {
      iss: 'https://accounts.google.com',
      aud: 'app-client-1',
      sub: 'user-1',
      exp: nowSec + 300
    });
    const r1 = await worker.fetch(makeRequest({ task: 'sentence', text: 'Hi' }, fakeSig), env);
    assert.equal(r1.status, 401);
    assert.equal((await r1.json()).error, 'login');

    const expired = await signJwt(kp.privateKey, {
      iss: 'https://accounts.google.com',
      aud: 'app-client-1',
      sub: 'user-1',
      exp: nowSec - 10
    });
    const r2 = await worker.fetch(makeRequest({ task: 'sentence', text: 'Hi' }, expired), env);
    assert.equal(r2.status, 401);

    const wrongAud = await signJwt(kp.privateKey, {
      iss: 'https://accounts.google.com',
      aud: 'other-app',
      sub: 'user-1',
      exp: nowSec + 300
    });
    const r3 = await worker.fetch(makeRequest({ task: 'sentence', text: 'Hi' }, wrongAud), env);
    assert.equal(r3.status, 401);

    const wrongIss = await signJwt(kp.privateKey, {
      iss: 'https://evil.example',
      aud: 'app-client-1',
      sub: 'user-1',
      exp: nowSec + 300
    });
    const r4 = await worker.fetch(makeRequest({ task: 'sentence', text: 'Hi' }, wrongIss), env);
    assert.equal(r4.status, 401);

    assert.equal(getGeminiCalls(), 0);
  });
});

test('rejects invalid tasks, empty text, and oversized text with 400', async () => {
  const kp = await generateTestKeyPair();
  const pubJwk = await crypto.subtle.exportKey('jwk', kp.publicKey);
  const nowSec = Math.floor(Date.now() / 1000);
  const token = await signJwt(kp.privateKey, {
    iss: 'accounts.google.com',
    aud: 'app-client-2',
    sub: 'user-2',
    exp: nowSec + 300
  });
  const env = makeEnv(createMockDb());

  await withMockFetch(pubJwk, () => new Response('{}'), async ({ getGeminiCalls }) => {
    for (const bad of [
      { task: 'free', text: 'hello' },
      { task: '__proto__', text: 'hello' },
      { task: 'mixed', text: '   ' },
      { task: 'mixed', text: 'a'.repeat(401) },
      { task: 'sentence', text: 'b'.repeat(1001) }
    ]) {
      const r = await worker.fetch(makeRequest(bad, token), env);
      assert.equal(r.status, 400);
      assert.equal((await r.json()).error, 'input');
    }
    assert.equal(getGeminiCalls(), 0);
  });
});

test('enforces per-user DAILY_LIMIT and global TOTAL_LIMIT without calling Gemini', async () => {
  const kp = await generateTestKeyPair();
  const pubJwk = await crypto.subtle.exportKey('jwk', kp.publicKey);
  const nowSec = Math.floor(Date.now() / 1000);
  const tokA = await signJwt(kp.privateKey, {
    iss: 'https://accounts.google.com',
    aud: 'app-client-1',
    sub: 'user-a',
    exp: nowSec + 300
  });
  const tokB = await signJwt(kp.privateKey, {
    iss: 'https://accounts.google.com',
    aud: 'app-client-1',
    sub: 'user-b',
    exp: nowSec + 300
  });
  const env = makeEnv(createMockDb(), { DAILY_LIMIT: '2', TOTAL_LIMIT: '3' });
  const okGemini = () =>
    new Response(
      JSON.stringify({ candidates: [{ content: { parts: [{ text: '{"text":"Merhaba"}' }] } }] }),
      { status: 200, headers: { 'content-type': 'application/json' } }
    );

  await withMockFetch(pubJwk, okGemini, async ({ getGeminiCalls, getLastGeminiHeaders }) => {
    const r1 = await worker.fetch(makeRequest({ task: 'sentence', text: 'Hello' }, tokA), env);
    assert.equal(r1.status, 200);
    assert.deepEqual(await r1.json(), { text: 'Merhaba' });
    assert.equal(getLastGeminiHeaders()['x-goog-api-key'], 'test-secret-never-log');

    const r2 = await worker.fetch(makeRequest({ task: 'sentence', text: 'Hello 2' }, tokA), env);
    assert.equal(r2.status, 200);

    const r3 = await worker.fetch(makeRequest({ task: 'sentence', text: 'Hello 3' }, tokA), env);
    assert.equal(r3.status, 429);
    assert.equal((await r3.json()).error, 'daily_limit');

    const r4 = await worker.fetch(makeRequest({ task: 'sentence', text: 'Hello B' }, tokB), env);
    assert.equal(r4.status, 200);

    const r5 = await worker.fetch(makeRequest({ task: 'sentence', text: 'Hello B2' }, tokB), env);
    assert.equal(r5.status, 503);
    assert.equal((await r5.json()).error, 'busy');

    assert.equal(getGeminiCalls(), 3);
  });
});

test('serves /config flags, enforces kill switch, and prunes old usage rows on scheduled()', async () => {
  const kp = await generateTestKeyPair();
  const pubJwk = await crypto.subtle.exportKey('jwk', kp.publicKey);
  const nowSec = Math.floor(Date.now() / 1000);
  const token = await signJwt(kp.privateKey, {
    iss: 'https://accounts.google.com',
    aud: 'app-client-1',
    sub: 'user-cfg',
    exp: nowSec + 300
  });
  const db = createMockDb();
  const today = new Date().toISOString().slice(0, 10);
  const yesterday = new Date(Date.now() - 86400e3).toISOString().slice(0, 10);
  const threeDaysAgo = new Date(Date.now() - 3 * 86400e3).toISOString().slice(0, 10);
  db.rows.set(`u|${today}`, 1);
  db.rows.set(`u|${yesterday}`, 1);
  db.rows.set(`u|${threeDaysAgo}`, 1);

  const env = makeEnv(db, { DISABLE_MIXED: 'true' });
  const cfgRes = await worker.fetch(makeRequest(null, null, 'GET', '/config'), env);
  assert.equal(cfgRes.status, 200);
  assert.deepEqual(await cfgRes.json(), {
    proxyEnabled: true,
    mixedEnabled: false,
    sentenceEnabled: true
  });

  await withMockFetch(pubJwk, () => new Response('{}'), async ({ getGeminiCalls }) => {
    const blocked = await worker.fetch(makeRequest({ task: 'mixed', text: 'I want to gitmek' }, token), env);
    assert.equal(blocked.status, 503);
    assert.equal((await blocked.json()).error, 'busy');
    assert.equal(getGeminiCalls(), 0);
  });

  await worker.scheduled({}, env);
  assert.equal(db.rows.has(`u|${today}`), true);
  assert.equal(db.rows.has(`u|${yesterday}`), true);
  assert.equal(db.rows.has(`u|${threeDaysAgo}`), false);
});
