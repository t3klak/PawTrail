// Reference: GenAI see prompt 11 in report
package com.example.pawtrail.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pawtrail.R
import com.example.pawtrail.model.WalkViewModel
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import com.example.pawtrail.data.Walk

// Walk Details: shows one saved walk (READ), and lets the user edit (UPDATE) or delete (DELETE) it.
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WalkDetailsScreen(
    walkId: Int,
    viewModel: WalkViewModel,
    isSavedAsTrail: Boolean,                     // Prompt 17
    onSaveAsTrail: (Walk, String) -> Unit,       // Prompt 17
    onDeleted: () -> Unit
) {
    // READ: this walk, its dog links and all dogs (for names). remember(walkId) creates the Flow once.
    val walk by remember(walkId) { viewModel.getWalk(walkId) }.collectAsStateWithLifecycle(initialValue = null)
    val walkDogs by remember(walkId) { viewModel.getWalkDogs(walkId) }.collectAsStateWithLifecycle(initialValue = emptyList())
    val dogs by viewModel.dogs.collectAsStateWithLifecycle()

    var editing by rememberSaveable { mutableStateOf(false) }
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    // Prompt 17: the "Save as trail" name dialog
    var showTrailDialog by rememberSaveable { mutableStateOf(false) }
    var trailName by rememberSaveable { mutableStateOf("") }

    // The edit form's values, filled in from the saved walk when Edit is pressed
    var editMoods by remember { mutableStateOf<Map<Int, Set<String>>>(emptyMap()) }
    var editNotes by rememberSaveable { mutableStateOf("") }

    // Still loading, or just deleted: draw nothing
    val current = walk ?: return

    val dogNames = dogs.associate { it.dogId to it.name }
    // Saved moods per dog: "Happy,Barky" (text in the database) → {"Happy", "Barky"}
    val savedMoods = walkDogs.associate { link ->
        link.dogId to link.mood.split(",").filter { it.isNotBlank() }.toSet()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Heading: the dogs on the walk, and when it was
        Column {
            Text(
                text = joinDogNames(walkDogs.mapNotNull { dogNames[it.dogId] })
                    .ifEmpty { stringResource(R.string.unknown_dog) },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = formatWalkDate(current.date),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Time, steps and distance (as recorded, not editable)
        // Changed in prompt 12: added Steps, using the same LiveStat helper as Live Walk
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
                    label = stringResource(R.string.label_time),
                    value = stringResource(R.string.duration_minutes_format, current.durationMinutes),
                    alignment = Alignment.Start
                )
                LiveStat(
                    label = stringResource(R.string.label_steps),
                    value = stringResource(R.string.steps_count, current.steps),
                    alignment = Alignment.CenterHorizontally
                )
                LiveStat(
                    label = stringResource(R.string.label_distance),
                    value = stringResource(R.string.distance_walked, current.distanceKm),
                    alignment = Alignment.End
                )
            }
        }

        // The route on a map
        WalkRouteMap(route = current.route)

        if (editing) {
            // UPDATE: the same picker as Save Walk, working on the edit copy (editMoods)
            DogMoodPicker(
                dogs = dogs,
                dogMoods = editMoods,
                onToggleDog = { dogId ->
                    editMoods = if (dogId in editMoods) editMoods - dogId else editMoods + (dogId to emptySet())
                },
                onToggleMood = { dogId, mood ->
                    editMoods[dogId]?.let { moods ->
                        editMoods = editMoods + (dogId to if (mood in moods) moods - mood else moods + mood)
                    }
                }
            )
            OutlinedTextField(
                value = editNotes,
                onValueChange = { editNotes = it.take(200) },
                label = { Text(stringResource(R.string.notes_optional)) },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(onClick = { editing = false }, modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.cancel))
                }
                Button(
                    onClick = {
                        viewModel.updateWalk(current, editNotes, editMoods)
                        editing = false
                    },
                    enabled = editMoods.isNotEmpty(), // at least one dog
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.save))
                }
            }
        } else {
            // READ: one card per dog with its mood labels
            Text(stringResource(R.string.label_dogs_moods), style = MaterialTheme.typography.titleMedium)
            walkDogs.forEach { link ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = dogNames[link.dogId] ?: stringResource(R.string.unknown_dog),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        val moods = savedMoods[link.dogId].orEmpty()
                        if (moods.isEmpty()) {
                            Text(
                                stringResource(R.string.no_moods),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                moods.forEach { mood -> MoodLabel(mood) }
                            }
                        }
                    }
                }
            }

            // Notes, only if there are any
            if (current.notes.isNotBlank()) {
                Column {
                    Text(stringResource(R.string.label_notes), style = MaterialTheme.typography.titleMedium)
                    Text(current.notes, style = MaterialTheme.typography.bodyLarge)
                }
            }

            // Prompt 17: save this walk's route as a trail (only if it has a route)
            if (parseRoute(current.route).isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        trailName = ""
                        showTrailDialog = true
                    },
                    enabled = !isSavedAsTrail, // already saved → greyed out
                    modifier = Modifier.fillMaxWidth()
                ) {
                    androidx.compose.material3.Icon(painterResource(R.drawable.ic_trail), contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(if (isSavedAsTrail) R.string.saved_as_trail else R.string.save_as_trail))
                }
            }

            // Delete or Edit
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedButton(
                    onClick = { showDeleteDialog = true },
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.delete))
                }
                Button(
                    onClick = {
                        // Copy the saved values into the edit form, then switch to edit mode
                        editMoods = savedMoods
                        editNotes = current.notes
                        editing = true
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(stringResource(R.string.edit))
                }
            }
        }
    }

    // DELETE: ask first, because it can't be undone
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text(stringResource(R.string.delete_walk_title)) },
            text = { Text(stringResource(R.string.delete_walk_message)) },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    viewModel.deleteWalk(current)
                    onDeleted()
                }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    // Prompt 17: Save as trail dialog
    if (showTrailDialog) {
        AlertDialog(
            onDismissRequest = { showTrailDialog = false },
            title = { Text(stringResource(R.string.save_as_trail)) },
            text = {
                OutlinedTextField(
                    value = trailName,
                    onValueChange = { trailName = it },
                    label = { Text(stringResource(R.string.trail_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showTrailDialog = false
                        onSaveAsTrail(current, trailName.ifBlank { "Trail" })
                    },
                    enabled = trailName.isNotBlank()
                ) {
                    Text(stringResource(R.string.save))
                }
            },
            dismissButton = {
                TextButton(onClick = { showTrailDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

// A small read-only mood label, translated (e.g. "Happy" → "Wesoły" in Polish)
@Composable
fun MoodLabel(mood: String) {
    val labelRes = moodOptions.toMap()[mood]
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Text(
            text = if (labelRes != null) stringResource(labelRes) else mood,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

// The saved route drawn on a Google Map, with Start and End markers.
@Composable
fun WalkRouteMap(route: String) {
    val points = remember(route) { parseRoute(route) }

    // No GPS points saved (e.g. the walk was finished before GPS found a position)
    if (points.isEmpty()) {
        Text(
            stringResource(R.string.no_route),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(points.first(), 16f)
    }
    val mapDescription = stringResource(R.string.cd_route_map)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(260.dp)
            .semantics { contentDescription = mapDescription }, // read out by TalkBack
        shape = RoundedCornerShape(16.dp)
    ) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            uiSettings = MapUiSettings(zoomControlsEnabled = true),
            // Once the map has loaded, zoom so the whole route fits on screen
            onMapLoaded = {
                if (points.size >= 2) {
                    val bounds = LatLngBounds.builder().apply { points.forEach { include(it) } }.build()
                    cameraPositionState.move(CameraUpdateFactory.newLatLngBounds(bounds, 100))
                }
            }
        ) {
            if (points.size >= 2) {
                Polyline(points = points, color = MaterialTheme.colorScheme.primary, width = 14f)
            }
            Marker(
                state = remember { MarkerState(position = points.first()) },
                title = stringResource(R.string.route_start)
            )
            if (points.size >= 2) {
                Marker(
                    state = remember { MarkerState(position = points.last()) },
                    title = stringResource(R.string.route_end)
                )
            }
        }
    }
}

// Turns the saved route text "lat,lng;lat,lng;..." back into map points (reverse of Live Walk's joinToString).
fun parseRoute(route: String): List<LatLng> =
    route.split(";").mapNotNull { point ->
        val parts = point.split(",")
        val lat = parts.getOrNull(0)?.toDoubleOrNull()
        val lng = parts.getOrNull(1)?.toDoubleOrNull()
        if (lat != null && lng != null) LatLng(lat, lng) else null
    }