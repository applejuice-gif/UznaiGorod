package com.example.uznaigorod

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "user_profile")
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val nickname: String = "",
    val phone: String = "",
    val xpCurrent: Int = 0,
    val routesDone: Int = 0,
    val kmTotal: Float = 0f,
    val minutesSpent: Int = 0,
    val selectedAvatarIndex: Int = 0,
    val unlockedAchievements: String = "",
    val completedRouteIds: String = "",
    val lastRouteTimestamp: Long = 0L,
    val streakDays: Int = 0,
    val historicalPlacesVisited: Int = 0
) {
    fun formatTimeSpent(): String {
        val h = minutesSpent / 60
        val m = minutesSpent % 60
        return when {
            h > 0 && m > 0 -> "$h ч $m мин"
            h > 0           -> "$h ч"
            else            -> "$m мин"
        }
    }

    fun formatKm(): String = "%.1f км".format(kmTotal)

    fun getUnlockedSet(): Set<Int> {
        if (unlockedAchievements.isBlank()) return emptySet()
        return unlockedAchievements.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    fun completedRouteSet(): Set<Int> {
        if (completedRouteIds.isBlank()) return emptySet()
        return completedRouteIds.split(",").mapNotNull { it.trim().toIntOrNull() }.toSet()
    }

    fun withUnlocked(index: Int): UserProfileEntity {
        val set = getUnlockedSet().toMutableSet()
        set.add(index)
        return copy(unlockedAchievements = set.joinToString(","))
    }

    fun withCompletedRoute(routeId: Int): UserProfileEntity {
        val set = completedRouteSet().toMutableSet()
        set.add(routeId)
        return copy(completedRouteIds = set.joinToString(","))
    }

    fun getTodayXp(): Int = 0 // заглушка для DailyQuests
    fun getCompletedQuestIds(): Set<String> = emptySet()
    fun getQuestProgress(): Map<String, Int> = emptyMap()
}