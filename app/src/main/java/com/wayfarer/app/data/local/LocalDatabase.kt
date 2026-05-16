package com.wayfarer.app.data.local

import android.content.Context
import android.content.SharedPreferences
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.wayfarer.app.data.models.*

/**
 * LocalDatabase — A lightweight on-device data layer using SharedPreferences.
 *
 * Replaces the broken remote Render backend with fully local storage for:
 *   • User registration & authentication (password hashing with SHA-256)
 *   • Booking persistence (JSON-serialized list)
 *
 * Tours remain hardcoded in TourDataSource.
 */
class LocalDatabase(context: Context) {

    private val gson = Gson()

    // ── SharedPreferences backing stores ─────────────────────────────────
    private val userPrefs: SharedPreferences =
        context.getSharedPreferences("wayfarer_users", Context.MODE_PRIVATE)

    private val bookingPrefs: SharedPreferences =
        context.getSharedPreferences("wayfarer_bookings", Context.MODE_PRIVATE)

    // ─────────────────────────────────────────────────────────────────────
    //  Auth
    // ─────────────────────────────────────────────────────────────────────

    /**
     * Register a new user. Returns an AuthResponse with a generated token
     * on success, or an error AuthResponse when the email is already taken.
     */
    fun registerUser(name: String, email: String, password: String): AuthResponse {
        val normalizedEmail = email.lowercase().trim()

        // Check if user already exists
        if (userPrefs.contains("user_$normalizedEmail")) {
            return AuthResponse(
                id = null, name = null, email = null,
                role = null, token = null,
                message = "An account with this email already exists"
            )
        }

        val userId = "local_${System.currentTimeMillis()}"
        val hashedPassword = hashPassword(password)
        val token = generateToken(userId)

        val userData = LocalUser(
            id = userId,
            name = name,
            email = normalizedEmail,
            password = hashedPassword,
            role = "user"
        )

        // Persist
        userPrefs.edit()
            .putString("user_$normalizedEmail", gson.toJson(userData))
            .apply()

        return AuthResponse(
            id = userId,
            name = name,
            email = normalizedEmail,
            role = "user",
            token = token,
            message = null
        )
    }

    /**
     * Authenticate an existing user. Returns an AuthResponse with a token
     * on success, or an error AuthResponse on wrong credentials.
     */
    fun loginUser(email: String, password: String): AuthResponse {
        val normalizedEmail = email.lowercase().trim()
        val userJson = userPrefs.getString("user_$normalizedEmail", null)
            ?: return AuthResponse(
                id = null, name = null, email = null,
                role = null, token = null,
                message = "No account found with this email"
            )

        val localUser = gson.fromJson(userJson, LocalUser::class.java)
        if (localUser.password != hashPassword(password)) {
            return AuthResponse(
                id = null, name = null, email = null,
                role = null, token = null,
                message = "Incorrect password"
            )
        }

        val token = generateToken(localUser.id)
        return AuthResponse(
            id = localUser.id,
            name = localUser.name,
            email = localUser.email,
            role = localUser.role,
            token = token,
            message = null
        )
    }

    // ─────────────────────────────────────────────────────────────────────
    //  Bookings
    // ─────────────────────────────────────────────────────────────────────

    /** Persist a new booking for the given user. */
    fun createBooking(userId: String, tour: Tour, price: Double): Booking {
        val booking = Booking(
            id = "booking_${System.currentTimeMillis()}",
            tour = tour,
            user = User(id = userId, name = "", email = ""),
            price = price,
            createdAt = java.text.SimpleDateFormat(
                "yyyy-MM-dd'T'HH:mm:ss'Z'",
                java.util.Locale.US
            ).format(java.util.Date()),
            paid = true
        )

        val bookings = getBookingsForUser(userId).toMutableList()
        bookings.add(booking)
        saveBookingsForUser(userId, bookings)

        return booking
    }

    /** Retrieve all bookings for a user. */
    fun getBookingsForUser(userId: String): List<Booking> {
        val json = bookingPrefs.getString("bookings_$userId", null) ?: return emptyList()
        val type = object : TypeToken<List<Booking>>() {}.type
        return try {
            gson.fromJson(json, type)
        } catch (_: Exception) {
            emptyList()
        }
    }

    // ── Private helpers ──────────────────────────────────────────────────

    private fun saveBookingsForUser(userId: String, bookings: List<Booking>) {
        bookingPrefs.edit()
            .putString("bookings_$userId", gson.toJson(bookings))
            .apply()
    }

    private fun hashPassword(password: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val hash = digest.digest(password.toByteArray(Charsets.UTF_8))
        return hash.joinToString("") { "%02x".format(it) }
    }

    private fun generateToken(userId: String): String {
        val timestamp = System.currentTimeMillis()
        val raw = "$userId:$timestamp:wayfarer_local_secret"
        return android.util.Base64.encodeToString(
            raw.toByteArray(Charsets.UTF_8),
            android.util.Base64.NO_WRAP
        )
    }
}

/**
 * Internal model for serializing user data to SharedPreferences.
 * Not exposed outside the data layer.
 */
data class LocalUser(
    val id: String,
    val name: String,
    val email: String,
    val password: String,   // SHA-256 hashed
    val role: String = "user"
)
