// Reference: GenAI see prompt 2 in report
package com.example.pawtrail

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.room.Room
import com.example.pawtrail.data.AppDatabase
import com.example.pawtrail.data.MIGRATION_2_3
import com.example.pawtrail.data.MIGRATION_3_4
import com.example.pawtrail.model.DogsViewModel
import com.example.pawtrail.model.HomeViewModel
import com.example.pawtrail.model.TrailsViewModel
import com.example.pawtrail.model.WalkViewModel
import com.example.pawtrail.navigation.PawTrailApp
import com.example.pawtrail.ui.theme.PawTrailTheme

class MainActivity : ComponentActivity() {

    // Changed in prompt 2: Lazy initialization of Room database following Week 8 lab pattern
    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "pawtrail_database"
        )
            // Prompt 16 + 17: upgrade older databases step by step (2 → 3 → 4), keeping existing data
            .addMigrations(MIGRATION_2_3, MIGRATION_3_4)
            // Prompt 9: only used if there's no migration path (e.g. a version 1 database)
            .fallbackToDestructiveMigration(dropAllTables = true)
            .build()
    }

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