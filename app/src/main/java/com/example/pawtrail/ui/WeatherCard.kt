// Reference: GenAI see prompt 14 in report
package com.example.pawtrail.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Umbrella
import androidx.compose.material.icons.filled.WbCloudy
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.pawtrail.R
import com.example.pawtrail.network.CurrentWeather

// Hero card on the home screen: current weather. Tap it to refresh (or retry if it failed).
// Replaces WeatherCardPlaceholder from prompt 2.
@Composable
fun WeatherCard(weather: CurrentWeather?, failed: Boolean, onRefresh: () -> Unit) {
    Card(
        onClick = onRefresh,
        modifier = Modifier
            .fillMaxWidth()
            .height(96.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when {
                weather != null -> {
                    Icon(
                        imageVector = weatherIcon(weather.weatherCode),
                        contentDescription = null, // the text next to it says the same thing
                        modifier = Modifier.size(40.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.weather_temperature, weather.temperature),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = stringResource(weatherDescription(weather.weatherCode)),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = stringResource(R.string.weather_source),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Bottom).padding(bottom = 8.dp)
                    )
                }
                failed -> Text(
                    text = stringResource(R.string.weather_unavailable),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                else -> {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    Text(stringResource(R.string.weather_loading), style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

// Small "icon 10°C · Overcast" line, used on Save Walk and Walk Details.
@Composable
fun WeatherSummary(weather: CurrentWeather) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            imageVector = weatherIcon(weather.weatherCode),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Text(
            text = stringResource(R.string.weather_temperature, weather.temperature) +
                    " · " + stringResource(weatherDescription(weather.weatherCode)),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

// Open-Meteo's weather codes (WMO codes) grouped into a few descriptions.
fun weatherDescription(code: Int): Int = when (code) {
    0 -> R.string.weather_clear
    1, 2 -> R.string.weather_partly_cloudy
    3 -> R.string.weather_overcast
    45, 48 -> R.string.weather_fog
    in 51..57 -> R.string.weather_drizzle
    in 61..67, in 80..82 -> R.string.weather_rain
    in 71..77, 85, 86 -> R.string.weather_snow
    in 95..99 -> R.string.weather_thunderstorm
    else -> R.string.weather_unknown
}

// A matching icon for each group (from the Material icons library you already have).
fun weatherIcon(code: Int): ImageVector = when (code) {
    0 -> Icons.Filled.WbSunny
    1, 2 -> Icons.Filled.WbCloudy
    in 51..67, in 80..82 -> Icons.Filled.Umbrella
    in 71..77, 85, 86 -> Icons.Filled.AcUnit
    in 95..99 -> Icons.Filled.FlashOn
    else -> Icons.Filled.Cloud // overcast, fog, unknown
}