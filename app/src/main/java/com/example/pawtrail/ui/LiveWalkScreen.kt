// Reference: GenAI see prompt 2 in report
package com.example.pawtrail.ui

import android.annotation.SuppressLint
import android.location.Location
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.delay

// Changed in prompt 2: Live Walk with Google Map displaying live polyline route, start/current markers, and animated camera updates
@SuppressLint("MissingPermission")
@Composable
fun LiveWalkScreen(onFinishWalk: () -> Unit) {
    val context = LocalContext.current

    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    var hasPermission by remember { mutableStateOf(context.hasLocationPermission()) }

    val routePoints = remember { mutableStateListOf<LatLng>() }
    var distanceMeters by remember { mutableDoubleStateOf(0.0) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasPermission = result.values.any { it }
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(LOCATION_PERMISSIONS)
    }

    val locationRequest = remember {
        LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5_000L)
            .setMinUpdateIntervalMillis(2_000L)
            .build()
    }

    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val newPoint = LatLng(loc.latitude, loc.longitude)

                routePoints.lastOrNull()?.let { previous ->
                    val gap = FloatArray(1)
                    Location.distanceBetween(
                        previous.latitude, previous.longitude,
                        newPoint.latitude, newPoint.longitude,
                        gap
                    )
                    if (gap[0] >= 3f) distanceMeters += gap[0]
                }

                routePoints.add(newPoint)
            }
        }
    }

    LifecycleStartEffect(hasPermission) {
        if (hasPermission) {
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null && routePoints.isEmpty()) {
                    routePoints.add(LatLng(loc.latitude, loc.longitude))
                }
            }
            fusedClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        }
        onStopOrDispose { fusedClient.removeLocationUpdates(locationCallback) }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            elapsedSeconds++
        }
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            routePoints.lastOrNull() ?: LatLng(52.2297, 21.0122), 16f
        )
    }

    // Auto-center camera whenever a new GPS location is recorded
    LaunchedEffect(routePoints.size) {
        routePoints.lastOrNull()?.let { latestPoint ->
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(latestPoint, 17f)
            )
        }
    }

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
            // Live Walk Stats Card Header
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.label_time),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = stringResource(R.string.label_distance),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(R.string.distance_walked, distanceMeters / 1000),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Text(
                text = stringResource(R.string.gps_points_recorded, routePoints.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Map Area displaying walk route
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    GoogleMap(
                        modifier = Modifier.fillMaxSize(),
                        cameraPositionState = cameraPositionState,
                        properties = MapProperties(isMyLocationEnabled = hasPermission),
                        uiSettings = MapUiSettings(
                            zoomControlsEnabled = true,
                            myLocationButtonEnabled = true
                        )
                    ) {
                        // Draw Polyline connecting all route points
                        if (routePoints.size >= 2) {
                            Polyline(
                                points = routePoints.toList(),
                                color = MaterialTheme.colorScheme.primary,
                                width = 12f
                            )
                        }

                        // Mark start point
                        routePoints.firstOrNull()?.let { startPoint ->
                            Marker(
                                state = remember(startPoint) { MarkerState(position = startPoint) },
                                title = stringResource(R.string.start_walk)
                            )
                        }

                        // Mark current position if multiple points recorded
                        if (routePoints.size > 1) {
                            routePoints.lastOrNull()?.let { currentPoint ->
                                Marker(
                                    state = remember(currentPoint) { MarkerState(position = currentPoint) },
                                    title = stringResource(R.string.title_live_walk)
                                )
                            }
                        }
                    }

                    if (routePoints.isEmpty()) {
                        Card(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(16.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainer
                            )
                        ) {
                            Text(
                                text = stringResource(R.string.waiting_for_gps),
                                modifier = Modifier.padding(16.dp),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        Button(
            onClick = onFinishWalk,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = stringResource(R.string.finish))
        }
    }
}
