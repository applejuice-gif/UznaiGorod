package com.example.uznaigorod

data class RouteData(
    val id: Int,
    val title: String,
    val description: String,
    val category: String,
    val distanceKm: Float,
    val durationHours: Int,
    val xpReward: Int,
    val points: List<RoutePoint>
)

data class RoutePoint(
    val name: String,
    val description: String,
    val latitude: Double,
    val longitude: Double,
    val question: RouteQuestion? = null
)

data class RouteQuestion(
    val question: String,
    val type: QuestionType,
    val options: List<String> = emptyList(),
    val correctOptionIndex: Int = 0,
    val correctNumber: Int = 0,
    val numberTolerance: Int = 0,
    val fact: String = ""
)

enum class QuestionType {
    CHOICE,
    NUMBER
}