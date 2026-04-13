package com.example.uznaigorod

import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class RoutesActivity : AppCompatActivity() {

    private val routeCovers = listOf(
        Pair("🏛️", intArrayOf(0xFF1A6B3C.toInt(), 0xFF2E7D52.toInt())),
        Pair("🌊", intArrayOf(0xFF0D47A1.toInt(), 0xFF1565C0.toInt())),
        Pair("🏗️", intArrayOf(0xFF4A148C.toInt(), 0xFF6A1B9A.toInt())),
        Pair("🌲", intArrayOf(0xFF2E7D32.toInt(), 0xFF388E3C.toInt())),
        Pair("🔭", intArrayOf(0xFFE65100.toInt(), 0xFFF57C00.toInt())),
        Pair("🗻", intArrayOf(0xFF37474F.toInt(), 0xFF546E7A.toInt())),
    )

    private lateinit var db: AppDatabase
    private var completedRouteIds: Set<Int> = emptySet()
    private lateinit var routesContainer: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        db = AppDatabase.getInstance(this)

        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xFFF5F5F5.toInt())
            clipToPadding = false
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 0, 0, 16.dp)
        }

        root.addView(buildHeader())

        val tvSubtitle = TextView(this).apply {
            text = "Выберите маршрут и отправляйтесь исследовать Красноярск"
            textSize = 14f
            setTextColor(0xFF666666.toInt())
            setPadding(20.dp, 16.dp, 20.dp, 8.dp)
        }
        root.addView(tvSubtitle)

        routesContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(routesContainer)

        scroll.addView(root)
        setContentView(scroll)

        loadProfileAndBuildCards()
    }

    override fun onResume() {
        super.onResume()
        loadProfileAndBuildCards()
    }

    // Только один метод — показываем первые 3 маршрута
    private fun loadProfileAndBuildCards() {
        lifecycleScope.launch {
            val profile = db.userProfileDao().getProfile() ?: UserProfileEntity()
            completedRouteIds = profile.completedRouteSet()
            runOnUiThread {
                routesContainer.removeAllViews()
                Routes.all.forEachIndexed { index, route ->
                    routesContainer.addView(buildRouteCard(route, index))
                }
            }
        }
    }

    private fun buildHeader(): View {
        val container = FrameLayout(this).apply {
            setBackgroundColor(ContextCompat.getColor(this@RoutesActivity, R.color.green_primary))
        }
        val inner = RelativeLayout(this)
        val statusBarHeight = getStatusBarHeight()
        inner.setPadding(16.dp, statusBarHeight + 12.dp, 16.dp, 16.dp)

        val btnBack = ImageButton(this).apply {
            id = View.generateViewId()
            setImageResource(R.drawable.ic_arrow_back)
            setBackgroundResource(android.R.color.transparent)
            imageTintList = android.content.res.ColorStateList.valueOf(0xFFFFFFFF.toInt())
            layoutParams = RelativeLayout.LayoutParams(44.dp, 44.dp).apply {
                addRule(RelativeLayout.CENTER_VERTICAL)
                addRule(RelativeLayout.ALIGN_PARENT_START)
            }
            setOnClickListener { finish() }
        }

        val tvTitle = TextView(this).apply {
            text = "Маршруты"
            textSize = 22f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            layoutParams = RelativeLayout.LayoutParams(
                RelativeLayout.LayoutParams.WRAP_CONTENT,
                RelativeLayout.LayoutParams.WRAP_CONTENT
            ).apply { addRule(RelativeLayout.CENTER_IN_PARENT) }
        }

        inner.addView(btnBack)
        inner.addView(tvTitle)
        container.addView(inner)
        return container
    }

    private fun buildRouteCard(route: RouteData, index: Int): View {
        val isCompleted = route.id in completedRouteIds

        val card = CardView(this).apply {
            radius = 20.dp.toFloat()
            cardElevation = if (isCompleted) 3f else 6f
            setCardBackgroundColor(if (isCompleted) 0xFFF9FFF9.toInt() else 0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(16.dp, 10.dp, 16.dp, 4.dp) }
        }

        val inner = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        inner.addView(buildPhotoBanner(route, index, isCompleted))

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp, 14.dp, 16.dp, 16.dp)
        }

        val titleRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val tvTitle = TextView(this).apply {
            text = route.title
            textSize = 17f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF1A1A1A.toInt())
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        titleRow.addView(tvTitle)

        if (isCompleted) {
            val tvDone = TextView(this).apply {
                text = "✅ Пройден"
                textSize = 12f
                setTypeface(null, android.graphics.Typeface.BOLD)
                setTextColor(0xFF2E7D32.toInt())
                background = GradientDrawable().apply {
                    setColor(0xFFE8F5E9.toInt())
                    cornerRadius = 20.dp.toFloat()
                }
                setPadding(10.dp, 4.dp, 10.dp, 4.dp)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginStart = 8.dp }
            }
            titleRow.addView(tvDone)
        }

        val tvDesc = TextView(this).apply {
            text = route.description
            textSize = 13f
            setTextColor(0xFF777777.toInt())
            maxLines = 2
            ellipsize = android.text.TextUtils.TruncateAt.END
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 4.dp }
        }

        val chipsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 10.dp }
        }
        chipsRow.addView(buildChip("📍 ${route.points.size} точек", 0xFFE8F5E9.toInt(), 0xFF2E7D32.toInt()))
        chipsRow.addView(buildChip("🚶 ${route.distanceKm} км", 0xFFE3F2FD.toInt(), 0xFF1565C0.toInt()))
        chipsRow.addView(buildChip("⭐ +${route.xpReward} XP", 0xFFFFF8E1.toInt(), 0xFFF57F17.toInt()))

        val btnLabel = if (isCompleted) "🔁 Пройти снова" else "Начать маршрут"
        val btnColor = if (isCompleted) 0xFF546E7A.toInt() else
            ContextCompat.getColor(this, R.color.green_primary)

        val btnStart = TextView(this).apply {
            text = btnLabel
            textSize = 15f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            background = buildRoundedButtonBg(btnColor)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 48.dp
            ).apply { topMargin = 14.dp }
            setOnClickListener {
                startActivity(Intent(this@RoutesActivity, RouteDetailActivity::class.java).apply {
                    putExtra(RouteDetailActivity.EXTRA_ROUTE_ID, route.id)
                })
            }
        }

        content.addView(titleRow)
        content.addView(tvDesc)
        content.addView(chipsRow)
        content.addView(btnStart)

        inner.addView(content)
        card.addView(inner)
        return card
    }

    private fun buildPhotoBanner(route: RouteData, index: Int, isCompleted: Boolean): View {
        val cover = routeCovers.getOrNull(index)
            ?: Pair("🗺️", intArrayOf(0xFF388E3C.toInt(), 0xFF1B5E20.toInt()))

        val frame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 160.dp
            )
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                cover.second
            ).apply {
                cornerRadii = floatArrayOf(20f, 20f, 20f, 20f, 0f, 0f, 0f, 0f)
            }
            alpha = if (isCompleted) 0.75f else 1f
        }

        val tvEmoji = TextView(this).apply {
            text = cover.first
            textSize = 56f
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        val overlay = View(this).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(android.graphics.Color.TRANSPARENT, 0xDD000000.toInt())
            )
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, 100.dp, Gravity.BOTTOM
            )
        }

        val tvDuration = TextView(this).apply {
            text = "⏱ ${route.durationHours} ч"
            textSize = 12f
            setTextColor(0xFFFFFFFF.toInt())
            setTypeface(null, android.graphics.Typeface.BOLD)
            setShadowLayer(4f, 0f, 1f, 0xFF000000.toInt())
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM or Gravity.END
            ).apply { setMargins(0, 0, 14.dp, 12.dp) }
        }

        frame.addView(tvEmoji)
        frame.addView(overlay)

        if (isCompleted) {
            val tvCheck = TextView(this).apply {
                text = "✅"
                textSize = 32f
                gravity = Gravity.CENTER
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
            }
            frame.addView(tvCheck)
        }

        frame.addView(tvDuration)
        return frame
    }

    private fun buildChip(text: String, bgColor: Int, textColor: Int): TextView {
        return TextView(this).apply {
            this.text = text
            textSize = 12f
            setTextColor(textColor)
            background = GradientDrawable().apply {
                setColor(bgColor)
                cornerRadius = 20.dp.toFloat()
            }
            setPadding(10.dp, 5.dp, 10.dp, 5.dp)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginEnd = 8.dp }
        }
    }

    private fun buildRoundedButtonBg(color: Int, cornerDp: Int = 24): GradientDrawable {
        return GradientDrawable().apply {
            setColor(color)
            cornerRadius = cornerDp.dp.toFloat()
        }
    }
    private fun getStatusBarHeight(): Int {
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private val Int.dp: Int get() = (this * resources.displayMetrics.density).toInt()
}