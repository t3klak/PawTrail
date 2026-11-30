// Reference: GenAI see prompt 10 and prompt 11 in report
package com.example.pawtrail.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.pawtrail.R
import com.example.pawtrail.data.Dog

// The mood labels. The stored value stays in English; only the label shown is translated.
// Moved here in prompt 11 so Save Walk and Walk Details share it.
val moodOptions = listOf(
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

// Prompt 11: dog chips + one mood card per chosen dog, used by Save Walk and by Edit on Walk Details.
// It only draws the choices; the screen that uses it decides what tapping does (onToggleDog / onToggleMood).
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DogMoodPicker(
    dogs: List<Dog>,
    dogMoods: Map<Int, Set<String>>,
    onToggleDog: (Int) -> Unit,
    onToggleMood: (Int, String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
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
                        onClick = { onToggleDog(dog.dogId) },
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
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        moodOptions.forEach { (value, label) ->
                            val selected = value in dogMoods[dog.dogId].orEmpty()
                            FilterChip(
                                selected = selected,
                                onClick = { onToggleMood(dog.dogId, value) },
                                label = { Text(stringResource(label)) },
                                leadingIcon = if (selected) {
                                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                                } else null
                            )
                        }
                    }
                }
            }
        }
    }
}