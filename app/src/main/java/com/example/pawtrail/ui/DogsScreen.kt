// Reference: GenAI see prompt 2 in report
package com.example.pawtrail.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pawtrail.R
import com.example.pawtrail.data.Dog
import com.example.pawtrail.model.DogsViewModel
import kotlinx.coroutines.launch
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.foundation.layout.WindowInsets

// Changed in prompt 2: My Dogs screen with list, add/edit form dialog, and delete confirmation dialog
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DogsScreen(
    viewModel: DogsViewModel
) {
    val dogs by viewModel.dogs.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showDogDialog by remember { mutableStateOf(false) }
    var selectedDogForEdit by remember { mutableStateOf<Dog?>(null) }
    var dogToDelete by remember { mutableStateOf<Dog?>(null) }

    val addedMessage = stringResource(id = R.string.snackbar_dog_added, "%s")
    val updatedMessage = stringResource(id = R.string.snackbar_dog_updated, "%s")
    val deletedMessage = stringResource(id = R.string.snackbar_dog_deleted, "%s")

    Scaffold(
        // Changed in prompt 18: PawTrailApp's Scaffold already leaves room for the status bar,
        // so this inner Scaffold shouldn't add it again (same fix as the home screen in prompt 15).
        contentWindowInsets = WindowInsets(0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    selectedDogForEdit = null
                    showDogDialog = true
                },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_pets),
                    contentDescription = stringResource(id = R.string.cd_add_dog)
                )
            }
        }
    ) { innerPadding ->
        if (dogs.isEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Text(
                    text = stringResource(id = R.string.no_dogs_found),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                // Changed in prompt 18: extra space at the bottom so the add button doesn't cover the last dog
                contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(dogs) { dog ->
                    DogListItem(
                        dog = dog,
                        onClick = {
                            selectedDogForEdit = dog
                            showDogDialog = true
                        }
                    )
                }
            }
        }

        // Add/Edit Dog Form Dialog
        if (showDogDialog) {
            DogFormDialog(
                dog = selectedDogForEdit,
                newDogColorIndex = dogs.size, // Prompt 16: new dogs get the next colour
                onDismiss = { showDogDialog = false },
                onSave = { name, breed, birthYear, goal, colorIndex ->
                    if (selectedDogForEdit == null) {
                        viewModel.addDog(name, breed, birthYear, goal, colorIndex)
                        scope.launch {
                            snackbarHostState.showSnackbar(addedMessage.format(name))
                        }
                    } else {
                        val updated = selectedDogForEdit!!.copy(
                            name = name,
                            breed = breed,
                            birthYear = birthYear,
                            dailyGoalMinutes = goal,
                            colorIndex = colorIndex // Prompt 16
                        )
                        viewModel.updateDog(updated)
                        scope.launch {
                            snackbarHostState.showSnackbar(updatedMessage.format(name))
                        }
                    }
                    showDogDialog = false
                },
                onDelete = { dog ->
                    showDogDialog = false
                    dogToDelete = dog
                }
            )
        }

        // Delete Confirmation Dialog
        dogToDelete?.let { dog ->
            AlertDialog(
                onDismissRequest = { dogToDelete = null },
                title = { Text(text = stringResource(id = R.string.delete_dog_title)) },
                text = {
                    Text(
                        text = stringResource(id = R.string.delete_dog_confirm_message, dog.name)
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteDog(dog)
                            scope.launch {
                                snackbarHostState.showSnackbar(deletedMessage.format(dog.name))
                            }
                            dogToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(text = stringResource(id = R.string.delete))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { dogToDelete = null }) {
                        Text(text = stringResource(id = R.string.cancel))
                    }
                }
            )
        }
    }
}

@Composable
fun DogListItem(dog: Dog, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_pets),
                contentDescription = stringResource(id = R.string.cd_dog_icon),
                modifier = Modifier.size(32.dp),
                tint = dogColor(dog.colorIndex) // Changed in prompt 16: the dog's chart colour
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = dog.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = dog.breed,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = stringResource(id = R.string.dog_daily_goal_format, dog.dailyGoalMinutes),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
        }
    }
}

@Composable
fun DogFormDialog(
    dog: Dog?,
    newDogColorIndex: Int, // Prompt 16
    onDismiss: () -> Unit,
    onSave: (name: String, breed: String, birthYear: Int, goal: Int, colorIndex: Int) -> Unit,
    onDelete: (Dog) -> Unit
) {
    var name by remember { mutableStateOf(dog?.name ?: "") }
    var breed by remember { mutableStateOf(dog?.breed ?: "") }
    var birthYear by remember { mutableStateOf(dog?.birthYear?.toString() ?: "2021") }
    var dailyGoal by remember { mutableStateOf(dog?.dailyGoalMinutes?.toString() ?: "45") }
    // Prompt 16: editing keeps the dog's colour; a new dog starts on the next colour in the list
    var colorIndex by remember { mutableIntStateOf(dog?.colorIndex ?: (newDogColorIndex % dogColorOptions.size)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = stringResource(
                    id = if (dog == null) R.string.title_add_dog else R.string.title_edit_dog
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(text = stringResource(id = R.string.dog_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = breed,
                    onValueChange = { breed = it },
                    label = { Text(text = stringResource(id = R.string.dog_breed)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = birthYear,
                    onValueChange = { birthYear = it },
                    label = { Text(text = stringResource(id = R.string.dog_birth_year)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dailyGoal,
                    onValueChange = { dailyGoal = it },
                    label = { Text(text = stringResource(id = R.string.dog_daily_goal)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()

                )
                // Prompt 16: chart colour
                DogColorPicker(selected = colorIndex, onSelect = { colorIndex = it })
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    // Changed in prompt 21: keep the numbers sensible (goal 1–600 min, born 1990 – this year)
                    val thisYear = java.time.Year.now().value
                    val year = (birthYear.toIntOrNull() ?: thisYear).coerceIn(1990, thisYear)
                    val goal = (dailyGoal.toIntOrNull() ?: 45).coerceIn(1, 600)
                    onSave(name.trim(), breed.trim(), year, goal, colorIndex)
                },
                enabled = name.isNotBlank() // Changed in prompt 21: greyed out until the dog has a name
            ) {
                Text(text = stringResource(id = R.string.save))
            }
        },
        dismissButton = {
            Row {
                if (dog != null) {
                    TextButton(
                        onClick = { onDelete(dog) },
                        colors = ButtonDefaults.textButtonColors(
                            contentColor = MaterialTheme.colorScheme.error
                        )
                    ) {
                        Text(text = stringResource(id = R.string.delete))
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(id = R.string.cancel))
                }
            }
        }
    )
}
