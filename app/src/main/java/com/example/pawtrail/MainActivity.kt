package com.example.pawtrail

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.example.pawtrail.ui.HomeScreen
import com.example.pawtrail.ui.theme.PawTrailTheme
import androidx.room.Room
import com.example.pawtrail.data.AppDatabase
import androidx.activity.viewModels
import com.example.pawtrail.model.HomeViewModel

class MainActivity : ComponentActivity() {

    // Creates the Room database the first time it's needed
    private val database: AppDatabase by lazy {
        Room.databaseBuilder(
            applicationContext,
            AppDatabase::class.java,
            "pawtrail_database"
        ).build()
    }

    // Creates the HomeViewModel using its factory, giving it the two DAOs (Week 8 lab pattern).
    private val homeViewModel: HomeViewModel by viewModels {
        HomeViewModel.factory(database.dogDao(), database.walkDao())
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PawTrailTheme {
                HomeScreen(viewModel = homeViewModel)
            }
        }
    }
}