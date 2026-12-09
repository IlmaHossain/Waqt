// Wraps the settings DataStore so it is never read or written before the user first unlocks
// the phone after a reboot. Then the file is encrypted and looks missing; DataStore would
// cache the defaults (e.g. "onboarding not done") for the rest of the process and the app
// would cancel every alarm. Reads before unlock fail with an IOException instead.

package com.aimers.waqt.core.datastore

import android.content.Context
import android.os.UserManager
import androidx.datastore.core.DataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import java.io.IOException

internal class UnlockGuardedDataStore<T>(
    private val context: Context,
    private val delegate: DataStore<T>,
) : DataStore<T> {
    override val data: Flow<T> =
        flow {
            checkUnlocked()
            emitAll(delegate.data)
        }

    override suspend fun updateData(transform: suspend (t: T) -> T): T {
        checkUnlocked()
        return delegate.updateData(transform)
    }

    private fun checkUnlocked() {
        if (!context.getSystemService(UserManager::class.java).isUserUnlocked) {
            throw IOException("User settings are unavailable until the phone is unlocked once after restart")
        }
    }
}
