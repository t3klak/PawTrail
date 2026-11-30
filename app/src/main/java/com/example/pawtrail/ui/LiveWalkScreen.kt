// Reference: GenAI see prompts 2, 3, 4, 5, 6 in report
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

// Live Walk: records the walk's route from live GPS updates (Week 11 Location lab, Example 1),
// shows it on a Google Map with a Polyline (Week 11 Location lab, Example 2),
// and shows a timer and the distance walked.
// Changed in prompt 3: Google Map with the route line, start marker and camera following the walker.
// Changed in prompt 4: fusedClient.lastLocation gives a first position straight away.
// Changed in prompt 5: Initialized MapsInitializer and added try-catch protection around CameraUpdateFactory to prevent NullPointerException
// Changed in prompt 6: Added RouteVisualizerCanvas and view mode selector (Google Map vs Route Canvas) so route and points are drawn on screen
// Prompt 5 and 6 changes are no longer needed and have been removed from the code.

@SuppressLint("MissingPermission") // we always check permission before requesting updates
@Composable
// Changed in prompt 8: Finish now passes the walk's time, distance and route out to be saved.
fun LiveWalkScreen(onFinishWalk: (durationSeconds: Long, distanceMeters: Double, route: String) -> Unit) {
    val context = LocalContext.current

    // The client that talks to GPS / Wi-Fi / cell towers for us (created once). From the lab.
    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }

    // Has the user allowed location?
    var hasPermission by remember { mutableStateOf(context.hasLocationPermission()) }

    // Every GPS point recorded during this walk: this is the route.
    val routePoints = remember { mutableStateListOf<LatLng>() }

    // Total distance walked so far, in metres.
    var distanceMeters by remember { mutableDoubleStateOf(0.0) }

    // Seconds since the walk started.
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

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

    // Runs each time a new location arrives: add it to the route and add up the distance.
    // Changed from the lab: we keep every point, and measure the gap to the previous one.
    val locationCallback = remember {
        object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                val newPoint = LatLng(loc.latitude, loc.longitude)

                // Distance from the previous point, using Location.distanceBetween (Lab 11, Example 2).
                routePoints.lastOrNull()?.let { previous ->
                    val gap = FloatArray(1)
                    Location.distanceBetween(
                        previous.latitude, previous.longitude,
                        newPoint.latitude, newPoint.longitude,
                        gap
                    )
                    // Ignore tiny jumps (under 3 m): GPS "wobbles" a bit even when standing still.
                    if (gap[0] >= 3f) distanceMeters += gap[0]
                }

                routePoints.add(newPoint)
            }
        }
    }

    // Listen only while the screen is visible (Compose version of onStart/onStop). From the lab.
    LifecycleStartEffect(hasPermission) {
        if (hasPermission) {
            // Changed in prompt 4: Fetch immediate initial location on permission grant
            fusedClient.lastLocation.addOnSuccessListener { loc ->
                if (loc != null && routePoints.isEmpty()) {
                    routePoints.add(LatLng(loc.latitude, loc.longitude))
                }
            }
            fusedClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper())
        }
        onStopOrDispose { fusedClient.removeLocationUpdates(locationCallback) }
    }

    // Timer: add one second, every second, while this screen is open.
    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000)
            elapsedSeconds++
        }
    }

    // Where the map camera is looking. Starts in Dublin until the first GPS point arrives.
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(
            routePoints.lastOrNull() ?: LatLng(53.3498, -6.2603), 16f
        )
    }

    // Move the camera to the newest point each time one arrives.
    // try/catch: a point can arrive before the map has finished loading; skip the move if so.
    LaunchedEffect(routePoints.size) {
        routePoints.lastOrNull()?.let { latestPoint ->
            try {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(latestPoint, 17f)
                )
            } catch (_: Exception) {
                // Ignore if Google Maps SDK has not initialized CameraUpdateFactory yet
            }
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

            // GPS points recorded so far (useful when testing)
            Text(
                text = stringResource(R.string.gps_points_recorded, routePoints.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Map area showing the walk's route
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    // Google Map showing the walk's route (adapted from Lab 11, Example 2):
                    // the blue dot is the user's position, the orange line is the route walked so far.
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
                                width = 14f
                            )
                        }

                        // Mark start point
                        routePoints.firstOrNull()?.let { startPoint ->
                            Marker(
                                state = remember(startPoint) { MarkerState(position = startPoint) },
                                title = stringResource(R.string.start_walk)
                            )
                        }
                    }

                    // Shown on top of the map until the first GPS point arrives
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
            onClick = {
                // Turn the GPS points into text ("lat,lng;lat,lng;...") so they can be stored.
                val routeText = routePoints.joinToString(";") { "${it.latitude},${it.longitude}" }
                onFinishWalk(elapsedSeconds, distanceMeters, routeText)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = stringResource(R.string.finish))
        }
    }
}