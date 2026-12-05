package app.tinks.tink.plant

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.net.Uri
import android.os.CancellationSignal
import androidx.core.content.ContextCompat
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

data class PlantCoordinates(
    val latitude: Double,
    val longitude: Double,
)

object PlantLocationHelper {

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || fine
    }

    /**
     * Reads GPS coordinates embedded in a gallery image's EXIF metadata if present.
     */
    fun readExifCoordinates(context: Context, uri: Uri): PlantCoordinates? = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val latLong = ExifInterface(stream).latLong ?: return@use null
            PlantCoordinates(latitude = latLong[0], longitude = latLong[1])
        }
    }.getOrNull()

    /**
     * Best-effort fast retrieval of the device's current or freshest cached location.
     * Never throws and times out quickly so plant identification is never blocked.
     */
    @SuppressLint("MissingPermission")
    suspend fun getBestEffortLocation(
        context: Context,
        timeoutMs: Long = 1500L,
    ): PlantCoordinates? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null

        val providers = listOf(
            LocationManager.FUSED_PROVIDER,
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER,
        )

        var freshest: Location? = null
        for (provider in providers) {
            val loc = runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            if (loc != null && (freshest == null || loc.time > freshest.time)) {
                freshest = loc
            }
        }

        // If cached location is reasonably fresh (within 30 minutes), return immediately.
        val nowMs = System.currentTimeMillis()
        if (freshest != null && nowMs - freshest.time <= 30 * 60 * 1000L) {
            return PlantCoordinates(freshest.latitude, freshest.longitude)
        }

        // Otherwise try a quick single current-location fix on the first enabled provider.
        val activeProvider = providers.firstOrNull { provider ->
            provider != LocationManager.PASSIVE_PROVIDER &&
                runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
        }
        val liveFix = if (activeProvider != null) {
            withTimeoutOrNull(timeoutMs) {
                suspendCancellableCoroutine<Location?> { cont ->
                    val signal = CancellationSignal()
                    cont.invokeOnCancellation { signal.cancel() }
                    runCatching {
                        manager.getCurrentLocation(
                            activeProvider,
                            signal,
                            ContextCompat.getMainExecutor(context),
                        ) { location ->
                            if (cont.isActive) cont.resume(location)
                        }
                    }.onFailure {
                        if (cont.isActive) cont.resume(null)
                    }
                }
            }
        } else {
            null
        }

        val chosen = liveFix ?: freshest ?: return null
        return PlantCoordinates(chosen.latitude, chosen.longitude)
    }
}
