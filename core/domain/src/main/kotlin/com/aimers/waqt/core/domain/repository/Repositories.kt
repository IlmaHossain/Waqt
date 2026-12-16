// Repository interfaces (ports) the domain needs: settings, preferences, location, cities,
// device location, language, reminder rules, and the alarm engine (scheduler, bookings, adhan
// log, device status, sound preview), and the compass sensor with magnetic declination. The data layer implements them and Hilt
// binds them; the domain never knows how or where data is stored.

package com.aimers.waqt.core.domain.repository

import com.aimers.waqt.core.domain.model.AdhanLogEntry
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.AppLanguage
import com.aimers.waqt.core.domain.model.AppPreferences
import com.aimers.waqt.core.domain.model.CalculationSettings
import com.aimers.waqt.core.domain.model.City
import com.aimers.waqt.core.domain.model.CompassReading
import com.aimers.waqt.core.domain.model.DeviceStatus
import com.aimers.waqt.core.domain.model.GeoLocation
import com.aimers.waqt.core.domain.model.LocationMode
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ReminderRule
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import java.time.Instant

interface CalculationSettingsRepository {
    val settings: Flow<CalculationSettings>

    suspend fun update(transform: (CalculationSettings) -> CalculationSettings)
}

interface AppPreferencesRepository {
    val preferences: Flow<AppPreferences>

    suspend fun update(transform: (AppPreferences) -> AppPreferences)
}

interface LocationRepository {
    /** The location used for prayer times, or `null` before onboarding picks one. */
    val currentLocation: Flow<GeoLocation?>

    val locationMode: Flow<LocationMode>

    suspend fun setLocation(
        location: GeoLocation,
        mode: LocationMode,
    )
}

/** Read-only offline city index (FR-LOC-02). */
interface CityRepository {
    /** Prefix search on English, ASCII and Bangla names, biggest cities first. */
    suspend fun search(
        query: String,
        limit: Int = 20,
    ): List<City>

    /** The closest city to the coordinates, used to name a GPS fix and find its time zone. */
    suspend fun nearest(
        latitude: Double,
        longitude: Double,
    ): City?
}

/** The phone's approximate position (coarse permission only, FR-LOC-01). */
interface DeviceLocationProvider {
    fun hasPermission(): Boolean

    /** @return latitude/longitude, or `null` if unavailable (permission denied, no fix, location off). */
    suspend fun currentCoordinates(): Pair<Double, Double>?
}

/** Per-app UI language. The platform stores it; this port only reads and changes it. */
interface AppLanguageRepository {
    fun currentLanguage(): AppLanguage

    fun setLanguage(language: AppLanguage)
}

interface ReminderRuleRepository {
    /** One rule per prayer (FR-ADH-01), seeded with DefaultReminderRules on first run. */
    val rules: Flow<List<ReminderRule>>

    suspend fun save(rule: ReminderRule)

    suspend fun setEnabled(
        prayer: Prayer,
        enabled: Boolean,
    )
}

/** Books alarms with the system (AlarmManager). Implemented in :core:alarm. */
interface AlarmScheduler {
    /** Replaces every booked prayer alarm with [alarms] (the next 1–2). Snooze/test are untouched. */
    fun replaceUpcoming(alarms: List<ScheduledAlarm>)

    /** Books a snooze or test alarm, replacing any earlier one of the same kind. */
    fun scheduleOneOff(alarm: ScheduledAlarm)

    fun cancelOneOff(kind: AlarmKind)

    /** Exact alarms allowed (Android 12+ "Alarms & reminders"). Without it alarms may be late (FR-ADH-16). */
    fun canScheduleExact(): Boolean
}

/** What is currently booked, for missed-adhan detection and diagnostics (SRS §6 `scheduled_alarm`). */
interface ScheduledAlarmRepository {
    val booked: Flow<List<ScheduledAlarm>>

    suspend fun current(): List<ScheduledAlarm>

    /** Replaces bookings of [kinds] with [alarms]. */
    suspend fun replace(
        kinds: Set<AlarmKind>,
        alarms: List<ScheduledAlarm>,
    )

    suspend fun remove(id: String)
}

/** Adhan outcomes, rolling 30 days (SRS §6 `adhan_log`, FR-REL-05). */
interface AdhanLogRepository {
    val latest: Flow<AdhanLogEntry?>

    suspend fun record(entry: AdhanLogEntry)

    suspend fun hasOutcome(alarmId: String): Boolean

    suspend fun pruneBefore(instant: Instant)
}

/** Reads the phone settings that affect the adhan (FR-REL-01). Implemented in :core:alarm. */
interface DeviceStatusProvider {
    fun current(): DeviceStatus
}

/** Plays a short preview of a sound in the sound picker (FR-ADH-08). */
interface SoundPreviewPlayer {
    /** The sound currently previewing, or `null`. */
    val playing: StateFlow<AdhanSound?>

    /** False on phones without a vibrator: "Vibrate only" then has no preview (FR-ADH-08). */
    val canVibrate: Boolean

    fun play(
        sound: AdhanSound,
        fajrVersion: Boolean,
    )

    fun stop()
}

/** The phone's orientation sensor (FR-QIB-02). Implemented in :core:location. */
interface CompassSensor {
    /** False on phones without a magnetometer / rotation-vector sensor (FR-QIB-06). */
    fun isAvailable(): Boolean

    /** Readings while collected; the sensor is unregistered when collection stops (NFR-09). */
    fun readings(): Flow<CompassReading>
}

/** Magnetic declination, to turn magnetic north into true north (FR-QIB-02). */
interface DeclinationProvider {
    fun declinationDegrees(
        latitude: Double,
        longitude: Double,
        at: Instant,
    ): Float
}
