package com.example.core.system

import com.example.core.model.UpdateCheckResult
import java.io.File
import java.io.FileInputStream
import java.security.MessageDigest
import java.security.PublicKey
import java.security.Signature
import java.util.Base64

interface UpdateSource {
    val isConfigured: Boolean
    suspend fun checkForUpdate(currentVersionName: String, endpointUrl: String): UpdateCheckResult
}

/**
 * Default update source when no signed release server has been configured yet.
 * Explicitly reports NotConnected so the UI never fakes update results.
 */
class SecureUpdateSource : UpdateSource {
    override val isConfigured: Boolean = false

    override suspend fun checkForUpdate(currentVersionName: String, endpointUrl: String): UpdateCheckResult {
        val cleanUrl = endpointUrl.trim()
        if (cleanUrl.isEmpty()) {
            return UpdateCheckResult.NotConnected
        }
        if (!cleanUrl.startsWith("https://", ignoreCase = true)) {
            return UpdateCheckResult.Error("Only HTTPS update endpoints are permitted.")
        }
        // Remote endpoint not wired in this build — explicitly remain unverified/not connected.
        return UpdateCheckResult.NotConnected
    }

    companion object {
        fun computeSha256(file: File): String {
            val digest = MessageDigest.getInstance("SHA-256")
            FileInputStream(file).use { input ->
                val buffer = ByteArray(8192)
                var read = input.read(buffer)
                while (read > 0) {
                    digest.update(buffer, 0, read)
                    read = input.read(buffer)
                }
            }
            return digest.digest().joinToString("") { "%02x".format(it) }
        }

        fun verifyChecksum(file: File, expectedSha256Hex: String): Boolean {
            if (!file.exists() || expectedSha256Hex.isBlank()) return false
            return computeSha256(file).equals(expectedSha256Hex.trim(), ignoreCase = true)
        }

        fun verifySignature(payloadBytes: ByteArray, base64Signature: String, publicKey: PublicKey): Boolean {
            return try {
                val verifier = Signature.getInstance("SHA256withRSA")
                verifier.initVerify(publicKey)
                verifier.update(payloadBytes)
                verifier.verify(Base64.getDecoder().decode(base64Signature))
            } catch (_: Exception) {
                false
            }
        }
    }
}
