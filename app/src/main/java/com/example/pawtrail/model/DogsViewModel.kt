package com.example.pawtrail.model

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.pawtrail.data.Dog
import com.example.pawtrail.data.DogDao
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import com.example.pawtrail.data.WalkDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

// Changed in prompt 2: ViewModel for My Dogs screen to manage dog CRUD operations with Room
// Changed in prompt 19: also gets the WalkDao, for the dog profile
class DogsViewModel(private val dogDao: DogDao, private val walkDao: WalkDao) : ViewModel() {

    val dogs: StateFlow<List<Dog>> = dogDao.getAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Changed in prompt 16: new dogs also get a chart colour
    fun addDog(name: String, breed: String, birthYear: Int, dailyGoalMinutes: Int, colorIndex: Int) {
        viewModelScope.launch {
            dogDao.insert(
                Dog(
                    name = name,
                    breed = breed,
                    birthYear = birthYear,
                    dailyGoalMinutes = dailyGoalMinutes,
                    colorIndex = colorIndex
                )
            )
        }
    }

    fun updateDog(dog: Dog) {
        viewModelScope.launch {
            dogDao.update(dog)
        }
    }

    fun deleteDog(dog: Dog) {
        viewModelScope.launch {
            dogDao.delete(dog)
        }
    }
    // Prompt 19 READ: one dog's profile. combine = rebuild it whenever the dog, its walks
    // or its moods change (e.g. a walk is saved or the goal is edited).
    fun getDogProfile(dogId: Int): Flow<DogProfile?> =
        combine(
            dogDao.getById(dogId),
            walkDao.getForDog(dogId),
            walkDao.getWalkDogsForDog(dogId)
        ) { dog, walks, links ->
            dog?.let { buildDogProfile(it, walks, links) } // null if the dog was deleted
        }

    // Tells Android how to create this ViewModel with the DAO it needs
    companion object {
        fun factory(dogDao: DogDao, walkDao: WalkDao): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(DogsViewModel::class.java))
                    return DogsViewModel(dogDao, walkDao) as T
                }
            }
    }
    }