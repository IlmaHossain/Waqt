// The read-only offline city database (`cities.db`). Room copies it from
// assets/cities.db on first open. Bump the version whenever the asset is regenerated with
// a new schema; destructive migration then simply replaces it with the new asset.

package com.aimers.waqt.core.database.city

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(entities = [CityEntity::class, CityFtsEntity::class], version = 1, exportSchema = true)
abstract class CityDatabase : RoomDatabase() {
    abstract fun cityDao(): CityDao

    companion object {
        const val NAME = "cities.db"
        const val ASSET = "cities.db"
    }
}
