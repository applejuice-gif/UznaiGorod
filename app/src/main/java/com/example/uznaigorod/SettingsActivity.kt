package com.example.uznaigorod

import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class SettingsActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        db = AppDatabase.getInstance(this)
        setupUI()
    }

    private fun setupUI() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xFFF5F5F5.toInt())
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 32.dp)
        }

        root.addView(buildHeader())
        root.addView(buildSettingsCard(listOf(
            SettingItem("⚠️ Сбросить весь прогресс", "XP, достижения и маршруты будут удалены", isDestructive = true) {
                showResetAllDialog()
            }
        )))

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun buildHeader(): View {
        val statusBarHeight = getStatusBarHeight()
        val container = android.widget.FrameLayout(this).apply {
            setBackgroundColor(ContextCompat.getColor(this@SettingsActivity, R.color.green_primary))
        }
        val inner = android.widget.RelativeLayout(this).apply {
            setPadding(16.dp, statusBarHeight + 12.dp, 16.dp, 16.dp)
        }

        val btnBack = ImageButton(this).apply {
            id = View.generateViewId()
            setImageResource(R.drawable.ic_arrow_back)
            setBackgroundResource(android.R.color.transparent)
            imageTintList = android.content.res.ColorStateList.valueOf(0xFFFFFFFF.toInt())
            layoutParams = android.widget.RelativeLayout.LayoutParams(44.dp, 44.dp).apply {
                addRule(android.widget.RelativeLayout.CENTER_VERTICAL)
                addRule(android.widget.RelativeLayout.ALIGN_PARENT_START)
            }
            setOnClickListener { finish() }
        }

        val tvTitle = TextView(this).apply {
            text = "Настройки"
            textSize = 22f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            layoutParams = android.widget.RelativeLayout.LayoutParams(
                android.widget.RelativeLayout.LayoutParams.WRAP_CONTENT,
                android.widget.RelativeLayout.LayoutParams.WRAP_CONTENT
            ).apply { addRule(android.widget.RelativeLayout.CENTER_IN_PARENT) }
        }

        inner.addView(btnBack)
        inner.addView(tvTitle)
        container.addView(inner)
        return container
    }

    private fun buildSectionLabel(text: String): View {
        return TextView(this).apply {
            this.text = text
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF888888.toInt())
            setPadding(20.dp, 20.dp, 20.dp, 8.dp)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }
    }

    private fun buildSettingsCard(items: List<SettingItem>): View {
        val card = androidx.cardview.widget.CardView(this).apply {
            radius = 16.dp.toFloat()
            cardElevation = 4f
            setCardBackgroundColor(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(16.dp, 0, 16.dp, 0) }
        }

        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        items.forEachIndexed { i, item ->
            col.addView(buildSettingRow(item))
            if (i < items.lastIndex) {
                col.addView(View(this).apply {
                    setBackgroundColor(0xFFF0F0F0.toInt())
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 1.dp
                    ).apply { setMargins(16.dp, 0, 16.dp, 0) }
                })
            }
        }

        card.addView(col)
        return card
    }

    private fun buildSettingRow(item: SettingItem): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(16.dp, 14.dp, 16.dp, 14.dp)
            isClickable = true
            isFocusable = true
            background = android.graphics.drawable.RippleDrawable(
                android.content.res.ColorStateList.valueOf(0x22000000),
                null, null
            )
            setOnClickListener { item.onClick?.invoke() }
        }

        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tvTitle = TextView(this).apply {
            text = item.title
            textSize = 15f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(if (item.isDestructive) 0xFFB71C1C.toInt() else 0xFF1A1A1A.toInt())
        }

        val tvSubtitle = TextView(this).apply {
            text = item.subtitle
            textSize = 12f
            setTextColor(0xFF888888.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 2.dp }
        }

        textCol.addView(tvTitle)
        textCol.addView(tvSubtitle)
        row.addView(textCol)

        val tvArrow = TextView(this).apply {
            text = "›"
            textSize = 22f
            setTextColor(0xFFCCCCCC.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = 8.dp }
        }
        row.addView(tvArrow)

        return row
    }

    private fun showResetAllDialog() {
        AlertDialog.Builder(this)
            .setTitle("⚠️ Сбросить весь прогресс?")
            .setMessage("Будут удалены:\n• Весь XP\n• Все достижения\n• Все пройденные маршруты\n\nЭто действие нельзя отменить.")
            .setPositiveButton("Сбросить всё") { _, _ ->
                lifecycleScope.launch {
                    db.userProfileDao().saveProfile(UserProfileEntity())
                    runOnUiThread {
                        Toast.makeText(this@SettingsActivity, "✅ Прогресс сброшен", Toast.LENGTH_SHORT).show()
                    }
                }
            }
            .setNegativeButton("Отмена", null)
            .show()
    }

    private fun getStatusBarHeight(): Int {
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private val Int.dp: Int get() = (this * resources.displayMetrics.density).toInt()

    data class SettingItem(
        val title: String,
        val subtitle: String,
        val isDestructive: Boolean = false,
        val onClick: (() -> Unit)? = null
    )
}