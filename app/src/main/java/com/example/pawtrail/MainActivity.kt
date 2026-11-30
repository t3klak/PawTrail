// Reference: GenAI see prompt 2 in report
package com.example.pawtrail

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.pawtrail.data.AppDatabase
import com.example.pawtrail.model.DogsViewModel
import com.example.pawtrail.model.HomeViewModel
import com.example.pawtrail.model.TrailsViewModel
import com.example.pawtrail.model.WalkViewModel
import com.example.pawtrail.navigation.PawTrailApp
import com.example.pawtrail.ui.theme.PawTrailTheme
import com.example.pawtrail.reminders.createReminderChannel
import com.example.pawtrail.reminders.scheduleWalkReminder

class MainActivity : ComponentActivity() {

    // Changed in prompt 2: Lazy initialization of Room database following Week 8 lab pattern
    // Changed in prompt 20: uses the shared database from AppDatabase.getDatabase()
    val database: AppDatabase by lazy { AppDatabase.getDatabase(applicationContext) }

    private val homeViewModel: HomeViewModel by viewModels {
        HomeViewModel.factory(database.dogDao(), database.walkDao())
    }

    private val dogsViewModel: DogsViewModel by viewModels {
        DogsViewModel.factory(database.dogDao(), database.walkDao()) // Changed in prompt 19
    }

    // Changed in prompt 8: ViewModel for finishing and saving walks
    private val walkViewModel: WalkViewModel by viewModels {
        WalkViewModel.factory(database.walkDao(), database.dogDao())
    }

    // Prompt 17: ViewModel for the Trails tab
    private val trailsViewModel: TrailsViewModel by viewModels {
        TrailsViewModel.factory(database.trailDao())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Prompt 20: set up the "Walk reminders" notification channel and the daily check
        createReminderChannel(this)
        scheduleWalkReminder(this)


        // TEMPORARY TEST: run the reminder straight away. Delete after testing!
        androidx.work.WorkManager.getInstance(this).enqueue(
            androidx.work.OneTimeWorkRequestBuilder<com.example.pawtrail.reminders.WalkReminderWorker>().build()
        )


        setContent {
            PawTrailTheme {
                // Changed in prompt 2: Launch PawTrailApp entry point with bottom bar navigation
                PawTrailApp(
                    homeViewModel = homeViewModel,
                    dogsViewModel = dogsViewModel,
                    walkViewModel = walkViewModel,    // Prompt 8
                    trailsViewModel = trailsViewModel // Prompt 17
                )
            }
        }
    }
}