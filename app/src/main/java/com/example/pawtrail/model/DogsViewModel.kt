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

// Changed in prompt 2: ViewModel for My Dogs screen to manage dog CRUD operations with Room
class DogsViewModel(private val dogDao: DogDao) : ViewModel() {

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

    // Tells Android how to create this ViewModel with the DAO it needs
    companion object {
        fun factory(dogDao: DogDao): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    require(modelClass.isAssignableFrom(DogsViewModel::class.java))
                    return DogsViewModel(dogDao) as T
                }
            }
        }
    }