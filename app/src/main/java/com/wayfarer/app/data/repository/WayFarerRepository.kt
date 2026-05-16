package com.wayfarer.app.data.repository

import com.wayfarer.app.data.local.LocalDatabase
import com.wayfarer.app.data.local.TourDataSource
import com.wayfarer.app.data.models.*
import com.wayfarer.app.utils.Resource

/**
 * WayFarerRepository — Now fully local.
 *
 * All operations (auth, tours, bookings) are handled on-device via
 * [LocalDatabase] and [TourDataSource]. No network calls are made for
 * core app functionality, so the app works offline / without a server.
 */
class WayFarerRepository(private val localDb: LocalDatabase? = null) {

    // ── Auth ──────────────────────────────────────────────────────────────

    suspend fun login(email: String, password: String): Resource<AuthResponse> {
        val db = localDb ?: return Resource.Error("Database not initialised")
        return try {
            val response = db.loginUser(email, password)
            if (!response.token.isNullOrEmpty()) {
                Resource.Success(response)
            } else {
                Resource.Error(response.message ?: "Login failed")
            }
        } catch (e: Exception) {
            Resource.Error("Error: ${e.localizedMessage}")
        }
    }

    suspend fun register(name: String, email: String, password: String): Resource<AuthResponse> {
        val db = localDb ?: return Resource.Error("Database not initialised")
        return try {
            val response = db.registerUser(name, email, password)
            if (!response.token.isNullOrEmpty()) {
                Resource.Success(response)
            } else {
                Resource.Error(response.message ?: "Registration failed")
            }
        } catch (e: Exception) {
            Resource.Error("Error: ${e.localizedMessage}")
        }
    }

    // ── Tours ──────────────────────────────────────────────────────────────

    suspend fun getTours(): Resource<List<Tour>> {
        return Resource.Success(TourDataSource.getAllTours())
    }

    // ── Bookings ──────────────────────────────────────────────────────────

    suspend fun getMyBookings(userId: String): Resource<List<Booking>> {
        val db = localDb ?: return Resource.Error("Database not initialised")
        return try {
            val bookings = db.getBookingsForUser(userId)
            Resource.Success(bookings)
        } catch (e: Exception) {
            Resource.Error("Error loading bookings: ${e.localizedMessage}")
        }
    }

    suspend fun createBooking(tourId: String, price: Double, userId: String): Resource<Boolean> {
        val db = localDb ?: return Resource.Error("Database not initialised")
        return try {
            val tour = TourDataSource.getTourById(tourId)
                ?: return Resource.Error("Tour not found")
            db.createBooking(userId, tour, price)
            Resource.Success(true)
        } catch (e: Exception) {
            Resource.Error("Booking error: ${e.localizedMessage}")
        }
    }
}
