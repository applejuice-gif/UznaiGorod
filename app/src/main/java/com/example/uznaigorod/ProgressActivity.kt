package com.example.uznaigorod

import android.app.Dialog
import android.os.Bundle
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.example.uznaigorod.databinding.ActivityProgressBinding
import kotlinx.coroutines.launch

class ProgressActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProgressBinding
    private lateinit var db: AppDatabase
    private var currentProfile: UserProfileEntity = UserProfileEntity()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = resources.getColor(R.color.green_primary, theme)
        binding = ActivityProgressBinding.inflate(layoutInflater)
        setContentView(binding.root)

        db = AppDatabase.getInstance(this)
        binding.btnBack.setOnClickListener { finish() }
        binding.ivAvatar.setOnClickListener { showAvatarDialog() }
        loadProfile()
    }

    private fun loadProfile() {
        lifecycleScope.launch {
            currentProfile = db.userProfileDao().getProfile() ?: UserProfileEntity()
            runOnUiThread { bindData() }
        }
    }

    private fun bindData() {
        val xp = currentProfile.xpCurrent
        val xpMax = when {
            xp >= 5000 -> 9999
            xp >= 2000 -> 5000
            xp >= 1000 -> 2000
            xp >= 400  -> 1000
            else       -> 400
        }

        binding.tvLevel.text = AvatarConfig.getLevel(xp)
        binding.tvXp.text = "XP: $xp / $xpMax"
        binding.progressXp.max = xpMax
        binding.progressXp.progress = xp
        binding.tvRoutesCount.text = "Пройдено маршрутов: ${currentProfile.routesDone}"
        binding.tvKmCount.text = "Всего километров: ${currentProfile.formatKm()}"
        binding.tvTimeCount.text = "Потрачено времени: ${currentProfile.formatTimeSpent()}"

        val avatar = AvatarConfig.avatars[currentProfile.selectedAvatarIndex]
        binding.ivAvatar.setImageResource(avatar.avatarResId)

        buildAchievements()
    }

    private fun buildAchievements() {
        val container = binding.achievementsList
        while (container.childCount > 1) container.removeViewAt(1)

        val unlockedSet = currentProfile.getUnlockedSet()

        AchievementConfig.all.forEachIndexed { index, achievementDef ->
            val isUnlocked = index in unlockedSet

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = android.view.Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    bottomMargin = if (index < AchievementConfig.all.lastIndex) 12.dp else 0
                }
            }

            val emojiView = TextView(this).apply {
                text = if (isUnlocked) achievementDef.emoji else "⬜"
                textSize = 22f
                layoutParams = LinearLayout.LayoutParams(36.dp, 36.dp)
                gravity = android.view.Gravity.CENTER
                alpha = if (isUnlocked) 1f else 0.4f
            }

            val textBlock = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = 8.dp
                }
            }

            val titleView = TextView(this).apply {
                text = achievementDef.title
                textSize = 15f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(
                    if (isUnlocked)
                        ContextCompat.getColor(context, R.color.green_primary)
                    else
                        ContextCompat.getColor(context, android.R.color.darker_gray)
                )
            }

            val descView = TextView(this).apply {
                text = achievementDef.description
                textSize = 12f
                setTextColor(if (isUnlocked) 0xFF555555.toInt() else 0xFFAAAAAA.toInt())
            }

            textBlock.addView(titleView)
            textBlock.addView(descView)
            row.addView(emojiView)
            row.addView(textBlock)
            container.addView(row)

            if (index < AchievementConfig.all.lastIndex) {
                val divider = android.view.View(this).apply {
                    setBackgroundColor(0xFFF0F0F0.toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1.dp
                    ).apply { bottomMargin = 12.dp }
                }
                container.addView(divider)
            }
        }
    }

    private fun showAvatarDialog() {
        val unlocked = AvatarConfig.getUnlocked(currentProfile.xpCurrent)
        val dialog = Dialog(this)
        dialog.setContentView(R.layout.dialog_avatar_picker)
        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        val container = dialog.findViewById<LinearLayout>(R.id.avatarContainer)

        unlocked.forEach { avatarLevel ->
            val index = AvatarConfig.avatars.indexOf(avatarLevel)
            val imgView = android.widget.ImageView(this).apply {
                setImageResource(avatarLevel.avatarResId)
                layoutParams = LinearLayout.LayoutParams(80.dp, 80.dp).apply { marginEnd = 12.dp }
                scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                background = ContextCompat.getDrawable(context, R.drawable.circle_border)
                clipToOutline = true
                setOnClickListener {
                    saveSelectedAvatar(index)
                    dialog.dismiss()
                }
            }
            container.addView(imgView)
        }

        AvatarConfig.avatars.filter { currentProfile.xpCurrent < it.requiredXp }.forEach { avatarLevel ->
            val lockView = android.widget.FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(80.dp, 80.dp).apply { marginEnd = 12.dp }
            }
            val img = android.widget.ImageView(this).apply {
                setImageResource(avatarLevel.avatarResId)
                layoutParams = android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT
                )
                scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                alpha = 0.3f
            }
            val lockLabel = TextView(this).apply {
                text = "🔒 ${avatarLevel.requiredXp} XP"
                textSize = 9f
                gravity = android.view.Gravity.CENTER
                setTextColor(0xFF333333.toInt())
                layoutParams = android.widget.FrameLayout.LayoutParams(
                    android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                    android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
                    android.view.Gravity.BOTTOM
                )
                setPadding(0, 0, 0, 4.dp)
            }
            lockView.addView(img)
            lockView.addView(lockLabel)
            container.addView(lockView)
        }

        dialog.show()
    }

    private fun saveSelectedAvatar(index: Int) {
        lifecycleScope.launch {
            val updated = currentProfile.copy(selectedAvatarIndex = index)
            db.userProfileDao().saveProfile(updated)
            currentProfile = updated
            runOnUiThread {
                binding.ivAvatar.setImageResource(AvatarConfig.avatars[index].avatarResId)
            }
        }
    }

    private val Int.dp: Int get() = (this * resources.displayMetrics.density).toInt()
}