// Reference: GenAI see prompt 19 in report
package com.example.pawtrail.model

import com.example.pawtrail.data.Dog
import com.example.pawtrail.data.Walk
import com.example.pawtrail.data.WalkDog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// One walk in a dog's history, with that dog's moods on it.
data class DogWalk(val walk: Walk, val moods: List<String>)

// Everything the Dog Profile screen shows, worked out from the database.
data class DogProfile(
    val dog: Dog,
    val walks: List<DogWalk>,     // newest first
    val totalDistanceKm: Double,
    val totalMinutes: Int,
    val goalDaysLast7: Int,       // days (out of the last 7) the daily goal was reached
    val goalDaysLast30: Int       // days (out of the last 30) the daily goal was reached
)

// Builds the profile: totals, and how often the daily goal was met.
fun buildDogProfile(dog: Dog, walks: List<Walk>, links: List<WalkDog>): DogProfile {
    val zone = ZoneId.systemDefault()

    // Minutes walked on each calendar day, e.g. {2026-11-30 → 50, 2026-11-28 → 20}
    // (two walks on the same day are added together)
    val minutesPerDay: Map<LocalDate, Int> = walks
        .groupBy { Instant.ofEpochMilli(it.date).atZone(zone).toLocalDate() }
        .mapValues { (_, walksThatDay) -> walksThatDay.sumOf { it.durationMinutes } }

    // Count the days in the last N days (today included) where the minutes reached the goal.
    // Days with no walk count as 0 minutes, so they're "not met".
    val today = LocalDate.now(zone)
    fun goalDays(days: Int): Int = (0 until days).count { daysAgo ->
        (minutesPerDay[today.minusDays(daysAgo.toLong())] ?: 0) >= dog.dailyGoalMinutes
    }

    // This dog's moods per walk: "Happy,Barky" → ["Happy", "Barky"]
    val moodsByWalk = links.associate { link ->
        link.walkId to link.mood.split(",").filter { it.isNotBlank() }
    }

    return DogProfile(
        dog = dog,
        walks = walks.map { DogWalk(it, moodsByWalk[it.walkId].orEmpty()) },
        totalDistanceKm = walks.sumOf { it.distanceKm },
        totalMinutes = walks.sumOf { it.durationMinutes },
        goalDaysLast7 = goalDays(7),
        goalDaysLast30 = goalDays(30)
    )
}