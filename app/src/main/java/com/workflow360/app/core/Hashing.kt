package com.workflow360.app.core

import java.security.MessageDigest

/**
 * Demo-grade password hashing: lowercase hex SHA-256 of the plain text (no salt).
 * Matches Backend/seed.js. A production system would hash on the server with a salted,
 * slow algorithm (bcrypt/argon2) and never ship hashes to the client.
 */
object Hashing {
    fun sha256Hex(text: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}
