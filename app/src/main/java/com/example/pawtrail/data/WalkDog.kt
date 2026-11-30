// Reference: GenAI see prompt 9 in report
package com.example.pawtrail.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

// Junction table: links walks and dogs, so one walk can have several dogs.
// One row per dog on a walk, holding that dog's mood on the walk.
@Entity(
    tableName = "walk_dogs",
    primaryKeys = ["walkId", "dogId"], // the same dog can't be on the same walk twice
    foreignKeys = [
        ForeignKey(
            entity = Walk::class,
            parentColumns = ["walkId"],
            childColumns = ["walkId"],
            onDelete = ForeignKey.CASCADE // walk deleted → its links go too
        ),
        ForeignKey(
            entity = Dog::class,
            parentColumns = ["dogId"],
            childColumns = ["dogId"],
            onDelete = ForeignKey.CASCADE // dog deleted → its links go too
        )
    ],
    indices = [Index("dogId")]
)
data class WalkDog(
    val walkId: Int,
    val dogId: Int,
    val mood: String
)