// Reference: GenAI see prompt 17 in report
package com.example.pawtrail.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.pawtrail.R
import com.example.pawtrail.data.Trail
import com.example.pawtrail.model.TrailsViewModel

// Trails tab: saved trails, favourites at the top. Tap a trail to show its route on the map.
@Composable
fun TrailsScreen(viewModel: TrailsViewModel) {
    val trails by viewModel.trails.collectAsStateWithLifecycle()
    var expandedTrailId by rememberSaveable { mutableStateOf<Int?>(null) } // which trail shows its map
    var trailToDelete by remember { mutableStateOf<Trail?>(null) }

    if (trails.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                stringResource(R.string.no_trails),
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(32.dp)
            )
        }
        return
    }

    // The database already sorts favourites first; splitting lets us give each group a heading
    val favourites = trails.filter { it.isFavourite }
    val others = trails.filterNot { it.isFavourite }

    // One card per trail (used for both groups)
    @Composable
    fun TrailItem(trail: Trail, modifier: Modifier) {
        TrailCard(
            trail = trail,
            expanded = expandedTrailId == trail.trailId,
            onToggleExpanded = {
                expandedTrailId = if (expandedTrailId == trail.trailId) null else trail.trailId
            },
            onToggleFavourite = { viewModel.toggleFavourite(trail) },
            onDelete = { trailToDelete = trail },
            modifier = modifier
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (favourites.isNotEmpty()) {
            item(key = "favourites_header") { SectionHeader(stringResource(R.string.trails_favourites)) }
            // animateItem = cards slide smoothly when one moves between groups
            items(favourites, key = { it.trailId }) { trail -> TrailItem(trail, Modifier.animateItem()) }
            if (others.isNotEmpty()) {
                item(key = "all_header") { SectionHeader(stringResource(R.string.trails_all)) }
            }
        }
        items(others, key = { it.trailId }) { trail -> TrailItem(trail, Modifier.animateItem()) }
    }

    // Ask before deleting
    trailToDelete?.let { trail ->
        AlertDialog(
            onDismissRequest = { trailToDelete = null },
            title = { Text(stringResource(R.string.delete_trail_title)) },
            text = { Text(stringResource(R.string.delete_trail_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteTrail(trail)
                    trailToDelete = null
                }) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { trailToDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
}

// One trail: name, distance/time/date, a star, and (when tapped) its route on the map.
@Composable
fun TrailCard(
    trail: Trail,
    expanded: Boolean,
    onToggleExpanded: () -> Unit,
    onToggleFavourite: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onToggleExpanded,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    painter = painterResource(R.drawable.ic_trail),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(trail.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        stringResource(R.string.trail_summary, trail.distanceKm, trail.durationMinutes, formatWalkDate(trail.createdAt)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // Favourite star: filled when favourite, outline when not
                IconButton(onClick = onToggleFavourite) {
                    Icon(
                        imageVector = if (trail.isFavourite) Icons.Filled.Star else Icons.Filled.StarBorder,
                        contentDescription = stringResource(
                            if (trail.isFavourite) R.string.cd_remove_favourite else R.string.cd_add_favourite
                        ),
                        tint = if (trail.isFavourite) Color(0xFFFFB300) else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                stringResource(if (expanded) R.string.hide_route else R.string.show_route),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )

            // The route map (the same one Walk Details uses) and Delete, only when opened
            if (expanded) {
                WalkRouteMap(route = trail.route)
                TextButton(
                    onClick = onDelete,
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.delete))
                }
            }
        }
    }
}