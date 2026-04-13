package com.example.uznaigorod

import android.content.Intent
import android.graphics.Typeface
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat

class RouteDetailActivity : AppCompatActivity() {

    companion object {
        const val EXTRA_ROUTE_ID = "route_id"
    }

    private lateinit var route: RouteData

    private val routeCovers = listOf(
        Pair("🏛️", intArrayOf(0xFF1A6B3C.toInt(), 0xFF2E7D52.toInt())),
        Pair("🌊", intArrayOf(0xFF0D47A1.toInt(), 0xFF1565C0.toInt())),
        Pair("🏗️", intArrayOf(0xFF4A148C.toInt(), 0xFF6A1B9A.toInt())),
        Pair("🌲", intArrayOf(0xFF2E7D32.toInt(), 0xFF388E3C.toInt())),
        Pair("🔭", intArrayOf(0xFFE65100.toInt(), 0xFFF57C00.toInt())),
        Pair("🗻", intArrayOf(0xFF37474F.toInt(), 0xFF546E7A.toInt())),
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        val routeId = intent.getIntExtra(EXTRA_ROUTE_ID, 1)
        route = Routes.all.first { it.id == routeId }

        setupUI()
    }

    private fun setupUI() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(0xFFF5F5F5.toInt())
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        // Фото-баннер с шапкой
        root.addView(buildBanner())

        // Основная инфо карточка
        root.addView(buildInfoCard())

        // Точки маршрута
        root.addView(buildPointsSection())

        // Кнопка внизу
        root.addView(buildStartButton())

        scroll.addView(root)
        setContentView(scroll)
    }

    private fun buildBanner(): View {
        val coverIndex = Routes.all.indexOfFirst { it.id == route.id }.coerceIn(0, routeCovers.size - 1)
        val cover = routeCovers[coverIndex]
        val statusBarHeight = getStatusBarHeight()

        val frame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 260.dp
            )
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                cover.second
            )
        }

        // Большой эмодзи
        val tvEmoji = TextView(this).apply {
            text = cover.first
            textSize = 72f
            gravity = Gravity.CENTER
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }

        // Градиент снизу
        val overlay = View(this).apply {
            background = android.graphics.drawable.GradientDrawable(
                android.graphics.drawable.GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(android.graphics.Color.TRANSPARENT, 0xCC000000.toInt())
            )
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, 120.dp, Gravity.BOTTOM
            )
        }

        // Кнопка назад
        val btnBack = ImageButton(this).apply {
            setImageResource(R.drawable.ic_arrow_back)
            setBackgroundResource(android.R.color.transparent)
            imageTintList = android.content.res.ColorStateList.valueOf(0xFFFFFFFF.toInt())
            layoutParams = FrameLayout.LayoutParams(48.dp, 48.dp).apply {
                topMargin = statusBarHeight + 8.dp
                marginStart = 8.dp
            }
            setOnClickListener { finish() }
        }

        // Название и категория внизу баннера
        val bottomInfo = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(20.dp, 0, 20.dp, 20.dp)
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.BOTTOM
            )
        }

        val tvCategory = TextView(this).apply {
            text = getCategoryLabel(route.category)
            textSize = 12f
            setTextColor(0xCCFFFFFF.toInt())
            setTypeface(null, Typeface.BOLD)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 4.dp }
        }

        val tvTitle = TextView(this).apply {
            text = route.title
            textSize = 26f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
        }

        bottomInfo.addView(tvCategory)
        bottomInfo.addView(tvTitle)

        frame.addView(tvEmoji)
        frame.addView(overlay)
        frame.addView(btnBack)
        frame.addView(bottomInfo)
        return frame
    }

    private fun buildInfoCard(): View {
        val card = CardView(this).apply {
            radius = 20.dp.toFloat()
            cardElevation = 6f
            setCardBackgroundColor(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(16.dp, 16.dp, 16.dp, 8.dp) }
        }

        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp, 16.dp, 16.dp, 16.dp)
        }

        // Описание
        val tvDesc = TextView(this).apply {
            text = route.description
            textSize = 15f
            setTextColor(0xFF444444.toInt())
            setLineSpacing(0f, 1.4f)
        }

        // Разделитель
        val divider = View(this).apply {
            setBackgroundColor(0xFFEEEEEE.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 1.dp
            ).apply { setMargins(0, 14.dp, 0, 14.dp) }
        }

        // Чипы со статистикой
        val statsRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
        }

        fun statItem(icon: String, value: String, label: String): LinearLayout {
            val col = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            col.addView(TextView(this).apply {
                text = icon
                textSize = 22f
                gravity = Gravity.CENTER
            })
            col.addView(TextView(this).apply {
                text = value
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(0xFF1A1A1A.toInt())
                gravity = Gravity.CENTER
            })
            col.addView(TextView(this).apply {
                text = label
                textSize = 11f
                setTextColor(0xFF888888.toInt())
                gravity = Gravity.CENTER
            })
            return col
        }

        statsRow.addView(statItem("📍", "${route.points.size}", "точек"))
        statsRow.addView(View(this).apply {
            setBackgroundColor(0xFFEEEEEE.toInt())
            layoutParams = LinearLayout.LayoutParams(1.dp, 40.dp).apply { setMargins(0, 4.dp, 0, 4.dp) }
        })
        statsRow.addView(statItem("🚶", "${route.distanceKm} км", "дистанция"))
        statsRow.addView(View(this).apply {
            setBackgroundColor(0xFFEEEEEE.toInt())
            layoutParams = LinearLayout.LayoutParams(1.dp, 40.dp).apply { setMargins(0, 4.dp, 0, 4.dp) }
        })
        statsRow.addView(statItem("⏱", "${route.durationHours} ч", "время"))
        statsRow.addView(View(this).apply {
            setBackgroundColor(0xFFEEEEEE.toInt())
            layoutParams = LinearLayout.LayoutParams(1.dp, 40.dp).apply { setMargins(0, 4.dp, 0, 4.dp) }
        })
        statsRow.addView(statItem("⭐", "+${route.xpReward}", "XP"))

        content.addView(tvDesc)
        content.addView(divider)
        content.addView(statsRow)
        card.addView(content)
        return card
    }

    private fun buildPointsSection(): View {
        val section = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { setMargins(16.dp, 8.dp, 16.dp, 0) }
        }

        val tvHeader = TextView(this).apply {
            text = "Точки маршрута"
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF1A1A1A.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 8.dp }
        }
        section.addView(tvHeader)

        route.points.forEachIndexed { i, point ->
            section.addView(buildPointRow(i, point))
        }

        return section
    }

    private fun buildPointRow(index: Int, point: RoutePoint): View {
        val card = CardView(this).apply {
            radius = 14.dp.toFloat()
            cardElevation = 3f
            setCardBackgroundColor(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 8.dp }
        }

        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(14.dp, 12.dp, 14.dp, 12.dp)
        }

        // Номер
        val tvNum = TextView(this).apply {
            text = "${index + 1}"
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(ContextCompat.getColor(this@RouteDetailActivity, R.color.green_primary))
                cornerRadius = 20.dp.toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(36.dp, 36.dp).apply { marginEnd = 12.dp }
        }

        // Текст
        val textCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val tvName = TextView(this).apply {
            text = point.name
            textSize = 14f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFF1A1A1A.toInt())
        }

        val tvDesc = TextView(this).apply {
            text = point.description
            textSize = 12f
            setTextColor(0xFF777777.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 2.dp }
        }

        // Иконка вопроса если есть
        val tvQuiz = if (point.question != null) TextView(this).apply {
            text = "❓"
            textSize = 16f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { marginStart = 8.dp }
        } else null

        textCol.addView(tvName)
        textCol.addView(tvDesc)
        row.addView(tvNum)
        row.addView(textCol)
        if (tvQuiz != null) row.addView(tvQuiz)
        card.addView(row)
        return card
    }

    private fun buildStartButton(): View {
        val navBarHeight = getNavBarHeight()
        val wrapper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(16.dp, 16.dp, 16.dp, 16.dp + navBarHeight)
        }

        val btnMap = TextView(this).apply {
            text = "🗺 Смотреть на карте"
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(ContextCompat.getColor(this@RouteDetailActivity, R.color.green_primary))
                cornerRadius = 24.dp.toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 54.dp
            )
            setOnClickListener {
                startActivity(Intent(this@RouteDetailActivity, RouteMapActivity::class.java).apply {
                    putExtra(RouteMapActivity.EXTRA_ROUTE_ID, route.id)
                })
            }
        }

        wrapper.addView(btnMap)
        return wrapper
    }

    private fun getCategoryLabel(category: String): String = when (category) {
        "historical"   -> "🏛 История"
        "waterfront"   -> "🌊 Набережная"
        "architecture" -> "🏗 Архитектура"
        "nature"       -> "🌿 Природа"
        "viewpoints"   -> "🔭 Смотровые"
        else           -> "🗺 Маршрут"
    }

    private fun getStatusBarHeight(): Int {
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private fun getNavBarHeight(): Int {
        val resourceId = resources.getIdentifier("navigation_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private val Int.dp: Int get() = (this * resources.displayMetrics.density).toInt()
}