package com.wusool.alhay

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONObject

@Entity(tableName = "households")
data class Household(
    @PrimaryKey val id: String,
    val houseNo: String,
    val headName: String,
    val status: String,        // displaced | resident
    val familySize: Int,
    val poverty: Int,          // 0..100
    val needsAid: Boolean,
    val counts: String         // JSON مثل {"wid":1,"orph":3}
) {
    fun count(key: String): Int = try {
        JSONObject(counts).optInt(key, 0)
    } catch (e: Exception) {
        0
    }
}

@Entity(tableName = "persons")
data class Person(
    @PrimaryKey val id: String,
    val householdId: String,
    val cat: String,
    val name: String,
    val age: Int?,
    val note: String,
    val extra1: String,
    val extra2: String
)

@Entity(tableName = "aids")
data class Aid(
    @PrimaryKey val id: String,
    val householdId: String,
    val type: String,
    val description: String,
    val date: String,          // yyyy-MM-dd
    val entity: String,
    val entityType: String
)

/** مسودات النماذج (لا تُخزَّن مباشرة). */
data class PersonDraft(
    val name: String = "",
    val age: String = "",
    val note: String = "",
    val extra1: String = "",
    val extra2: String = ""
)

data class HouseholdDraft(
    val houseNo: String,
    val headName: String,
    val status: String,
    val familySize: Int,
    val poverty: Int?,
    val counts: Map<String, Int>,
    val persons: Map<String, List<PersonDraft>>
)

data class AidDraft(
    val type: String,
    val description: String,
    val date: String,
    val entity: String,
    val entityType: String
)

data class Filter(
    val status: String = "all",
    val cat: String = "all",
    val minPoverty: Int = 0,
    val query: String = ""
)
