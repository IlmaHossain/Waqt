// Room entities for the offline city index (FR-LOC-02): one row per GeoNames city with
// population >= 15,000, plus an FTS4 table over its names for fast prefix search (NFR-07).

package com.aimers.waqt.core.database.city

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Fts4
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * @property id GeoNames id (also the SQLite rowid, linking it to [CityFtsEntity]).
 * @property timezone IANA zone, e.g. "Asia/Dhaka".
 */
@Entity(
    tableName = "city",
    indices = [Index(value = ["latitude", "longitude"])],
)
data class CityEntity(
    @PrimaryKey val id: Long,
    val name: String,
    @ColumnInfo(name = "ascii_name") val asciiName: String,
    @ColumnInfo(name = "name_bn") val nameBn: String?,
    val region: String?,
    @ColumnInfo(name = "region_bn") val regionBn: String?,
    @ColumnInfo(name = "country_code") val countryCode: String,
    val latitude: Double,
    val longitude: Double,
    val timezone: String,
    val population: Long,
)

/**
 * External-content FTS index over [CityEntity] names, so the text is not stored twice.
 * The default "simple" tokenizer keeps Bangla letters and vowel signs inside tokens.
 */
@Fts4(contentEntity = CityEntity::class)
@Entity(tableName = "city_fts")
data class CityFtsEntity(
    val name: String,
    @ColumnInfo(name = "ascii_name") val asciiName: String,
    @ColumnInfo(name = "name_bn") val nameBn: String?,
)
