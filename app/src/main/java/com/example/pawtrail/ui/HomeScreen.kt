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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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

    val totalDistanceKm = walks.sumOf { it.distanceKm }
    val totalWalksCount = walks.size
    val activeDogsCount = dogs.size

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val walkStartedMsg = stringResource(id = R.string.snackbar_walk_started)
    val dogSelectedMsg = stringResource(id = R.string.snackbar_dog_selected, "%s")
    val walkSelectedMsg = stringResource(id = R.string.snackbar_walk_selected)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        // Changed in prompt 2: Removed internal TopAppBar since top bar is provided by app frame (PawTrailApp)
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    scope.launch { snackbarHostState.showSnackbar(walkStartedMsg) }
                    onStartWalkClick()
                },
                icon = {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = stringResource(id = R.string.cd_start_walk_icon)
                    )
                },
                text = { Text(text = stringResource(id = R.string.start_walk)) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                WeatherCardPlaceholder()
            }

            item {
                WeeklyChartPlaceholder(
                    totalDistanceKm = totalDistanceKm,
                    totalWalksCount = totalWalksCount,
                    activeDogsCount = activeDogsCount
                )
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
                                onClick = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar(dogSelectedMsg.format(dog.name))
                                    }
                                    onDogClick(dog.dogId)
                                }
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
                        dogName = dogNames[walk.dogId] ?: stringResource(id = R.string.unknown_dog),
                        onClick = {
                            scope.launch {
                                snackbarHostState.showSnackbar(walkSelectedMsg.format(walk.distanceKm))
                            }
                            onWalkClick(walk.walkId)
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun WeatherCardPlaceholder() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        ),
        shape = RoundedCornerShape(20.dp)
    ) {}
}

@Composable
fun WeeklyChartPlaceholder(
    totalDistanceKm: Double,
    totalWalksCount: Int,
    activeDogsCount: Int
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
        ) {
            StatItem(
                label = stringResource(id = R.string.stat_label_this_week),
                value = stringResource(id = R.string.stat_value_km, totalDistanceKm)
            )
            StatItem(
                label = stringResource(id = R.string.stat_label_total_walks),
                value = totalWalksCount.toString()
            )
            StatItem(
                label = stringResource(id = R.string.stat_label_active_dogs),
                value = activeDogsCount.toString()
            )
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
