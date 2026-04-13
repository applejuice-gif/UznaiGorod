package com.example.uznaigorod

object AchievementConfig {

    data class AchievementDef(
        val index: Int,
        val emoji: String,
        val title: String,
        val description: String
    )

    val all = listOf(
        AchievementDef(0,  "🏆", "Первые шаги",       "Пройти первый маршрут"),
        AchievementDef(1,  "📖", "Краевед",            "Пройти исторический маршрут"),
        AchievementDef(2,  "🌲", "Хозяин тайги",       "Пройти маршрут в нацпарке \"Столбы\""),
        AchievementDef(3,  "🚶", "10 000 шагов",       "Пройти 10 км за один день"),
        AchievementDef(4,  "🗺️", "Исследователь",      "Пройти 5 разных маршрутов"),
        AchievementDef(5,  "⭐", "Коллекционер",       "Разблокировать 5 достижений"),
        AchievementDef(6,  "🎯", "Марафонец",          "Пройти суммарно 50 км"),
        AchievementDef(7,  "👑", "Легенда города",     "Набрать 2000 XP"),
        AchievementDef(8,  "🏔️", "Покоритель Столбов", "Пройти маршрут \"Заповедник Столбы\""),
        AchievementDef(9,  "🌊", "Сын Енисея",         "Пройти маршрут \"Набережная Енисея\"")
    )

    fun checkAfterRoute(
        profile: UserProfileEntity,
        completedRoute: RouteData,
        startHour: Int,
        isWinter: Boolean
    ): List<Int> {
        val newUnlocks = mutableListOf<Int>()
        val unlocked = profile.getUnlockedSet().toMutableSet()

        fun tryUnlock(index: Int) {
            if (index !in unlocked) {
                newUnlocks.add(index)
                unlocked.add(index)
            }
        }

        // 0 — Первые шаги: первый маршрут
        if (profile.routesDone == 0) tryUnlock(0)

        // 1 — Краевед: исторический маршрут
        if (completedRoute.category == "historical") tryUnlock(1)

        // 2 — Хозяин тайги: маршрут Столбы (id=6)
        if (completedRoute.id == 6) tryUnlock(2)

        // 3 — 10 000 шагов: маршрут >= 10 км
        if (completedRoute.distanceKm >= 10f) tryUnlock(3)

        // 4 — Исследователь: 5 разных маршрутов
        if (profile.completedRouteSet().size + 1 >= 5) tryUnlock(4)

        // 5 — Коллекционер: 5 достижений
        if (unlocked.size >= 5) tryUnlock(5)

        // 6 — Марафонец: 50 км суммарно
        if (profile.kmTotal + completedRoute.distanceKm.toInt() >= 50) tryUnlock(6)

        // 7 — Легенда города: 2000 XP
        if (profile.xpCurrent + completedRoute.xpReward >= 2000) tryUnlock(7)

        // 8 — Покоритель Столбов
        if (completedRoute.id == 6) tryUnlock(8)

        // 9 — Сын Енисея
        if (completedRoute.id == 2) tryUnlock(9)

        return newUnlocks
    }
}