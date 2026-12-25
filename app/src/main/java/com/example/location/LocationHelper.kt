package com.example.location

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

data class CapturedLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String,
)

object LocationHelper {

    @SuppressLint("MissingPermission")
    suspend fun fetchCurrentLocation(context: Context): CapturedLocation? =
        withContext(Dispatchers.IO) {
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                val cts = CancellationTokenSource()
                val location = client.getCurrentLocation(
                    Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                    cts.token,
                ).await() ?: client.lastLocation.await() ?: return@withContext null

                val label = resolveLabel(context, location.latitude, location.longitude)
                CapturedLocation(
                    latitude = location.latitude,
                    longitude = location.longitude,
                    label = label,
                )
            } catch (_: Exception) {
                null
            }
        }

    @Suppress("DEPRECATION")
    private fun resolveLabel(context: Context, lat: Double, lon: Double): String {
        return try {
            if (!Geocoder.isPresent()) return "%.4f, %.4f".format(lat, lon)
            val geocoder = Geocoder(context, Locale.getDefault())
            val addresses = geocoder.getFromLocation(lat, lon, 1)
            val addr = addresses?.firstOrNull()
            val parts = listOfNotNull(
                addr?.locality ?: addr?.subAdminArea,
                addr?.adminArea,
                addr?.countryName,
            ).filter { it.isNotBlank() }
            if (parts.isNotEmpty()) parts.joinToString(", ").take(160)
            else "%.4f, %.4f".format(lat, lon)
        } catch (_: Exception) {
            "%.4f, %.4f".format(lat, lon)
        }
    }

    fun deviceModel(): String =
        "${Build.MANUFACTURER} ${Build.MODEL}".trim().take(120)

    fun androidVersion(): String =
        "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})".take(40)
}
