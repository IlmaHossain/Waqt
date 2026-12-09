// Queries on the offline city index: full-text prefix search (English, ASCII or Bangla)
// and a bounding-box lookup used to find the nearest city to a GPS fix.

package com.aimers.waqt.core.database.city

import androidx.room.Dao
import androidx.room.Query

@Dao
interface CityDao {
    /** @param match an FTS4 MATCH expression, e.g. `chatt*` or `চট্ট*`. Biggest cities first. */
    @Query(
        """
        SELECT city.* FROM city
        JOIN city_fts ON city.id = city_fts.rowid
        WHERE city_fts MATCH :match
        ORDER BY city.population DESC
        LIMIT :limit
        """,
    )
    suspend fun search(
        match: String,
        limit: Int,
    ): List<CityEntity>

    /** Candidates inside a lat/lon box; the caller picks the closest by great-circle distance. */
    @Query(
        """
        SELECT * FROM city
        WHERE latitude BETWEEN :minLat AND :maxLat AND longitude BETWEEN :minLon AND :maxLon
        """,
    )
    suspend fun inBox(
        minLat: Double,
        maxLat: Double,
        minLon: Double,
        maxLon: Double,
    ): List<CityEntity>

    @Query("SELECT COUNT(*) FROM city")
    suspend fun count(): Int
}
