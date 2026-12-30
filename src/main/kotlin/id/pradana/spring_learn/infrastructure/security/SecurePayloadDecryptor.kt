package id.pradana.spring_learn.infrastructure.security

import id.pradana.spring_learn.application.dto.EncryptedPayload
import org.springframework.beans.factory.annotation.Value
import org.springframework.stereotype.Component
import java.security.KeyFactory
import java.security.PrivateKey
import java.security.interfaces.RSAPrivateCrtKey
import java.security.spec.MGF1ParameterSpec
import java.security.spec.PKCS8EncodedKeySpec
import java.security.spec.RSAPublicKeySpec
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.OAEPParameterSpec
import javax.crypto.spec.PSource
import javax.crypto.spec.SecretKeySpec

/**
 * Decrypts the payload produced by the mobile app's SecurePayloadEncryptor:
 *  1. RSA-OAEP (SHA-256 / MGF1-SHA256) decrypts the AES-256 session key.
 *  2. AES-256-GCM decrypts the ciphertext. The mobile ciphertext already
 *     contains the 16-byte auth tag appended (ciphertext || tag), which is
 *     exactly the format expected by AES/GCM/NoPadding.
 */
@Component
class SecurePayloadDecryptor(
    @Value("\${secure-payload.private-key:}") private val privateKeyPem: String,
) {
    private val privateKey: PrivateKey by lazy { parsePrivateKey(privateKeyPem) }

    /** PEM (PKCS#8/X.509) public key matching [privateKey], for distribution to clients. */
    val publicKeyPem: String by lazy { encodePublicKeyPem(derivePublicKey()) }

    fun decrypt(payload: EncryptedPayload): String {
        val decoder = Base64.getDecoder()
        val sessionKey = rsaDecrypt(decoder.decode(payload.encryptedKey))
        return aesGcmDecrypt(sessionKey, decoder.decode(payload.nonce), decoder.decode(payload.ciphertext))
    }

    private fun rsaDecrypt(encryptedKey: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("RSA/ECB/OAEPWithSHA-256AndMGF1Padding")
        cipher.init(
            Cipher.DECRYPT_MODE,
            privateKey,
            OAEPParameterSpec("SHA-256", "MGF1", MGF1ParameterSpec.SHA256, PSource.PSpecified.DEFAULT),
        )
        return cipher.doFinal(encryptedKey)
    }

    private fun aesGcmDecrypt(sessionKey: ByteArray, nonce: ByteArray, ciphertext: ByteArray): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(sessionKey, "AES"), GCMParameterSpec(GCM_TAG_BITS, nonce))
        return String(cipher.doFinal(ciphertext), Charsets.UTF_8)
    }

    private fun derivePublicKey() =
        (privateKey as? RSAPrivateCrtKey)?.let {
            KeyFactory.getInstance("RSA").generatePublic(RSAPublicKeySpec(it.modulus, it.publicExponent))
        } ?: error("Configured RSA private key does not contain public key parameters")

    private fun encodePublicKeyPem(publicKey: java.security.PublicKey): String {
        val base64 = Base64.getMimeEncoder(64, "\n".toByteArray()).encodeToString(publicKey.encoded)
        return "-----BEGIN PUBLIC KEY-----\n$base64\n-----END PUBLIC KEY-----"
    }

    private fun parsePrivateKey(pem: String): PrivateKey {
        require(pem.isNotBlank()) { "secure-payload.private-key is not configured" }

        val isPkcs1 = pem.contains("RSA PRIVATE KEY")
        val base64 = pem
            .replace("-----BEGIN ${if (isPkcs1) "RSA " else ""}PRIVATE KEY-----", "")
            .replace("-----END ${if (isPkcs1) "RSA " else ""}PRIVATE KEY-----", "")
            .replace("\\n", "")
            .filterNot { it.isWhitespace() }
        val der = Base64.getDecoder().decode(base64)
        val keySpec = PKCS8EncodedKeySpec(if (isPkcs1) wrapPkcs1InPkcs8(der) else der)
        return KeyFactory.getInstance("RSA").generatePrivate(keySpec)
    }

    /** Wraps a PKCS#1 RSAPrivateKey DER into a PKCS#8 PrivateKeyInfo DER. */
    private fun wrapPkcs1InPkcs8(pkcs1: ByteArray): ByteArray {
        // PrivateKeyInfo ::= SEQUENCE { version INTEGER 0, algorithm AlgorithmIdentifier, privateKey OCTET STRING }
        // AlgorithmIdentifier for rsaEncryption: SEQUENCE { OID 1.2.840.113549.1.1.1, NULL }
        val algorithmIdentifier = byteArrayOf(
            0x30, 0x0D, 0x06, 0x09, 0x2A, 0x86.toByte(), 0x48, 0x86.toByte(), 0xF7.toByte(), 0x0D, 0x01, 0x01, 0x01, 0x05, 0x00,
        )
        val octetString = derTag(0x04, pkcs1)
        val body = byteArrayOf(0x02, 0x01, 0x00) + algorithmIdentifier + octetString
        return derTag(0x30, body)
    }

    private fun derTag(tag: Int, content: ByteArray): ByteArray {
        val length = derLength(content.size)
        return byteArrayOf(tag.toByte()) + length + content
    }

    private fun derLength(size: Int): ByteArray = when {
        size < 0x80 -> byteArrayOf(size.toByte())
        size < 0x100 -> byteArrayOf(0x81.toByte(), size.toByte())
        size < 0x10000 -> byteArrayOf(0x82.toByte(), (size shr 8).toByte(), size.toByte())
        else -> byteArrayOf(0x83.toByte(), (size shr 16).toByte(), (size shr 8).toByte(), size.toByte())
    }

    private companion object {
        const val GCM_TAG_BITS = 128
    }
}
