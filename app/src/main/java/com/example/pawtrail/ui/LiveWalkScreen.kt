// Reference: GenAI see prompts 2, 3, 4, 5, 6 in report
package com.example.pawtrail.ui

import android.annotation.SuppressLint
import android.location.Location
import android.os.Looper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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

// Changed in prompt 3: Added Google Map displaying live polyline route, start/current markers, and animated camera updates
// Changed in prompt 4: Added fusedClient.lastLocation for immediate initial location fix
// Changed in prompt 5: Initialized MapsInitializer and added try-catch protection around CameraUpdateFactory to prevent NullPointerException
// Changed in prompt 6: Added RouteVisualizerCanvas and view mode selector (Google Map vs Route Canvas) so route and points are drawn on screen
@SuppressLint("MissingPermission")
@Composable
fun LiveWalkScreen(onFinishWalk: () -> Unit) {
    val context = LocalContext.current

    val fusedClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    var hasPermission by remember { mutableStateOf(context.hasLocationPermission()) }

    val routePoints = remember { mutableStateListOf<LatLng>() }
    var distanceMeters by remember { mutableDoubleStateOf(0.0) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }
    var showRouteCanvas by remember { mutableStateOf(false) }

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

    LaunchedEffect(Unit) {
        // Changed in prompt 5: Initialize MapsInitializer to protect CameraUpdateFactory
        try {
            com.google.android.gms.maps.MapsInitializer.initialize(context)
        } catch (_: Exception) {}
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

    // Changed in prompt 3 & 5: Auto-center camera whenever GPS location changes, with try-catch safety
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

            // Changed in prompt 6: FilterChips to switch between Google Map and Route Canvas
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.gps_points_recorded, routePoints.size),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = !showRouteCanvas,
                        onClick = { showRouteCanvas = false },
                        label = { Text("Google Map") }
                    )
                    FilterChip(
                        selected = showRouteCanvas,
                        onClick = { showRouteCanvas = true },
                        label = { Text("Route Canvas") }
                    )
                }
            }

            // Map Area displaying walk route
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                shape = RoundedCornerShape(20.dp)
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    if (showRouteCanvas) {
                        // Changed in prompt 6: RouteVisualizerCanvas renders path and breadcrumbs dynamically
                        RouteVisualizerCanvas(routePoints = routePoints)
                    } else {
                        // Changed in prompt 3: GoogleMap displaying polyline and markers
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

// Changed in prompt 6: RouteVisualizerCanvas to render live walk path line and GPS breadcrumbs visually
@Composable
fun RouteVisualizerCanvas(
    routePoints: List<LatLng>,
    modifier: Modifier = Modifier
) {
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.tertiary
    val onSurfaceColor = MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceContainerLowest)
    ) {
        if (routePoints.isEmpty()) {
            Text(
                text = stringResource(R.string.waiting_for_gps),
                modifier = Modifier.align(Alignment.Center),
                style = MaterialTheme.typography.bodyMedium,
                color = onSurfaceColor
            )
        } else {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val padding = 80f
                val minLat = routePoints.minOf { it.latitude }
                val maxLat = routePoints.maxOf { it.latitude }
                val minLng = routePoints.minOf { it.longitude }
                val maxLng = routePoints.maxOf { it.longitude }

                val latSpan = if (maxLat - minLat < 0.0001) 0.0001 else maxLat - minLat
                val lngSpan = if (maxLng - minLng < 0.0001) 0.0001 else maxLng - minLng

                fun LatLng.toOffset(): Offset {
                    val x = padding + (longitude - minLng) / lngSpan * (size.width - 2 * padding)
                    val y = padding + (maxLat - latitude) / latSpan * (size.height - 2 * padding)
                    return Offset(x.toFloat(), y.toFloat())
                }

                val offsets = routePoints.map { it.toOffset() }

                // Draw connecting path line
                if (offsets.size >= 2) {
                    val path = Path().apply {
                        moveTo(offsets.first().x, offsets.first().y)
                        for (i in 1 until offsets.size) {
                            lineTo(offsets[i].x, offsets[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = primaryColor,
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }

                // Draw intermediate breadcrumb points
                offsets.forEachIndexed { index, offset ->
                    val color = when (index) {
                        0 -> Color(0xFF4CAF50) // Green for Start
                        offsets.lastIndex -> Color(0xFFE91E63) // Pink/Red for Current
                        else -> secondaryColor
                    }
                    val radius = when (index) {
                        0, offsets.lastIndex -> 12.dp.toPx()
                        else -> 6.dp.toPx()
                    }
                    drawCircle(color = color, radius = radius, center = offset)
                }
            }
        }
    }
}
