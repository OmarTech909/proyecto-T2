package com.yourcompany.guimax

import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.content.Intent
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.View
import android.view.animation.AnticipateInterpolator
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.animation.doOnEnd
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.yourcompany.guimax.utils.CurrencyManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class SplashActivity : AppCompatActivity() {

    private val auth = FirebaseAuth.getInstance()
    private val animators = mutableListOf<ValueAnimator>()

    // Vistas
    private lateinit var bgGradient: View
    private lateinit var compassOuter: ImageView
    private lateinit var compassInner: ImageView
    private lateinit var appName: TextView
    private lateinit var tagline: TextView
    private lateinit var decorativeLine: View
    private lateinit var loadingIndicator: View

    override fun onCreate(savedInstanceState: Bundle?) {
        // Usa el tema del launcher para evitar parpadeo blanco
        setTheme(R.style.Theme_Guimax_Launcher)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_splash)

        initViews()
        startIntroAnimation()

        lifecycleScope.launch {
            delay(3500) // Tiempo suficiente para disfrutar la animación
            checkSessionAndNavigate()
        }
    }

    private fun initViews() {
        bgGradient = findViewById(R.id.bg_gradient)
        compassOuter = findViewById(R.id.compass_outer)
        compassInner = findViewById(R.id.compass_inner)
        appName = findViewById(R.id.app_name)
        tagline = findViewById(R.id.tagline)
        decorativeLine = findViewById(R.id.decorative_line)
        loadingIndicator = findViewById(R.id.loading_indicator)
    }

    private fun startIntroAnimation() {
        // 1. Fondo degradado con respiración sutil
        val bgAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 5000
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
            interpolator = LinearInterpolator()
            addUpdateListener { animator ->
                val fraction = animator.animatedValue as Float
                (bgGradient.background as? GradientDrawable)?.let { drawable ->
                    val offsetX = 0.1f * kotlin.math.sin(fraction * Math.PI * 2).toFloat()
                    val offsetY = 0.1f * kotlin.math.cos(fraction * Math.PI * 2).toFloat()
                    drawable.setGradientCenter(0.5f + offsetX, 0.4f + offsetY)
                }
            }
        }
        animators.add(bgAnimator)
        bgAnimator.start()

        // 2. Brújula exterior rota lentamente
        val compassRotation = ObjectAnimator.ofFloat(compassOuter, View.ROTATION, 0f, 360f).apply {
            duration = 25000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
        }
        animators.add(compassRotation)
        compassRotation.start()

        // 3. Brújula interior rota en sentido contrario (más rápido)
        val innerRotation = ObjectAnimator.ofFloat(compassInner, View.ROTATION, 0f, -360f).apply {
            duration = 18000
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
        }
        animators.add(innerRotation)
        innerRotation.start()

        // 4. Entrada del nombre con efecto elegante
        appName.apply {
            alpha = 0f
            scaleX = 0.7f
            scaleY = 0.7f
            translationY = 80f
        }

        val nameScaleX = ObjectAnimator.ofFloat(appName, View.SCALE_X, 0.7f, 1f)
        val nameScaleY = ObjectAnimator.ofFloat(appName, View.SCALE_Y, 0.7f, 1f)
        val nameAlpha = ObjectAnimator.ofFloat(appName, View.ALPHA, 0f, 1f)
        val nameTranslate = ObjectAnimator.ofFloat(appName, View.TRANSLATION_Y, 80f, 0f)

        AnimatorSet().apply {
            playTogether(nameScaleX, nameScaleY, nameAlpha, nameTranslate)
            startDelay = 500
            duration = 1000
            interpolator = OvershootInterpolator(0.7f)
            start()
        }

        // 5. Línea decorativa se expande desde el centro
        decorativeLine.apply {
            scaleX = 0f
            alpha = 0f
            pivotX = 0.5f
        }

        val lineScale = ObjectAnimator.ofFloat(decorativeLine, View.SCALE_X, 0f, 1f)
        val lineAlpha = ObjectAnimator.ofFloat(decorativeLine, View.ALPHA, 0f, 0.8f)

        AnimatorSet().apply {
            playTogether(lineScale, lineAlpha)
            startDelay = 1100
            duration = 800
            interpolator = AnticipateInterpolator(0.5f)
            start()
        }

        // 6. Tagline aparece con fade suave
        tagline.apply {
            alpha = 0f
            translationY = 40f
        }

        val tagAlpha = ObjectAnimator.ofFloat(tagline, View.ALPHA, 0f, 1f)
        val tagTranslate = ObjectAnimator.ofFloat(tagline, View.TRANSLATION_Y, 40f, 0f)

        AnimatorSet().apply {
            playTogether(tagAlpha, tagTranslate)
            startDelay = 1500
            duration = 900
            interpolator = OvershootInterpolator(0.4f)
            start()
        }

        // 7. Indicador de carga aparece con pulse
        loadingIndicator.apply {
            alpha = 0f
            scaleX = 0.3f
            scaleY = 0.3f
        }

        val loadAlpha = ObjectAnimator.ofFloat(loadingIndicator, View.ALPHA, 0f, 1f)
        val loadScaleX = ObjectAnimator.ofFloat(loadingIndicator, View.SCALE_X, 0.3f, 1f)
        val loadScaleY = ObjectAnimator.ofFloat(loadingIndicator, View.SCALE_Y, 0.3f, 1f)

        AnimatorSet().apply {
            playTogether(loadAlpha, loadScaleX, loadScaleY)
            startDelay = 2100
            duration = 700
            interpolator = OvershootInterpolator(1.5f)
            start()
        }

        // Pulse continuo del indicador
        val pulseX = ObjectAnimator.ofFloat(loadingIndicator, View.SCALE_X, 1f, 1.2f, 1f).apply {
            duration = 1500
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
        }
        val pulseY = ObjectAnimator.ofFloat(loadingIndicator, View.SCALE_Y, 1f, 1.2f, 1f).apply {
            duration = 1500
            repeatCount = ValueAnimator.INFINITE
            repeatMode = ValueAnimator.REVERSE
        }

        AnimatorSet().apply {
            playTogether(pulseX, pulseY)
            startDelay = 2800
            start()
        }
    }

    private suspend fun checkSessionAndNavigate() {
        val currentUser = auth.currentUser

        if (currentUser != null && currentUser.isEmailVerified) {
            // Cargamos datos primero. La animación de salida se ejecutará dentro de loadUserDataAndGoMain
            loadUserDataAndGoMain(currentUser.uid)
        } else {
            // Si no hay sesión, animamos la salida y vamos al Login
            startExitAnimation {
                goToLogin()
            }
        }
    }

    private fun startExitAnimation(onComplete: () -> Unit) {
        animators.forEach { it.cancel() }

        val fadeOut = ObjectAnimator.ofFloat(
            findViewById<View>(android.R.id.content),
            View.ALPHA,
            1f,
            0f
        ).apply {
            duration = 400
            interpolator = LinearInterpolator()
            doOnEnd { onComplete() }
        }
        fadeOut.start()
    }

    private suspend fun loadUserDataAndGoMain(userId: String) {
        try {
            val document = withContext(Dispatchers.IO) {
                // Timeout de 5 segundos para evitar que la app se quede colgada
                // si la conexión a Firestore falla.
                withTimeoutOrNull(5000L) {
                    FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(userId)
                        .get()
                        .await()
                }
            }

            if (document != null && document.exists()) {
                val currencyCode = document.getString("currencyCode") ?: "USD"
                val currencySymbol = document.getString("currencySymbol") ?: "$"
                CurrencyManager.setCurrency(currencyCode, currencySymbol)
            } else {
                // Si hay timeout o no existe el documento, usamos valores por defecto
                CurrencyManager.setCurrency("USD", "$")
            }

        } catch (e: Exception) {
            CurrencyManager.setCurrency("USD", "$")
        }

        withContext(Dispatchers.Main) {
            startExitAnimation {
                startActivity(Intent(this@SplashActivity, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
                overridePendingTransition(0, 0)
            }
        }
    }

    private fun goToLogin() {
        startActivity(Intent(this, LoginActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
        overridePendingTransition(0, 0)
    }

    override fun onDestroy() {
        super.onDestroy()
        animators.forEach { it.cancel() }
    }
}