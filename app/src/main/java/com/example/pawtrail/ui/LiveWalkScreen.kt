// Reference: GenAI see prompts 3, 4, 7, 8, 12, 21 in report
package com.example.pawtrail.ui

import android.annotation.SuppressLint
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorManager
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pawtrail.R
import com.example.pawtrail.location.LOCATION_PERMISSIONS
import com.example.pawtrail.location.hasLocationPermission
import com.example.pawtrail.sensors.STEP_PERMISSIONS
import com.example.pawtrail.sensors.hasStepPermission
import com.example.pawtrail.tracking.WalkTracker
import com.example.pawtrail.tracking.WalkTrackingService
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

// Live Walk: shows the walk being recorded, on a Google Map with the route as a Polyline
// (Week 11 Location lab), with the time, steps and distance.
// Changed in prompt 3: Google Map with the route line, start marker and camera following the walker.
// Changed in prompt 8: Finish passes the walk's time, distance and route out to be saved.
// Changed in prompt 12: steps added.
// the recording (GPS, steps, timer) moved into WalkTrackingService, a foreground
// service, so it keeps going with the screen off. This screen now only starts/stops it and shows WalkTracker.

@SuppressLint("MissingPermission") // the map's blue dot is only turned on when permission is granted
@Composable
fun LiveWalkScreen(onFinishWalk: (durationSeconds: Long, distanceMeters: Double, route: String, steps: Int) -> Unit) {
    val context = LocalContext.current

    // Has the user allowed location / physical activity?
    var hasPermission by remember { mutableStateOf(context.hasLocationPermission()) }
    var hasStepPermission by remember { mutableStateOf(context.hasStepPermission()) }

    // Does this phone have a step counter? (only used to explain a "–")
    val stepSensorAvailable = remember {
        (context.getSystemService(Context.SENSOR_SERVICE) as SensorManager)
            .getDefaultSensor(Sensor.TYPE_STEP_COUNTER) != null
    }

    // They don't live in this screen, so they keep going in the background and survive rotation.
    val routePoints by WalkTracker.routePoints.collectAsStateWithLifecycle()
    val distanceMeters by WalkTracker.distanceMeters.collectAsStateWithLifecycle()
    val elapsedSeconds by WalkTracker.elapsedSeconds.collectAsStateWithLifecycle()
    val steps by WalkTracker.steps.collectAsStateWithLifecycle()

    // Asks for location and physical activity together, then checks each one (prompt 12).
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        hasPermission = context.hasLocationPermission()
        hasStepPermission = context.hasStepPermission()
    }

    // Ask straight away when the screen opens, if not already allowed.
    LaunchedEffect(Unit) {
        if (!hasPermission || !hasStepPermission) {
            permissionLauncher.launch(LOCATION_PERMISSIONS + STEP_PERMISSIONS)
        }
    }

    // If a walk is already running (the user came back to it), the service ignores this.
    LaunchedEffect(hasPermission) {
        if (hasPermission) WalkTrackingService.start(context)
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
                cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(latestPoint, 17f))
            } catch (_: Exception) {
                // the map isn't ready yet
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
            Button(onClick = { permissionLauncher.launch(LOCATION_PERMISSIONS + STEP_PERMISSIONS) }) {
                Text(stringResource(R.string.allow_location))
            }
        } else {
            // Time, steps and distance
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LiveStat(
                        label = stringResource(R.string.label_time),
                        value = "%02d:%02d".format(elapsedSeconds / 60, elapsedSeconds % 60),
                        alignment = Alignment.Start
                    )
                    LiveStat(
                        label = stringResource(R.string.label_steps),
                        value = if (stepSensorAvailable && hasStepPermission) stringResource(R.string.steps_count, steps) else "–",
                        alignment = Alignment.CenterHorizontally
                    )
                    LiveStat(
                        label = stringResource(R.string.label_distance),
                        value = stringResource(R.string.distance_walked, distanceMeters / 1000),
                        alignment = Alignment.End
                    )
                }
            }

            // Why steps show "–"
            when {
                !stepSensorAvailable -> Text(
                    stringResource(R.string.steps_no_sensor),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                !hasStepPermission -> Text(
                    stringResource(R.string.steps_no_permission),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            // GPS points recorded so far (useful when testing)
            Text(
                text = stringResource(R.string.gps_points_recorded, routePoints.size),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Map with the route walked so far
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
                        uiSettings = MapUiSettings(zoomControlsEnabled = true, myLocationButtonEnabled = true)
                    ) {
                        if (routePoints.size >= 2) {
                            Polyline(points = routePoints, color = MaterialTheme.colorScheme.primary, width = 14f)
                        }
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
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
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
                // Take the walk's values, stop the service, then hand the walk on to be saved.
                val routeText = routePoints.joinToString(";") { "${it.latitude},${it.longitude}" }
                val seconds = elapsedSeconds
                val meters = distanceMeters
                val walkSteps = steps
                WalkTrackingService.stop(context)
                onFinishWalk(seconds, meters, routeText, walkSteps)
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = stringResource(R.string.finish))
        }
    }
}

// One stat in a stats card (a small label with a big number under it). Prompt 12.
@Composable
fun LiveStat(label: String, value: String, alignment: Alignment.Horizontal) {
    Column(horizontalAlignment = alignment) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}