package com.example.pawtrail.ui

import android.annotation.SuppressLint
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleStartEffect
import com.example.pawtrail.R
import com.example.pawtrail.location.LOCATION_PERMISSIONS
import com.example.pawtrail.location.hasLocationPermission
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.model.LatLng

// Live Walk: records the walk's route from live GPS updates.
// The location code is adapted from the Week 11 Location lab, Example 1 ("Where am I?").
@SuppressLint("MissingPermission") // we always check permission before requesting updates
@Composable
fun LiveWalkScreen(onFinishWalk: () -> Unit) {
    val context = LocalContext.current

    // The client that talks to GPS / Wi-Fi / cell towers for us (created once). From the lab.
    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    // Has the user allowed location?
    var hasPermission by remember { mutableStateOf(context.hasLocationPermission()) }

    // Every GPS point recorded during this walk: this is the route.
    // A "state list", so the screen redraws each time a point is added.
    val routePoints = remember { mutableStateListOf<LatLng>() }

    // Shows Android's "Allow location?" popup and receives the answer. From the lab.
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermission = result.values.any { it }
    }

    // Ask straight away when the screen opens, if not already allowed.
    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(LOCATION_PERMISSIONS)
    }

    // How often we want updates: every 5 seconds, high accuracy. From the lab.
    val locationRequest = remember {
        LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
            .setMinUpdateIntervalMillis(2_000L)
            .build()
    }

    // Runs each time a new location arrives: add it to the route.
    // Changed from the lab: instead of showing one position, we keep every point.
    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                routePoints.add(LatLng(loc.latitude, loc.longitude))
            }
        }
    }

    // Listen only while the screen is visible (Compose version of onStart/onStop). From the lab.
    LifecycleStartEffect(hasPermission) {
        if (hasPermission) {
            fusedClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        }
        onStopOrDispose { fusedClient.removeLocationUpdates(locationCallback) }
    }

    // ----- UI (temporary: the map, timer and distance come next) -----
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!hasPermission) {
            Text(stringResource(R.string.location_permission_needed))
            Button(onClick = { permissionLauncher.launch(LOCATION_PERMISSIONS) }) {
                Text(stringResource(R.string.allow_location))
            }
        } else {
            val last = routePoints.lastOrNull()
            Text(
                text = if (last == null) stringResource(R.string.waiting_for_gps)
                else stringResource(R.string.current_position, last.latitude, last.longitude),
                style = MaterialTheme.typography.titleMedium
            )
            Text(stringResource(R.string.gps_points_recorded, routePoints.size))
        }

        Button(onClick = onFinishWalk) {
            Text(stringResource(R.string.finish))
        }
    }
}