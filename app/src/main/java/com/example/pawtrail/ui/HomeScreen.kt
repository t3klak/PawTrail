// Reference: GenAI see prompt 2 in report
package com.example.pawtrail.ui
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pawtrail.R
import com.example.pawtrail.data.Dog
import com.example.pawtrail.data.Walk
import com.example.pawtrail.model.HomeViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import android.annotation.SuppressLint
import android.content.Context
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import com.example.pawtrail.location.hasLocationPermission
import com.google.android.gms.location.LocationServices
import androidx.compose.foundation.layout.WindowInsets
import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.example.pawtrail.reminders.hasNotificationPermission
import com.example.pawtrail.tracking.WalkTracker

// Changed in prompt 2: Main HomeScreen updated to observe Room state via HomeViewModel, handle accessibility, strings, snackbars, and top bar removal
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStartWalkClick: () -> Unit = {},
    onDogClick: (Int) -> Unit = {},
    onWalkClick: (Int) -> Unit = {}
) {
    val dogs by viewModel.dogs.collectAsStateWithLifecycle(initialValue = emptyList())
    val walks by viewModel.walks.collectAsStateWithLifecycle(initialValue = emptyList())
    val dogNames = dogs.associate { it.dogId to it.name }
    // Prompt 9: for each walk, the names of the dogs on it, e.g. {5 → ["Rex", "Bella"]}
    val walkDogs by viewModel.walkDogs.collectAsStateWithLifecycle(initialValue = emptyList())
    val dogsPerWalk = walkDogs
        .groupBy { it.walkId }
        .mapValues { (_, links) -> links.mapNotNull { dogNames[it.dogId] } }
    // Prompt 14: weather for the hero card
    val context = LocalContext.current
    val weather by viewModel.weather.collectAsStateWithLifecycle()
    val weatherFailed by viewModel.weatherFailed.collectAsStateWithLifecycle()
    val refreshWeather = {
        findWeatherLocation(context) { lat, lng -> viewModel.loadWeather(lat, lng) }
    }
    // Prompt 16: this week's minutes per dog for the chart
    val weeklyMinutes by viewModel.weeklyMinutes.collectAsStateWithLifecycle(initialValue = emptyMap())

    //is walk being recorded in the background?
    val walkInProgress by WalkTracker.isTracking.collectAsStateWithLifecycle()
    // Load it each time the home screen opens
    LaunchedEffect(Unit) { refreshWeather() }
    // Prompt 20: ask once for permission to show walk reminders (Android 13+)
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* nothing to do: the reminder checks the permission itself when it runs */ }
    LaunchedEffect(Unit) {
        if (!context.hasNotificationPermission()) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    Scaffold(
        // Changed in prompt 2: Removed internal TopAppBar since top bar is provided by app frame (PawTrailApp)
        // Changed in prompt 15: PawTrailApp's Scaffold already leaves room for the status bar,
        // so this inner Scaffold shouldn't add it again (that was the empty strip above the hero card).
        contentWindowInsets = WindowInsets(0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onStartWalkClick ,
                icon = {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = stringResource(id = R.string.cd_start_walk_icon)
                    )
                },
                // "Continue walk" while one is being recorded
                text = { Text(text = stringResource(id = if (walkInProgress) R.string.continue_walk else R.string.start_walk)) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            // Changed in prompt 15: small gap at the top; extra space at the bottom
            // so the Start walk button doesn't cover the last walk in the list
            contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                // Changed in prompt 14: real weather card
                WeatherCard(weather = weather, failed = weatherFailed, onRefresh = refreshWeather)
            }

            item {
                // Changed in prompt 16: real weekly chart
                WeeklyChartCard(dogs = dogs, weeklyMinutes = weeklyMinutes)
            }

            // My Dogs Section
            item {
                SectionHeader(title = stringResource(id = R.string.title_my_dogs))
            }

            item {
                if (dogs.isEmpty()) {
                    Text(
                        text = stringResource(id = R.string.no_dogs_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(dogs, key = { it.dogId }) { dog ->
                            DogCard(
                                dog = dog,
                                onClick = { onDogClick(dog.dogId) }

                            )
                        }
                    }
                }
            }

            // Recent Walks Section
            item {
                SectionHeader(title = stringResource(id = R.string.title_walks))
            }

            if (walks.isEmpty()) {
                item {
                    Text(
                        text = stringResource(id = R.string.no_walks_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(walks, key = { it.walkId }) { walk ->
                    WalkCard(
                        walk = walk,
                        // Changed in prompt 9: all the walk's dogs, e.g. "Rex & Bella"
                        dogName = joinDogNames(dogsPerWalk[walk.walkId].orEmpty())
                            .ifEmpty { stringResource(id = R.string.unknown_dog) },
                        onClick = { onWalkClick(walk.walkId) }
                    )
                }
            }
        }
    }
}


@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground
    )
}

@Composable
fun DogCard(dog: Dog, onClick: () -> Unit) {
    OutlinedCard(
        onClick = onClick,
        modifier = Modifier.width(160.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Text(
                text = stringResource(id = R.string.dog_name_format, dog.name),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = dog.breed,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Schedule,
                    contentDescription = stringResource(id = R.string.cd_duration_icon),
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = stringResource(id = R.string.dog_daily_goal_format, dog.dailyGoalMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

@Composable
fun WalkCard(walk: Walk, dogName: String, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dogName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatWalkDate(walk.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = stringResource(id = R.string.distance_km_format, walk.distanceKm),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = stringResource(id = R.string.cd_duration_icon),
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = stringResource(id = R.string.duration_minutes_format, walk.durationMinutes),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

fun formatWalkDate(millis: Long): String {
    val formatter = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
    return formatter.format(Date(millis))
}

// Prompt 9: "Rex", "Rex & Bella", or "Rex, Bella & Max"
fun joinDogNames(names: List<String>): String =
    if (names.size <= 1) names.joinToString()
    else names.dropLast(1).joinToString(", ") + " & " + names.last()

// Prompt 14: where to get the weather for: the phone's last known location (Location lab),
// or Dublin if location isn't allowed or isn't known yet (e.g. a fresh emulator).
@SuppressLint("MissingPermission") // permission is checked first
private fun findWeatherLocation(context: Context, onFound: (Double, Double) -> Unit) {
    val dublinLat = 53.3498
    val dublinLng = -6.2603
    if (!context.hasLocationPermission()) {
        onFound(dublinLat, dublinLng)
        return
    }
    LocationServices.getFusedLocationProviderClient(context).lastLocation
        .addOnSuccessListener { loc ->
            if (loc != null) onFound(loc.latitude, loc.longitude) else onFound(dublinLat, dublinLng)
        }
        .addOnFailureListener { onFound(dublinLat, dublinLng) }
}
