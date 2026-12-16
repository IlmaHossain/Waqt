// The stored settings record. Field numbers (@ProtoNumber) are the on-disk contract:
// never reuse or renumber them; add new fields with new numbers and defaults.
// Enums are stored by name so reordering enum constants can't corrupt data.

@file:OptIn(ExperimentalSerializationApi::class)

package com.aimers.waqt.core.datastore

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.protobuf.ProtoNumber

@Serializable
data class UserSettings(
    // Calculation (FR-PT-02…05)
    @ProtoNumber(1) val calculationMethod: String = "KARACHI",
    @ProtoNumber(2) val madhab: String = "HANAFI",
    /** Empty = automatic by latitude (FR-PT-04). */
    @ProtoNumber(3) val highLatitudeRule: String = "",
    @ProtoNumber(4) val adjustmentsMinutes: Map<String, Int> = emptyMap(),
    @ProtoNumber(5) val customFajrAngle: Double = 18.0,
    @ProtoNumber(6) val customIshaAngle: Double = 18.0,
    // App preferences (FR-SET-01…03)
    @ProtoNumber(10) val themeMode: String = "SYSTEM",
    @ProtoNumber(11) val useDynamicColor: Boolean = false,
    @ProtoNumber(12) val hijriOffsetDays: Int = 0,
    @ProtoNumber(13) val onboardingDone: Boolean = false,
    @ProtoNumber(14) val playOnSilent: Boolean = true,
    @ProtoNumber(15) val playDuringDnd: Boolean = false,
    @ProtoNumber(16) val autostartConfirmed: Boolean = false,
    /** The user chose [hijriOffsetDays] themselves; false = use the location's default (FR-CAL-03). */
    @ProtoNumber(17) val hijriOffsetSet: Boolean = false,
    // Current location (FR-LOC-03)
    @ProtoNumber(20) val location: StoredLocation? = null,
    @ProtoNumber(21) val locationMode: String = "GPS",
)

@Serializable
data class StoredLocation(
    @ProtoNumber(1) val latitude: Double,
    @ProtoNumber(2) val longitude: Double,
    @ProtoNumber(3) val timezone: String,
    @ProtoNumber(4) val nameEn: String = "",
    @ProtoNumber(5) val nameBn: String = "",
    @ProtoNumber(6) val countryCode: String = "",
)
