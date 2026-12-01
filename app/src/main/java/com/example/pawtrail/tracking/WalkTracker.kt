package com.example.pawtrail.tracking

import android.location.Location
import com.google.android.gms.maps.model.LatLng
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

// The walk being recorded right now, shared between the service (which writes it)
// and the Live Walk screen (which shows it). An object = one copy for the whole app.
object WalkTracker {
    private val _isTracking = MutableStateFlow(false)
    val isTracking: StateFlow<Boolean> = _isTracking.asStateFlow()

    private val _routePoints = MutableStateFlow<List<LatLng>>(emptyList())
    val routePoints: StateFlow<List<LatLng>> = _routePoints.asStateFlow()

    private val _distanceMeters = MutableStateFlow(0.0)
    val distanceMeters: StateFlow<Double> = _distanceMeters.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0L)
    val elapsedSeconds: StateFlow<Long> = _elapsedSeconds.asStateFlow()

    private val _steps = MutableStateFlow(0)
    val steps: StateFlow<Int> = _steps.asStateFlow()

    // A new walk starts: clear the old values.
    fun start() {
        reset()
        _isTracking.value = true
    }

    // The walk ended (Finish): clear everything, ready for the next walk.
    fun stop() {
        _isTracking.value = false
        reset()
    }

    // A new GPS point: add it to the route, and add the gap to the distance
    // (gaps under 3 m are GPS "wobble" and ignored, as before).
    fun addPoint(point: LatLng) {
        _routePoints.value.lastOrNull()?.let { previous ->
            val gap = FloatArray(1)
            Location.distanceBetween(previous.latitude, previous.longitude, point.latitude, point.longitude, gap)
            if (gap[0] >= 3f) _distanceMeters.value += gap[0]
        }
        _routePoints.value = _routePoints.value + point
    }

    fun setElapsed(seconds: Long) { _elapsedSeconds.value = seconds }
    fun setSteps(count: Int) { _steps.value = count }

    private fun reset() {
        _routePoints.value = emptyList()
        _distanceMeters.value = 0.0
        _elapsedSeconds.value = 0L
        _steps.value = 0
    }
}