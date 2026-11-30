// Reference: GenAI see prompt 16 in report
package com.example.pawtrail.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.pawtrail.R
import com.example.pawtrail.data.Dog
import java.time.DayOfWeek
import java.time.LocalDate
import java.util.Locale
import java.time.format.TextStyle as DayNameStyle

// Prompt 16: the weekly chart card under the hero card (replaces WeeklyChartPlaceholder).
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WeeklyChartCard(dogs: List<Dog>, weeklyMinutes: Map<Int, List<Int>>) {
    ElevatedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                stringResource(R.string.chart_title),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (dogs.isEmpty()) {
                Text(
                    stringResource(R.string.chart_no_dogs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                return@Column
            }

            WeeklyBarChart(
                dogs = dogs,
                weeklyMinutes = weeklyMinutes,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(160.dp)
            )

            // Weekday names under the bars, in the phone's language (Mon / pon.), today in bold.
            // start = 32.dp lines them up with the bars (the chart keeps 32dp on the left for the numbers).
            val today = LocalDate.now().dayOfWeek.value - 1
            Row(modifier = Modifier
                .fillMaxWidth()
                .padding(start = 32.dp)) {
                DayOfWeek.entries.forEachIndexed { index, day ->
                    Text(
                        text = day.getDisplayName(DayNameStyle.SHORT, Locale.getDefault()),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (index == today) FontWeight.Bold else FontWeight.Normal,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Legend: which colour is which dog, and their goal
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                dogs.forEach { dog ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        ColorDot(dogColor(dog.colorIndex))
                        Text(
                            stringResource(R.string.chart_legend, dog.name, dog.dailyGoalMinutes),
                            style = MaterialTheme.typography.labelMedium
                        )
                    }
                }
            }
            Text(
                stringResource(R.string.chart_goal_hint),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// The bars and goal lines, drawn by hand on a Canvas.
@Composable
private fun WeeklyBarChart(dogs: List<Dog>, weeklyMinutes: Map<Int, List<Int>>, modifier: Modifier) {
    val textMeasurer = rememberTextMeasurer() // needed to draw text (the minute numbers) on a Canvas
    val labelStyle = MaterialTheme.typography.labelSmall.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    // Top of the chart: the biggest bar or goal, rounded up to the next 30 minutes (at least 30)
    val highest = (dogs.flatMap { weeklyMinutes[it.dogId].orEmpty() } + dogs.map { it.dailyGoalMinutes }).maxOrNull() ?: 0
    val maxMinutes = ((highest + 29) / 30 * 30).coerceAtLeast(30)

    // What TalkBack reads out, as a Canvas has no text of its own
    val dogDescriptions = dogs.map { dog ->
        val days = weeklyMinutes[dog.dogId] ?: List(7) { 0 }
        stringResource(R.string.chart_cd_dog, dog.name, days.joinToString(", "), dog.dailyGoalMinutes)
    }
    val description = stringResource(R.string.chart_cd_intro) + " " + dogDescriptions.joinToString(" ")

    Canvas(modifier = modifier.semantics { contentDescription = description }) {
        val axisWidth = 32.dp.toPx()           // space on the left for the numbers
        val chartWidth = size.width - axisWidth
        val chartHeight = size.height

        // Turns minutes into a height on screen (0 at the bottom, maxMinutes at the top)
        fun yFor(minutes: Int): Float = chartHeight - minutes / maxMinutes.toFloat() * chartHeight

        // Grid lines and numbers at 0, half and the top
        listOf(0, maxMinutes / 2, maxMinutes).forEach { minutes ->
            val y = yFor(minutes)
            drawLine(gridColor, Offset(axisWidth, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
            val label = textMeasurer.measure(minutes.toString(), labelStyle)
            val labelY = (y - label.size.height / 2f).coerceIn(0f, chartHeight - label.size.height)
            drawText(label, topLeft = Offset(0f, labelY))
        }

        // Bars: 7 days, and within each day one bar per dog side by side
        val dayWidth = chartWidth / 7
        val barWidth = dayWidth * 0.7f / dogs.size
        for (day in 0 until 7) {
            dogs.forEachIndexed { i, dog ->
                val minutes = weeklyMinutes[dog.dogId]?.getOrNull(day) ?: 0
                if (minutes > 0) {
                    val left = axisWidth + day * dayWidth + dayWidth * 0.15f + i * barWidth
                    val top = yFor(minutes)
                    drawRoundRect(
                        color = dogColor(dog.colorIndex),
                        topLeft = Offset(left, top),
                        size = Size(barWidth * 0.9f, chartHeight - top),
                        cornerRadius = CornerRadius(4.dp.toPx())
                    )
                }
            }
        }

        // Each dog's daily goal as a dashed line across the week, in the dog's colour
        dogs.forEach { dog ->
            val y = yFor(dog.dailyGoalMinutes)
            drawLine(
                color = dogColor(dog.colorIndex),
                start = Offset(axisWidth, y),
                end = Offset(size.width, y),
                strokeWidth = 2.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f)) // 12px line, 8px gap
            )
        }
    }
}