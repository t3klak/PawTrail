// Reference: GenAI see prompt 2 in report
package com.example.pawtrail.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.pawtrail.data.Dog
import com.example.pawtrail.data.DogDao
import com.example.pawtrail.data.Walk
import com.example.pawtrail.data.WalkDao
import kotlinx.coroutines.flow.Flow
import com.example.pawtrail.data.WalkDog
import androidx.lifecycle.viewModelScope
import com.example.pawtrail.network.CurrentWeather
import com.example.pawtrail.network.WeatherApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.combine
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

// Based on NoteViewModel from the Week 8 lab.
// Gives the home screen the dogs and walks from the database.
class HomeViewModel(dogDao: DogDao, walkDao: WalkDao) : ViewModel() {

    // Live lists from Room: they update automatically when data changes.
    val dogs: Flow<List<Dog>> = dogDao.getAll()
    val walks: Flow<List<Walk>> = walkDao.getAll()
    // Prompt 9: which dogs were on which walk
    val walkDogs: Flow<List<WalkDog>> = walkDao.getAllWalkDogs()
    // Prompt 16: minutes walked per dog on each day of this week, e.g. {1 → [20, 0, 35, 0, 0, 60, 0]}
    // combine = recalculate whenever the walks or the walk-dog links change
    val weeklyMinutes: Flow<Map<Int, List<Int>>> =
        combine(walks, walkDogs) { walks, links -> minutesPerDogThisWeek(walks, links) }
    // Prompt 14: current weather for the home card (null until it has loaded)
    private val _weather = MutableStateFlow<CurrentWeather?>(null)
    val weather: StateFlow<CurrentWeather?> = _weather.asStateFlow()

    // Prompt 14: true if the last attempt failed (e.g. no internet)
    private val _weatherFailed = MutableStateFlow(false)
    val weatherFailed: StateFlow<Boolean> = _weatherFailed.asStateFlow()

    // Prompt 14: ask Open-Meteo for the weather at this location (try/catch as in the Networking lab)
    fun loadWeather(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            try {
                _weatherFailed.value = false
                _weather.value = WeatherApi.service.getCurrentWeather(latitude, longitude).current
            } catch (e: Exception) {
                e.printStackTrace()
                _weatherFailed.value = true
            }
        }
    }

    // Tells Android how to create this ViewModel with the DAOs it needs
    companion object {
        fun factory(dogDao: DogDao, walkDao: WalkDao): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(HomeViewModel::class.java))
                    return HomeViewModel(dogDao, walkDao) as T
                }
            }
        }
    }

// Prompt 16: for each dog, the minutes walked on Monday..Sunday of the current week.
// Only walks from this Monday 00:00 to next Monday 00:00 count, so the chart starts fresh every week.
fun minutesPerDogThisWeek(walks: List<Walk>, links: List<WalkDog>): Map<Int, List<Int>> {
    val zone = ZoneId.systemDefault()
    val monday = LocalDate.now(zone).with(DayOfWeek.MONDAY)
    val weekStart = monday.atStartOfDay(zone).toInstant().toEpochMilli()
    val weekEnd = monday.plusWeeks(1).atStartOfDay(zone).toInstant().toEpochMilli()

    // This week's walks, with which day each was on (0 = Monday … 6 = Sunday)
    val walksThisWeek = walks
        .filter { it.date >= weekStart && it.date < weekEnd }
        .associate { walk ->
            val day = Instant.ofEpochMilli(walk.date).atZone(zone).dayOfWeek.value - 1
            walk.walkId to (walk to day)
        }

    // Add each walk's minutes to every dog that was on it
    val result = mutableMapOf<Int, MutableList<Int>>()
    links.forEach { link ->
        val (walk, day) = walksThisWeek[link.walkId] ?: return@forEach // not this week
        val days = result.getOrPut(link.dogId) { MutableList(7) { 0 } }
        days[day] += walk.durationMinutes
    }
    return result
}