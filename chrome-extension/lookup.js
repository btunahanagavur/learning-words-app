// Sözlük arama. Hem arka planda hem testte kullanılır. Sıra: tam eşleşme, düzensiz biçim, ek ayıklama.
const VOWELS = 'aeiou';
export function stems(w) {
  const out = [];
  const add = s => { if (s.length > 1 && s !== w && !out.includes(s)) out.push(s); };
  if (/(?:'s|s')$/.test(w)) add(w.replace(/'s$|'$/, ''));
  if (w.endsWith('ies') && w.length > 4) add(w.slice(0, -3) + 'y');
  if (/(?:s|x|z|ch|sh|o)es$/.test(w)) add(w.slice(0, -2));
  if (w.endsWith('s') && !w.endsWith('ss')) add(w.slice(0, -1));
  for (const suf of ['ed', 'ing', 'er', 'est']) {
    if (!w.endsWith(suf) || w.length < suf.length + 3) continue;
    const b = w.slice(0, -suf.length);
    if (![...b].some(c => VOWELS.includes(c) || c === 'y')) continue;
    if (b.endsWith('i')) add(b.slice(0, -1) + 'y');
    const n = b.length, doubled = n > 2 && b[n - 1] === b[n - 2];
    const cvc = n > 2 && !VOWELS.includes(b[n - 1]) && VOWELS.includes(b[n - 2]) && !VOWELS.includes(b[n - 3]);
    if (doubled) { if ('lsz'.includes(b[n - 1])) add(b); add(b.slice(0, -1)); }
    else if (cvc) { add(b + 'e'); add(b); }
    else { add(b); add(b + 'e'); }
  }
  if (/is(e|ed|es|ing)$/.test(w) && w.length > 6) add(w.replace(/is(e|ed|es|ing)$/, 'ize'));
  return out;
}
export function normalize(text) {
  return text.normalize('NFKC').replace(/[’‘]/g, "'").replace(/\u00ad/g, '').replace(/\s+/g, ' ').trim()
    .replace(/^[^\p{L}\p{N}]+|[^\p{L}\p{N}]+$/gu, '').toLowerCase();
}
export function find(dict, text) {
  const q = normalize(text);
  if (!q || q.length > 60) return null;
  const hit = (k, from) => { const e = dict.entries[k]; return e ? { word: e[0], ipa: e[1], turkish: e[2], en: e[3] || '', tr: e[4] || '', link: dict.links[k] || null, from } : null; };
  const own = k => Object.prototype.hasOwnProperty.call(dict.entries, k);
  if (own(q)) return hit(q, null);
  if (Object.prototype.hasOwnProperty.call(dict.lemmas, q)) { const l = dict.lemmas[q]; if (own(l)) return hit(l, q); }
  const i = q.lastIndexOf(' ');
  for (const s of stems(q.slice(i + 1))) { const k = q.slice(0, i + 1) + s; if (own(k)) return hit(k, q);
    if (Object.prototype.hasOwnProperty.call(dict.lemmas, k) && own(dict.lemmas[k])) return hit(dict.lemmas[k], q); }
  return null;
}
