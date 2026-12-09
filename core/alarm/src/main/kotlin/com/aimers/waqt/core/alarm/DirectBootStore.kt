// A copy of the next booked alarms in device-protected storage, readable before the user first
// unlocks after a reboot (when Room and DataStore are still encrypted). Lets the app rebook
// Fajr after an overnight restart without waiting for an unlock (NFR-04, AT-04).

package com.aimers.waqt.core.alarm

import android.content.Context
import android.os.UserManager
import com.aimers.waqt.core.domain.model.AdhanSound
import com.aimers.waqt.core.domain.model.AlarmKind
import com.aimers.waqt.core.domain.model.Prayer
import com.aimers.waqt.core.domain.model.ScheduledAlarm
import java.time.Instant

class DirectBootStore internal constructor(
    context: Context,
) {
    private val prefs = context.createDeviceProtectedStorageContext().getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun save(alarms: List<ScheduledAlarm>) {
        prefs.edit().putStringSet(KEY, alarms.map(::encode).toSet()).apply()
    }

    fun load(): List<ScheduledAlarm> =
        prefs
            .getStringSet(KEY, emptySet())
            .orEmpty()
            .mapNotNull(::decode)
            .sortedBy { it.triggerAt }

    private fun encode(a: ScheduledAlarm) =
        listOf(
            a.id,
            a.kind.name,
            a.prayer?.name.orEmpty(),
            a.triggerAt.toEpochMilli(),
            a.sound.name,
            a.fajrVersion,
            a.playOnSilent?.toString().orEmpty(),
            a.clamped,
        ).joinToString(SEP)

    private fun decode(s: String): ScheduledAlarm? {
        val f = s.split(SEP)
        if (f.size != FIELDS) return null
        return ScheduledAlarm(
            id = f[0],
            kind = AlarmKind.entries.firstOrNull { it.name == f[1] } ?: return null,
            prayer = Prayer.entries.firstOrNull { it.name == f[2] },
            triggerAt = Instant.ofEpochMilli(f[3].toLongOrNull() ?: return null),
            sound = AdhanSound.entries.firstOrNull { it.name == f[4] } ?: AdhanSound.MAKKAH,
            fajrVersion = f[5].toBoolean(),
            playOnSilent = f[6].takeIf { it.isNotEmpty() }?.toBoolean(),
            clamped = f[7].toBoolean(),
        )
    }

    companion object {
        private const val FILE = "direct_boot_alarms"
        private const val KEY = "next"
        private const val SEP = "|"
        private const val FIELDS = 8

        /** False after a reboot until the user unlocks once: app storage is unreadable then. */
        fun isUserUnlocked(context: Context): Boolean = context.getSystemService(UserManager::class.java).isUserUnlocked
    }
}
