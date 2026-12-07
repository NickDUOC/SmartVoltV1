package com.example.smartvolt.data

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// hash aleatoria por usuario
object HashClave {

    private const val ALGORITMO = "PBKDF2WithHmacSHA1"
    private const val ITERACIONES = 10_000
    private const val LARGO_HASH_BITS = 256
    private const val LARGO_SAL_BYTES = 16

    fun generarSal(): String {
        val sal = ByteArray(LARGO_SAL_BYTES)
        SecureRandom().nextBytes(sal)
        return sal.aHex()
    }

    // hash de la contrasena en hexadecimal
    fun calcularHash(clave: String, salHex: String): String {
        val spec = PBEKeySpec(clave.toCharArray(), salHex.desdeHex(), ITERACIONES, LARGO_HASH_BITS)
        try {
            return SecretKeyFactory.getInstance(ALGORITMO).generateSecret(spec).encoded.aHex()
        } finally {
            spec.clearPassword()
        }
    }

    // true si la contrasena corresponde al guardado
    fun verificar(clave: String, salHex: String, hashGuardadoHex: String): Boolean {
        val calculado = calcularHash(clave, salHex).desdeHex()
        return MessageDigest.isEqual(calculado, hashGuardadoHex.desdeHex())
    }

    private fun ByteArray.aHex(): String = joinToString("") { "%02x".format(it) }

    private fun String.desdeHex(): ByteArray =
        chunked(2).map { it.toInt(16).toByte() }.toByteArray()
}
