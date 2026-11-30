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
import com.example.pawtrail.model.HomeViewModel
import com.example.pawtrail.navigation.PawTrailApp
import com.example.pawtrail.model.DogsViewModel
import com.example.pawtrail.ui.theme.PawTrailTheme
import com.example.pawtrail.model.WalkViewModel

class MainActivity : ComponentActivity() {

    // Changed in prompt 2: Lazy initialization of Room database following Week 8 lab pattern
    val database: AppDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "pawtrail_database"
        )
            .addMigrations(MIGRATION_2_3) // Prompt 16: keep existing data when going to version 3
            .fallbackToDestructiveMigration(dropAllTables = true) // Prompt 9: rebuild the database when the version changes
            .build()
    }

    private val homeViewModel: HomeViewModel by viewModels {
        HomeViewModel.factory(database.dogDao(), database.walkDao())
    }

    private val dogsViewModel: DogsViewModel by viewModels {
        DogsViewModel.factory(database.dogDao())
    }

    // Changed in prompt 8: ViewModel for finishing and saving walks
    private val walkViewModel: WalkViewModel by viewModels {
        WalkViewModel.factory(database.walkDao(), database.dogDao())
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
                    walkViewModel = walkViewModel // Prompt 8
                )
            }
        }
    }
}
