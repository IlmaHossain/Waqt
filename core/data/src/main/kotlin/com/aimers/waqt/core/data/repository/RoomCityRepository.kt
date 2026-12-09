// Offline city search and nearest-city lookup over the prepackaged city database
// (FR-LOC-01, FR-LOC-02). Queries are NFC-normalised so Bangla input matches stored names.

package com.aimers.waqt.core.data.repository

import com.aimers.waqt.core.database.city.CityDao
import com.aimers.waqt.core.database.city.CityEntity
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.LocalizedName
import com.aimers.waqt.core.domain.repository.CityRepository
import java.text.Normalizer
import java.time.DateTimeException
import java.time.ZoneId
import javax.inject.Inject
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

class RoomCityRepository
    @Inject
    constructor(
        private val dao: CityDao,
    ) : CityRepository {
        override suspend fun search(
            query: String,
            limit: Int,
        ): List<City> {
            val match = toFtsPrefixQuery(query) ?: return emptyList()
            return dao.search(match, limit).mapNotNull { it.toDomain() }
        }

        override suspend fun nearest(
            latitude: Double,
            longitude: Double,
        ): City? {
            // Widen the box until it holds at least one city (sparse areas, small islands).
            for (degrees in SEARCH_BOX_DEGREES) {
                val candidates =
                    dao.inBox(
                        latitude - degrees,
                        latitude + degrees,
                        longitude - degrees,
                        longitude + degrees,
                    )
                if (candidates.isNotEmpty()) {
                    return candidates
                        .minBy { distanceKm(latitude, longitude, it.latitude, it.longitude) }
                        .toDomain()
                }
            }
            return null
        }

        private companion object {
            val SEARCH_BOX_DEGREES = listOf(0.5, 1.5, 4.0, 10.0)
            const val EARTH_RADIUS_KM = 6371.0
        }

        private fun distanceKm(
            lat1: Double,
            lon1: Double,
            lat2: Double,
            lon2: Double,
        ): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            return 2 * EARTH_RADIUS_KM * asin(sqrt(a))
        }
    }

/**
 * Turns user input into an FTS4 MATCH expression where every word is a prefix term, e.g.
 * "new yor" → `new* yor*`. FTS syntax characters are removed so input can't break the query.
 * @return `null` when nothing searchable is left.
 */
internal fun toFtsPrefixQuery(input: String): String? {
    val words =
        Normalizer
            .normalize(input, Normalizer.Form.NFC)
            .lowercase()
            .replace(Regex("[\"*:^()\\-+]"), " ")
            .split(Regex("\\s+"))
            .filter { it.isNotBlank() && it.uppercase() !in FTS_OPERATORS }
    return if (words.isEmpty()) null else words.joinToString(" ") { "$it*" }
}

private val FTS_OPERATORS = setOf("AND", "OR", "NOT", "NEAR")

internal fun CityEntity.toDomain(): City? =
    try {
        City(
            id = id,
            name = LocalizedName(name, nameBn),
            region = region?.let { LocalizedName(it, regionBn) },
            countryCode = countryCode,
            latitude = latitude,
            longitude = longitude,
            zoneId = ZoneId.of(timezone),
        )
    } catch (e: DateTimeException) {
        null
    }
