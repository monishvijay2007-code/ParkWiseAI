package com.example.parkwiseai.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.example.parkwiseai.data.model.Booking
import com.example.parkwiseai.data.model.ParkingLocation
import com.example.parkwiseai.data.model.Permit
import com.example.parkwiseai.data.model.Vehicle
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

class AppDatabase(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    private val gson = Gson()

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS offline_cache (
                cache_key TEXT PRIMARY KEY,
                payload_json TEXT NOT NULL,
                updated_at INTEGER NOT NULL
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS offline_cache")
        onCreate(db)
    }

    private fun putJson(key: String, json: String) {
        val values = ContentValues().apply {
            put("cache_key", key)
            put("payload_json", json)
            put("updated_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("offline_cache", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun getJson(key: String): Pair<String, Long>? {
        val cursor = readableDatabase.query(
            "offline_cache",
            arrayOf("payload_json", "updated_at"),
            "cache_key = ?",
            arrayOf(key),
            null,
            null,
            null
        )
        cursor.use {
            if (it.moveToFirst()) {
                return Pair(it.getString(0), it.getLong(1))
            }
        }
        return null
    }

    fun cachePermits(permits: List<Permit>) = putJson(KEY_PERMITS, gson.toJson(permits))

    fun getCachedPermits(): Pair<List<Permit>, Long> {
        val entry = getJson(KEY_PERMITS) ?: return Pair(emptyList(), 0L)
        val type = object : TypeToken<List<Permit>>() {}.type
        return Pair(gson.fromJson(entry.first, type) ?: emptyList(), entry.second)
    }

    fun cacheBookings(bookings: List<Booking>) = putJson(KEY_BOOKINGS, gson.toJson(bookings))

    fun getCachedBookings(): List<Booking> {
        val entry = getJson(KEY_BOOKINGS) ?: return emptyList()
        val type = object : TypeToken<List<Booking>>() {}.type
        return gson.fromJson(entry.first, type) ?: emptyList()
    }

    fun cacheVehicles(vehicles: List<Vehicle>) = putJson(KEY_VEHICLES, gson.toJson(vehicles))

    fun getCachedVehicles(): List<Vehicle> {
        val entry = getJson(KEY_VEHICLES) ?: return emptyList()
        val type = object : TypeToken<List<Vehicle>>() {}.type
        return gson.fromJson(entry.first, type) ?: emptyList()
    }

    fun cacheLocations(locations: List<ParkingLocation>) = putJson(KEY_LOCATIONS, gson.toJson(locations))

    fun getCachedLocations(): List<ParkingLocation> {
        val entry = getJson(KEY_LOCATIONS) ?: return emptyList()
        val type = object : TypeToken<List<ParkingLocation>>() {}.type
        return gson.fromJson(entry.first, type) ?: emptyList()
    }

    fun clearAll() {
        writableDatabase.delete("offline_cache", null, null)
    }

    companion object {
        private const val DB_NAME = "parkwise_offline_cache.db"
        private const val DB_VERSION = 1
        private const val KEY_PERMITS = "cached_permits"
        private const val KEY_BOOKINGS = "cached_bookings"
        private const val KEY_VEHICLES = "cached_vehicles"
        private const val KEY_LOCATIONS = "cached_locations"
    }
}
