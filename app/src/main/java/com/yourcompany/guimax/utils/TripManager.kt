package com.yourcompany.guimax.utils

import android.content.Context
import android.content.SharedPreferences
import com.yourcompany.guimax.data.model.TourismItem
import org.json.JSONArray

class TripManager private constructor(context: Context) {

    private val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun idsForKey(key: String): MutableSet<String> =
        prefs.getStringSet(key, emptySet())?.toMutableSet() ?: mutableSetOf()

    // Trip items (Agregar al viaje)
    fun isAdded(id: String): Boolean = idsForKey(KEY_TRIP).contains(id)

    fun toggleTrip(id: String): Boolean {
        val ids = idsForKey(KEY_TRIP)
        return if (ids.contains(id)) {
            ids.remove(id)
            prefs.edit().putStringSet(KEY_TRIP, ids).apply()
            false
        } else {
            ids.add(id)
            prefs.edit().putStringSet(KEY_TRIP, ids).apply()
            true
        }
    }

    fun getTripItems(allItems: List<TourismItem>): List<TourismItem> {
        val ids = idsForKey(KEY_TRIP)
        return allItems.filter { ids.contains(it.id) }
    }

    // Saved / favorites (❤️ Guardar)
    fun isSaved(id: String): Boolean = idsForKey(KEY_SAVED).contains(id)

    fun toggleSaved(id: String): Boolean {
        val ids = idsForKey(KEY_SAVED)
        return if (ids.contains(id)) {
            ids.remove(id)
            prefs.edit().putStringSet(KEY_SAVED, ids).apply()
            false
        } else {
            ids.add(id)
            prefs.edit().putStringSet(KEY_SAVED, ids).apply()
            true
        }
    }

    fun getSavedItems(allItems: List<TourismItem>): List<TourismItem> {
        val ids = idsForKey(KEY_SAVED)
        return allItems.filter { ids.contains(it.id) }
    }

    fun clear() {
        prefs.edit().remove(KEY_TRIP).apply()
        prefs.edit().remove(KEY_SAVED).apply()
    }

    companion object {
        private const val PREFS_NAME = "trip_prefs"
        private const val KEY_TRIP = "trip_item_ids"
        private const val KEY_SAVED = "saved_item_ids"

        @Volatile
        private var instance: TripManager? = null

        fun getInstance(context: Context): TripManager {
            return instance ?: synchronized(this) {
                instance ?: TripManager(context.applicationContext).also { instance = it }
            }
        }
    }
}
