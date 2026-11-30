// Reference: GenAI see prompt 8 and prompt 9 in report
package com.example.pawtrail.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pawtrail.R
import com.example.pawtrail.model.WalkViewModel
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon

// Changed in prompt 10: more mood labels. The stored value stays in English;
// only the label shown on the chip is translated.
private val moodOptions = listOf(
    "Happy" to R.string.mood_happy,
    "Calm" to R.string.mood_calm,
    "Energetic" to R.string.mood_energetic,
    "Playful" to R.string.mood_playful,
    "Social" to R.string.mood_social,
    "Jumpy" to R.string.mood_jumpy,
    "Barky" to R.string.mood_barky,
    "Anxious" to R.string.mood_anxious,
    "Scared" to R.string.mood_scared,
    "Aggressive" to R.string.mood_aggressive,
    "Tired" to R.string.mood_tired
)

// Save Walk: the input screen shown after Finish on Live Walk.
// Changed in prompt 9: several dogs can be chosen, and each chosen dog gets its own mood question.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SaveWalkScreen(
    viewModel: WalkViewModel,
    onSaved: () -> Unit,
    onDiscard: () -> Unit
) {
    val finishedWalk by viewModel.finishedWalk.collectAsStateWithLifecycle()
    val dogs by viewModel.dogs.collectAsStateWithLifecycle()
    val dogMoods by viewModel.dogMoods.collectAsStateWithLifecycle()

    var notes by rememberSaveable { mutableStateOf("") }

    // If there is only one dog, choose it automatically (less tapping).
    LaunchedEffect(dogs) {
        if (dogMoods.isEmpty() && dogs.size == 1) viewModel.toggleDog(dogs.first().dogId)
    }

    // Nothing to save (e.g. the screen was opened without finishing a walk).
    val walk = finishedWalk
    if (walk == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = stringResource(R.string.no_walk_to_save),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(32.dp)
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()) // so the form still fits on small screens
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Summary of the walk: filled in automatically from Live Walk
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
                Column {
                    Text(stringResource(R.string.label_time), style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = "%02d:%02d".format(walk.durationSeconds / 60, walk.durationSeconds % 60),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(stringResource(R.string.label_distance), style = MaterialTheme.typography.labelMedium)
                    Text(
                        text = stringResource(R.string.distance_walked, walk.distanceMeters / 1000),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Which dogs: one chip per dog, tap to select or unselect (several allowed)
        Text(stringResource(R.string.choose_dog), style = MaterialTheme.typography.titleMedium)
        if (dogs.isEmpty()) {
            Text(stringResource(R.string.no_dogs_for_walk), color = MaterialTheme.colorScheme.error)
        } else {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                dogs.forEach { dog ->
                    FilterChip(
                        selected = dog.dogId in dogMoods,
                        onClick = { viewModel.toggleDog(dog.dogId) },
                        label = { Text(dog.name) }
                    )
                }
            }
        }

        // One mood card per chosen dog: "How was Rex's walk?"
        dogs.filter { it.dogId in dogMoods }.forEach { dog ->
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = stringResource(R.string.mood_question_for_dog, dog.name),
                        style = MaterialTheme.typography.titleMedium
                    )
                    // Changed in prompt 10: labels wrap onto several lines; tap any that fit
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        moodOptions.forEach { (value, label) ->
                            val selected = value in dogMoods[dog.dogId].orEmpty()
                            FilterChip(
                                selected = selected,
                                onClick = { viewModel.toggleMood(dog.dogId, value) },
                                label = { Text(stringResource(label)) },
                                // A tick on chosen labels, so it's clear more than one can be picked
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                } else null
                            )
                        }
                    }
                }
            }
        }

        // Optional notes, max 200 characters
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it.take(200) },
            label = { Text(stringResource(R.string.notes_optional)) },
            minLines = 3,
            modifier = Modifier.fillMaxWidth()
        )

        // Discard or Save. Save only works once at least one dog is chosen.
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = {
                    viewModel.discardWalk()
                    onDiscard()
                },
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.discard))
            }
            Button(
                onClick = {
                    viewModel.saveWalk(notes)
                    onSaved()
                },
                enabled = dogMoods.isNotEmpty(),
                modifier = Modifier.weight(1f)
            ) {
                Text(stringResource(R.string.save))
            }
        }
    }
}