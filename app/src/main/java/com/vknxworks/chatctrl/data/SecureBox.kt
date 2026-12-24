package com.vknxworks.chatctrl.data

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import com.vknxworks.chatctrl.data.lock.keystoreIsBusy
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** What a saved secret says when it's opened. */
sealed interface Secret {
    data class Text(val value: String) : Secret

    /** It can't be opened now. [busy]: the phone's secure storage didn't answer, so later may be different. */
    data class Unreadable(val busy: Boolean) : Secret
}

/** The phone's secure storage, as [SecureBox] uses it. */
interface TextBox {
    fun encrypt(plain: String): String
    fun open(encoded: String): Secret

    /** Not (any more) in the newest form: encrypting it again helps. */
    fun isOld(encoded: String): Boolean
}

/**
 * Encrypts small secrets (access tokens, the database key) with AES keys that never leave the Android Keystore.
 *
 * Every text is encrypted twice, each time with a key of its own ("k2:<key>:<text>|<key>:<text>"), and either one
 * opens it: a phone update can make a key useless. A text without that mark is from before and belongs to [OLD_ALIAS],
 * maybe in the separate security chip, where that happens most. Reading never makes a key, and making one never
 * replaces another: what can't be read today may be readable again later.
 */
object SecureBox : TextBox {
    private const val OLD_ALIAS = "chatctrl_sessions"
    private const val PROVIDER = "AndroidKeyStore"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX = "k2:"
    private const val COPIES = 2

    @Volatile private var current: List<String> = emptyList()

    private fun store() = KeyStore.getInstance(PROVIDER).apply { load(null) }

    private fun make(): String {
        val alias = OLD_ALIAS + "_" + ByteArray(6).also(SecureRandom()::nextBytes).joinToString("") { "%02x".format(it) }
        val gen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVIDER)
        gen.init(
            KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .setKeySize(256)
                .build(),
        )
        gen.generateKey()
        return alias
    }

    /** Throws when it can't be encrypted and read back; never gives back anything less. */
    @Synchronized
    override fun encrypt(plain: String): String {
        val known = current.ifEmpty { runCatching { store().aliases().toList().filter { it.startsWith(OLD_ALIAS + "_") } }.getOrDefault(emptyList()) }
        val parts = LinkedHashMap<String, String>()
        for (alias in known) if (parts.size < COPIES) runCatching { parts[alias] = part(alias, plain) }
        while (parts.size < COPIES) make().let { parts[it] = part(it, plain) }
        current = parts.keys.toList()
        return PREFIX + parts.values.joinToString("|")
    }

    /** Encrypts with one key and opens it again before giving it back. */
    private fun part(alias: String, plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, find(alias))
        val data = cipher.iv + cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        check(openWith(alias, data) == plain) { "read back something else" }
        return alias.removePrefix(OLD_ALIAS + "_") + ":" + Base64.encodeToString(data, Base64.NO_WRAP)
    }

    override fun isOld(encoded: String): Boolean =
        !encoded.startsWith(PREFIX) || parts(encoded).let { p -> p.size < COPIES || p.any { (alias, data) -> runCatching { openWith(alias, data) }.isFailure } }

    fun decrypt(encoded: String): String? = (open(encoded) as? Secret.Text)?.value

    override fun open(encoded: String): Secret {
        val parts = runCatching { parts(encoded) }.getOrElse { return Secret.Unreadable(busy = false) }
        var busy = false
        for (again in listOf(false, true)) {
            // The secure storage is sometimes busy for a moment.
            if (again) Thread.sleep(200)
            for ((alias, data) in parts) {
                runCatching { openWith(alias, data) }.onSuccess { return Secret.Text(it) }.onFailure { if (keystoreIsBusy(it)) busy = true }
            }
        }
        return Secret.Unreadable(busy)
    }

    private fun parts(encoded: String): List<Pair<String, ByteArray>> =
        if (!encoded.startsWith(PREFIX)) listOf(OLD_ALIAS to Base64.decode(encoded, Base64.NO_WRAP))
        else encoded.removePrefix(PREFIX).split('|').map { OLD_ALIAS + "_" + it.substringBefore(':') to Base64.decode(it.substringAfter(':'), Base64.NO_WRAP) }

    private fun find(alias: String): SecretKey = checkNotNull(store().getKey(alias, null) as? SecretKey) { "no key" }

    private fun openWith(alias: String, data: ByteArray): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, find(alias), GCMParameterSpec(128, data, 0, 12))
        return String(cipher.doFinal(data, 12, data.size - 12), Charsets.UTF_8)
    }
}
