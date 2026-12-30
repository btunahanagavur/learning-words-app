package com.vocabolt.ui.platform

import kotlinx.cinterop.BetaInteropApi
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.alloc
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.CoreFoundation.CFDictionaryAddValue
import platform.CoreFoundation.CFDictionaryCreateMutable
import platform.CoreFoundation.CFMutableDictionaryRef
import platform.CoreFoundation.CFRelease
import platform.CoreFoundation.CFTypeRefVar
import platform.CoreFoundation.kCFBooleanTrue
import platform.CoreFoundation.kCFTypeDictionaryKeyCallBacks
import platform.CoreFoundation.kCFTypeDictionaryValueCallBacks
import platform.Foundation.CFBridgingRelease
import platform.Foundation.CFBridgingRetain
import platform.Foundation.NSData
import platform.Foundation.create
import platform.Security.SecItemAdd
import platform.Security.SecItemCopyMatching
import platform.Security.SecItemDelete
import platform.Security.SecItemUpdate
import platform.Security.errSecItemNotFound
import platform.Security.errSecSuccess
import platform.Security.kSecAttrAccount
import platform.Security.kSecAttrService
import platform.Security.kSecClass
import platform.Security.kSecClassGenericPassword
import platform.Security.kSecMatchLimit
import platform.Security.kSecMatchLimitOne
import platform.Security.kSecReturnData
import platform.Security.kSecValueData
import platform.posix.memcpy

@OptIn(ExperimentalForeignApi::class, BetaInteropApi::class)
class IosSecretStore(
    private val service: String = "com.vocabolt.ios",
    private val account: String = ACCOUNT_GEMINI_KEY
) {
    private fun baseQuery(
        accountName: String,
        includeData: ByteArray? = null,
        returnData: Boolean = false,
        matchOne: Boolean = false
    ): CFMutableDictionaryRef? {
        val dict = CFDictionaryCreateMutable(
            null,
            0,
            kCFTypeDictionaryKeyCallBacks.ptr,
            kCFTypeDictionaryValueCallBacks.ptr
        ) ?: return null
        CFDictionaryAddValue(dict, kSecClass, kSecClassGenericPassword)
        val svcRef = CFBridgingRetain(service)
        val accRef = CFBridgingRetain(accountName)
        CFDictionaryAddValue(dict, kSecAttrService, svcRef)
        CFDictionaryAddValue(dict, kSecAttrAccount, accRef)
        if (svcRef != null) CFRelease(svcRef)
        if (accRef != null) CFRelease(accRef)

        if (includeData != null) {
            val nsData = bytesToNsData(includeData)
            val dataRef = CFBridgingRetain(nsData)
            CFDictionaryAddValue(dict, kSecValueData, dataRef)
            if (dataRef != null) CFRelease(dataRef)
        }
        if (returnData) {
            CFDictionaryAddValue(dict, kSecReturnData, kCFBooleanTrue)
        }
        if (matchOne) {
            CFDictionaryAddValue(dict, kSecMatchLimit, kSecMatchLimitOne)
        }
        return dict
    }

    private fun bytesToNsData(bytes: ByteArray): NSData =
        if (bytes.isEmpty()) {
            NSData()
        } else {
            bytes.usePinned { pinned ->
                NSData.create(bytes = pinned.addressOf(0), length = bytes.size.toULong())
            }
        }

    fun getSecret(accountName: String): String = memScoped {
        val query = baseQuery(accountName = accountName, returnData = true, matchOne = true) ?: return ""
        val result = alloc<CFTypeRefVar>()
        try {
            val status = SecItemCopyMatching(query, result.ptr)
            if (status != errSecSuccess || result.value == null) {
                return ""
            }
            val data = CFBridgingRelease(result.value) as? NSData ?: return ""
            if (data.length == 0uL) return ""
            val bytes = ByteArray(data.length.toInt())
            bytes.usePinned { pinned ->
                memcpy(pinned.addressOf(0), data.bytes, data.length)
            }
            return bytes.decodeToString()
        } finally {
            CFRelease(query)
        }
    }

    fun hasSecret(accountName: String): Boolean = getSecret(accountName).isNotBlank()

    fun setSecret(accountName: String, value: String): Boolean {
        val clean = value.trim()
        if (clean.isEmpty()) {
            val delQuery = baseQuery(accountName = accountName) ?: return false
            return try {
                val status = SecItemDelete(delQuery)
                status == errSecSuccess || status == errSecItemNotFound
            } finally {
                CFRelease(delQuery)
            }
        }
        val bytes = clean.encodeToByteArray()
        val query = baseQuery(accountName = accountName) ?: return false
        try {
            val updateDict = CFDictionaryCreateMutable(
                null,
                0,
                kCFTypeDictionaryKeyCallBacks.ptr,
                kCFTypeDictionaryValueCallBacks.ptr
            ) ?: return false
            val dataRef = CFBridgingRetain(bytesToNsData(bytes))
            CFDictionaryAddValue(updateDict, kSecValueData, dataRef)
            if (dataRef != null) CFRelease(dataRef)
            val updateStatus = try {
                SecItemUpdate(query, updateDict)
            } finally {
                CFRelease(updateDict)
            }
            if (updateStatus == errSecSuccess) return true
            if (updateStatus != errSecItemNotFound) return false
        } finally {
            CFRelease(query)
        }

        val addQuery = baseQuery(accountName = accountName, includeData = bytes) ?: return false
        return try {
            SecItemAdd(addQuery, null) == errSecSuccess
        } finally {
            CFRelease(addQuery)
        }
    }

    fun getApiKey(): String = getSecret(account)
    fun hasStoredKey(): Boolean = hasSecret(account)
    fun setApiKey(key: String): Boolean = setSecret(account, key)

    fun getDriveRefreshToken(): String = getSecret(ACCOUNT_DRIVE_REFRESH)
    fun hasDriveRefreshToken(): Boolean = hasSecret(ACCOUNT_DRIVE_REFRESH)
    fun setDriveRefreshToken(token: String): Boolean = setSecret(ACCOUNT_DRIVE_REFRESH, token)

    fun getAiProxyRefreshToken(): String = getSecret(ACCOUNT_AI_PROXY_REFRESH)
    fun hasAiProxyRefreshToken(): Boolean = hasSecret(ACCOUNT_AI_PROXY_REFRESH)
    fun setAiProxyRefreshToken(token: String): Boolean = setSecret(ACCOUNT_AI_PROXY_REFRESH, token)

    companion object {
        const val ACCOUNT_GEMINI_KEY = "gemini_api_key"
        const val ACCOUNT_DRIVE_REFRESH = "drive_refresh_token"
        const val ACCOUNT_AI_PROXY_REFRESH = "ai_proxy_refresh_token"
    }
}
