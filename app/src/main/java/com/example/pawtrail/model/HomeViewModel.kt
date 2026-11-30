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

// Based on NoteViewModel from the Week 8 lab.
// Gives the home screen the dogs and walks from the database.
class HomeViewModel(dogDao: DogDao, walkDao: WalkDao) : ViewModel() {

    // Live lists from Room: they update automatically when data changes.
    val dogs: Flow<List<Dog>> = dogDao.getAll()
    val walks: Flow<List<Walk>> = walkDao.getAll()
    // Prompt 9: which dogs were on which walk
    val walkDogs: Flow<List<WalkDog>> = walkDao.getAllWalkDogs()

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