package com.vaylo.app.communication.mesh

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

internal class GroupInvite private constructor(val code: String) {
    val displayCode get() = "${code.take(4)}-${code.drop(4)}"
    val qrText get() = PREFIX + code

    fun serviceSuffix(): String = MessageDigest.getInstance("SHA-256")
        .digest("vaylo-discovery-v1:$code".toByteArray(Charsets.UTF_8))
        .take(16).joinToString("") { "%02x".format(Locale.ROOT, it.toInt() and 0xff) }

    fun proof(linkToken: ByteArray, incoming: Boolean): ByteArray {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(code.toByteArray(Charsets.US_ASCII), "HmacSHA256"))
        mac.update("vaylo-invite-link-v1".toByteArray(Charsets.US_ASCII))
        mac.update(if (incoming) 1.toByte() else 0.toByte())
        return byteArrayOf(PROOF_MARKER) + mac.doFinal(linkToken)
    }

    companion object {
        private const val PREFIX = "vaylo:group:1:"
        private const val ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
        private const val LENGTH = 8
        private const val PROOF_MARKER: Byte = 0x71
        private val random = SecureRandom()

        fun create(): GroupInvite = GroupInvite(buildString(LENGTH) {
            repeat(LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) }
        })

        fun fromCode(raw: String): GroupInvite? {
            if (raw.length > 32) return null
            val code = raw.filterNot { it == '-' || it.isWhitespace() }.uppercase(Locale.ROOT)
            return if (code.length == LENGTH && code.all { it in ALPHABET }) GroupInvite(code) else null
        }

        fun fromQr(raw: String): GroupInvite? {
            if (raw.length != PREFIX.length + LENGTH || !raw.startsWith(PREFIX)) return null
            return fromCode(raw.removePrefix(PREFIX))
        }

        fun isProof(bytes: ByteArray): Boolean = bytes.firstOrNull() == PROOF_MARKER
    }
}
