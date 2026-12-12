package com.example.pantrypall.data

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// Salted PBKDF2 hashing. so that passwords are never stored or logged in a readable form
object PasswordHasher
{
    private const val ITERATIONS = 20_000 // amount of times the password gets scambled
    private const val KEY_BITS = 256 //length for final hash

    fun newSalt(): String  // using "salt" to mix into password, if two users share the same password it will still have different hash
    {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return bytes.toHex()
    }
    // Turns password + salt into the scrambled hash that gets saved in the database.
    // The same password + salt always gives the same hash, but you can't reverse it.
    fun hash(password: String, saltHex: String): String {
        val spec = PBEKeySpec(password.toCharArray(), saltHex.hexToBytes(), ITERATIONS, KEY_BITS)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        spec.clearPassword()
        return key.toHex()
    }



    // Used at login: hash what the user typed with their saved salt, then compare
    // it to the saved hash. If they match, the password is correct.

    fun verify(password: String, saltHex: String, expectedHashHex: String): Boolean =
        MessageDigest.isEqual(hash(password, saltHex).toByteArray(), expectedHashHex.toByteArray())



    // this conversion is needed so hash and salt can be saved as text in the database
    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
    private fun String.hexToBytes() = ByteArray(length / 2) { substring(it * 2, it * 2 + 2).toInt(16).toByte() }
}
