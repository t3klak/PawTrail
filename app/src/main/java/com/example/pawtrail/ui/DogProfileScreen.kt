// Reference: GenAI see prompt 19 in report
package com.example.pawtrail.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pawtrail.R
import com.example.pawtrail.model.DogWalk
import com.example.pawtrail.model.DogsViewModel

// Dog Profile: one dog's details, totals, how often it meets its daily goal, and its walk history.
@Composable
fun DogProfileScreen(
    dogId: Int,
    viewModel: DogsViewModel,
    onWalkClick: (Int) -> Unit
) {
    // READ: the profile, rebuilt live from Room (remember(dogId) creates the Flow once)
    val profile by remember(dogId) { viewModel.getDogProfile(dogId) }
        .collectAsStateWithLifecycle(initialValue = null)
    val p = profile ?: return // still loading, or the dog was deleted

    val dog = p.dog
    val color = dogColor(dog.colorIndex)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Header: paw in the dog's chart colour, name, breed and birth year
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_pets),
                    contentDescription = null,
                    tint = color,
                    modifier = Modifier.size(48.dp)
                )
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(dog.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.dog_born, dog.breed, dog.birthYear),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Totals: walks, distance, time (same LiveStat helper as Live Walk and Walk Details)
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LiveStat(
                        label = stringResource(R.string.title_walks),
                        value = p.walks.size.toString(),
                        alignment = Alignment.Start
                    )
                    LiveStat(
                        label = stringResource(R.string.label_distance),
                        value = stringResource(R.string.distance_walked, p.totalDistanceKm),
                        alignment = Alignment.CenterHorizontally
                    )
                    LiveStat(
                        label = stringResource(R.string.label_time),
                        value = stringResource(R.string.hours_minutes, p.totalMinutes / 60, p.totalMinutes % 60),
                        alignment = Alignment.End
                    )
                }
            }
        }

        // How often the daily goal is met
        item {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        stringResource(R.string.goal_heading, dog.dailyGoalMinutes),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    GoalProgress(stringResource(R.string.goal_last_7, p.goalDaysLast7), p.goalDaysLast7, 7, color)
                    GoalProgress(stringResource(R.string.goal_last_30, p.goalDaysLast30), p.goalDaysLast30, 30, color)
                }
            }
        }

        // Walk history, newest first
        item { SectionHeader(stringResource(R.string.walk_history)) }
        if (p.walks.isEmpty()) {
            item {
                Text(
                    stringResource(R.string.no_walks_for_dog, dog.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(p.walks, key = { it.walk.walkId }) { dogWalk ->
                DogWalkItem(dogWalk = dogWalk, onClick = { onWalkClick(dogWalk.walk.walkId) })
            }
        }
    }
}

// "Last 7 days: goal met on 4 of 7 days" with a bar filled 4/7 of the way, in the dog's colour.
// The text says the number, so the bar isn't the only way to read it.
@Composable
private fun GoalProgress(label: String, daysMet: Int, totalDays: Int, color: Color) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        LinearProgressIndicator(
            progress = { daysMet / totalDays.toFloat() },
            color = color,
            // Fix: a faint version of the dog's colour for the empty part, so 0 days looks empty
            trackColor = color.copy(alpha = 0.2f),
            drawStopIndicator = {}, // no dot at the end of the bar
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
        )
    }
}

// One walk in the history: date, distance and minutes, and this dog's moods. Tap → Walk Details.
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DogWalkItem(dogWalk: DogWalk, onClick: () -> Unit) {
    ElevatedCard(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    formatWalkDate(dogWalk.walk.date),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    stringResource(R.string.distance_km_format, dogWalk.walk.distanceKm) + " · " +
                            stringResource(R.string.duration_minutes_format, dogWalk.walk.durationMinutes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (dogWalk.moods.isNotEmpty()) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    dogWalk.moods.forEach { mood -> MoodLabel(mood) }
                }
            }
        }
    }
}