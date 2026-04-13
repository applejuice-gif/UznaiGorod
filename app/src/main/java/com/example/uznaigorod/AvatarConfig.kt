package com.example.uznaigorod

data class AvatarLevel(
    val avatarResId: Int,
    val requiredXp: Int,
    val title: String
)

object AvatarConfig {
    val avatars = listOf(
        AvatarLevel(R.drawable.avatar_1, 0,    "Новичок"),
        AvatarLevel(R.drawable.avatar_2, 400,  "Путник"),
        AvatarLevel(R.drawable.avatar_3, 1000, "Краевед"),
        AvatarLevel(R.drawable.avatar_4, 2000, "Следопыт"),
        AvatarLevel(R.drawable.avatar_5, 5000, "Легенда")
    )

    fun getUnlocked(xp: Int) = avatars.filter { xp >= it.requiredXp }
    fun getLevel(xp: Int): String = when {
        xp >= 5000 -> "Легенда"
        xp >= 2000 -> "Следопыт"
        xp >= 1000 -> "Краевед"
        xp >= 400  -> "Путник"
        else       -> "Новичок"
    }
}