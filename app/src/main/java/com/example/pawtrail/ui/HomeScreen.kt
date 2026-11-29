// Reference: GenAI see prompts 1 in report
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
import com.example.pawtrail.R
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pawtrail.data.Dog
import com.example.pawtrail.model.HomeViewModel
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import com.example.pawtrail.data.Walk

// Placeholder data models
data class DogPlaceholder(
    val id: Int,
    val name: String,
    val breed: String,
    val dailyGoalMinutes: Int
)

data class WalkPlaceholder(
    val id: Int,
    val dogName: String,
    val date: String,
    val durationMinutes: Int,
    val distanceKm: Double,
    val mood: String
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onStartWalkClick: () -> Unit = {},
    onDogClick: (Int) -> Unit = {},
    onWalkClick: (Int) -> Unit = {}
) {
    // Changed: dogs now come from the database through the ViewModel.
    val dogs by viewModel.dogs.collectAsStateWithLifecycle(initialValue = emptyList())

    // Changed: walks now come from the database through the ViewModel.
    val walks by viewModel.walks.collectAsStateWithLifecycle(initialValue = emptyList())

    // Walks only store the dog's id, so make a lookup from id to name, e.g. {1="Biscuit", 2="Luna"}.
    val dogNames = dogs.associate { it.dogId to it.name }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.app_name),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onStartWalkClick,
                icon = { Icon(Icons.Default.PlayArrow, contentDescription = null) },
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
            // Changed: blank placeholder for the weather card
            item {
                WeatherCardPlaceholder()
            }

            // Changed: blank placeholder for the weekly chart
            item {
                WeeklyChartPlaceholder()
            }

            // My Dogs Section
            item {
                SectionHeader(title = stringResource(id = R.string.title_my_dogs))
            }

            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(dogs, key = { it.dogId }) { dog ->
                        DogCard(dog = dog, onClick = { onDogClick(dog.dogId) })
                    }
                }
            }

            // Recent Walks Section
            item {
                SectionHeader(title = stringResource(id = R.string.title_walks))
            }

            items(walks, key = { it.walkId }) { walk ->
                WalkCard(
                    walk = walk,
                    dogName = dogNames[walk.dogId] ?: "",
                    onClick = { onWalkClick(walk.walkId) }
                )
            }
        }
    }
}

// Changed: hero card emptied and renamed. Kept as a blank space for the weather card,
// which will be filled in when the weather API is added.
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
    ) { }
}

// Changed: stats card emptied and renamed (its numbers were made up).
// Kept as a blank space for the weekly chart from the original design.
@Composable
fun WeeklyChartPlaceholder() {
    ElevatedCard(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp),
        shape = RoundedCornerShape(16.dp)
    ) { }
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
// Changed: uses the real Dog class from the database instead of DogPlaceholder.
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
                text = "🐾 ${dog.name}",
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
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.secondary
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "${dog.dailyGoalMinutes} min/day",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }
}

// Changed: uses the real Walk class; the dog's name is passed in separately.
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
            // Left side: dog name and date
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dogName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    // Changed: mood badge removed (not on the walk card in the design)
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = formatWalkDate(walk.date),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Right side: distance and duration
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${walk.distanceKm} km",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Text(
                        text = "${walk.durationMinutes} min",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

// Turns the stored time (milliseconds) into readable text
fun formatWalkDate(millis: Long): String =
    Instant.ofEpochMilli(millis)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT))