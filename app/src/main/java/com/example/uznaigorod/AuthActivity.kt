package com.example.uznaigorod

import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch

class AuthActivity : AppCompatActivity() {

    private lateinit var db: AppDatabase

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = android.graphics.Color.TRANSPARENT
        WindowInsetsControllerCompat(window, window.decorView).isAppearanceLightStatusBars = false

        db = AppDatabase.getInstance(this)

        // Проверяем — если профиль уже есть, пропускаем регистрацию
        lifecycleScope.launch {
            val profile = db.userProfileDao().getProfile()
            if (profile != null && profile.nickname.isNotBlank()) {
                runOnUiThread { goToMain() }
            } else {
                runOnUiThread { setupUI() }
            }
        }
    }

    private fun setupUI() {
        val statusBarHeight = getStatusBarHeight()

        val root = android.widget.ScrollView(this).apply {
            setBackgroundColor(0xFFF5F5F5.toInt())
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(32.dp, statusBarHeight + 48.dp, 32.dp, 32.dp)
        }

        // Логотип / эмодзи
        val tvLogo = TextView(this).apply {
            text = "🏙"
            textSize = 72f
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 8.dp }
        }

        // Заголовок
        val tvTitle = TextView(this).apply {
            text = "Узнай город"
            textSize = 32f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF1A1A1A.toInt())
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 8.dp }
        }

        // Подзаголовок
        val tvSubtitle = TextView(this).apply {
            text = "Исследуй Красноярск с помощью\nмаршрутов и заданий"
            textSize = 15f
            setTextColor(0xFF777777.toInt())
            gravity = Gravity.CENTER
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 40.dp }
        }

        // Карточка с формой
        val card = androidx.cardview.widget.CardView(this).apply {
            radius = 20.dp.toFloat()
            cardElevation = 8f
            setCardBackgroundColor(0xFFFFFFFF.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val cardContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(24.dp, 24.dp, 24.dp, 24.dp)
        }

        // Метка никнейма
        val tvNicknameLabel = TextView(this).apply {
            text = "Ваш никнейм"
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF555555.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 6.dp }
        }

        // Поле никнейма
        val etNickname = EditText(this).apply {
            hint = "Например: Путешественник"
            textSize = 15f
            setTextColor(0xFF1A1A1A.toInt())
            setHintTextColor(0xFFAAAAAA.toInt())
            inputType = android.text.InputType.TYPE_CLASS_TEXT
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFFF5F5F5.toInt())
                cornerRadius = 12.dp.toFloat()
                setStroke(1.dp, 0xFFDDDDDD.toInt())
            }
            setPadding(14.dp, 12.dp, 14.dp, 12.dp)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 20.dp }
        }

        // Метка телефона
        val tvPhoneLabel = TextView(this).apply {
            text = "Номер телефона"
            textSize = 13f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFF555555.toInt())
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 6.dp }
        }

        // Поле телефона
        val etPhone = EditText(this).apply {
            hint = "+7 (___) ___-__-__"
            textSize = 15f
            setTextColor(0xFF1A1A1A.toInt())
            setHintTextColor(0xFFAAAAAA.toInt())
            inputType = android.text.InputType.TYPE_CLASS_PHONE
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFFF5F5F5.toInt())
                cornerRadius = 12.dp.toFloat()
                setStroke(1.dp, 0xFFDDDDDD.toInt())
            }
            setPadding(14.dp, 12.dp, 14.dp, 12.dp)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = 24.dp }

            // Автоформатирование номера
            addTextChangedListener(PhoneNumberFormatter(this))
        }

        // Кнопка входа
        val btnEnter = TextView(this).apply {
            text = "Начать исследование →"
            textSize = 16f
            setTypeface(null, android.graphics.Typeface.BOLD)
            setTextColor(0xFFFFFFFF.toInt())
            gravity = Gravity.CENTER
            background = android.graphics.drawable.GradientDrawable().apply {
                setColor(0xFF2E7D32.toInt())
                cornerRadius = 14.dp.toFloat()
            }
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 54.dp
            )
            setOnClickListener {
                val nickname = etNickname.text.toString().trim()
                val phone = etPhone.text.toString().trim()

                if (nickname.length < 2) {
                    Toast.makeText(this@AuthActivity, "Введите никнейм (минимум 2 символа)", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }
                if (phone.length < 16) {
                    Toast.makeText(this@AuthActivity, "Введите корректный номер телефона", Toast.LENGTH_SHORT).show()
                    return@setOnClickListener
                }

                saveAndContinue(nickname, phone)
            }
        }

        cardContent.addView(tvNicknameLabel)
        cardContent.addView(etNickname)
        cardContent.addView(tvPhoneLabel)
        cardContent.addView(etPhone)
        cardContent.addView(btnEnter)
        card.addView(cardContent)

        container.addView(tvLogo)
        container.addView(tvTitle)
        container.addView(tvSubtitle)
        container.addView(card)

        root.addView(container)
        setContentView(root)
    }

    private fun saveAndContinue(nickname: String, phone: String) {
        lifecycleScope.launch {
            val profile = UserProfileEntity(
                nickname = nickname,
                phone = phone
            )
            db.userProfileDao().saveProfile(profile)
            runOnUiThread { goToMain() }
        }
    }

    private fun goToMain() {
        startActivity(Intent(this, MainActivity::class.java))
        finish()
    }

    private fun getStatusBarHeight(): Int {
        val resourceId = resources.getIdentifier("status_bar_height", "dimen", "android")
        return if (resourceId > 0) resources.getDimensionPixelSize(resourceId) else 0
    }

    private val Int.dp: Int get() = (this * resources.displayMetrics.density).toInt()
}