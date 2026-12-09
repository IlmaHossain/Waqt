// DeviceLocationProvider implementation: a single coarse fix, Fused Location first, then
// LocationManager (network, then passive/last known) for phones without Play services.
// Times out instead of waiting forever when location is switched off.

package com.aimers.waqt.core.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.aimers.waqt.core.domain.repository.DeviceLocationProvider
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.coroutines.resume

class AndroidDeviceLocationProvider
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : DeviceLocationProvider {
        override fun hasPermission(): Boolean =
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED

        @SuppressLint("MissingPermission") // Checked by hasPermission() first.
        override suspend fun currentCoordinates(): Pair<Double, Double>? {
            if (!hasPermission()) return null
            val location =
                withTimeoutOrNull(TIMEOUT_MS) {
                    (if (hasPlayServices()) fusedLocation() else null) ?: platformLocation()
                }
            return location?.let { it.latitude to it.longitude }
        }

        private fun hasPlayServices(): Boolean =
            GoogleApiAvailability.getInstance().isGooglePlayServicesAvailable(context) == ConnectionResult.SUCCESS

        @SuppressLint("MissingPermission")
        private suspend fun fusedLocation(): Location? =
            suspendCancellableCoroutine { cont ->
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cancel = CancellationTokenSource()
                client
                    .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancel.token)
                    .addOnSuccessListener { location ->
                        if (location != null) {
                            cont.resume(location)
                        } else {
                            // No fresh fix; fall back to the last known one.
                            client.lastLocation
                                .addOnSuccessListener { cont.resume(it) }
                                .addOnFailureListener { cont.resume(null) }
                        }
                    }.addOnFailureListener { cont.resume(null) }
                cont.invokeOnCancellation { cancel.cancel() }
            }

        @SuppressLint("MissingPermission")
        private suspend fun platformLocation(): Location? {
            val manager = context.getSystemService(LocationManager::class.java) ?: return null
            val provider = LocationManager.NETWORK_PROVIDER
            if (!manager.isProviderEnabled(provider)) {
                return manager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER)
            }
            return suspendCancellableCoroutine { cont ->
                val signal = CancellationSignal()
                LocationManagerCompat.getCurrentLocation(
                    manager,
                    provider,
                    signal,
                    ContextCompat.getMainExecutor(context),
                ) {
                    cont.resume(it ?: manager.getLastKnownLocation(LocationManager.PASSIVE_PROVIDER))
                }
                cont.invokeOnCancellation { signal.cancel() }
            }
        }

        private companion object {
            const val TIMEOUT_MS = 15_000L
        }
    }
