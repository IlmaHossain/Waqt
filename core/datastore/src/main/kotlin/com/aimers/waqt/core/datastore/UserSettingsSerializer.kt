// DataStore serializer for UserSettings: protobuf bytes in, protobuf bytes out. A corrupt
// or unreadable file falls back to defaults instead of crashing the app.

@file:OptIn(ExperimentalSerializationApi::class)

package com.aimers.waqt.core.datastore

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.Serializer
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.SerializationException
import kotlinx.serialization.protobuf.ProtoBuf
import java.io.InputStream
import java.io.OutputStream

object UserSettingsSerializer : Serializer<UserSettings> {
    override val defaultValue: UserSettings = UserSettings()

    override suspend fun readFrom(input: InputStream): UserSettings =
        try {
            ProtoBuf.decodeFromByteArray(UserSettings.serializer(), input.readBytes())
        } catch (e: SerializationException) {
            throw CorruptionException("Cannot read user settings", e)
        } catch (e: IndexOutOfBoundsException) {
            // Truncated protobuf bytes surface as this rather than SerializationException.
            throw CorruptionException("Cannot read user settings", e)
        } catch (e: IllegalArgumentException) {
            throw CorruptionException("Cannot read user settings", e)
        }

    override suspend fun writeTo(
        t: UserSettings,
        output: OutputStream,
    ) {
        output.write(ProtoBuf.encodeToByteArray(UserSettings.serializer(), t))
    }
}
