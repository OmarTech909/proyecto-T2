package com.yourcompany.guimax

import android.animation.ObjectAnimator
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.Editable
import android.text.TextWatcher
import android.util.Log
import android.view.MotionEvent
import android.view.inputmethod.InputMethodManager
import android.view.animation.AnticipateOvershootInterpolator
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import com.yourcompany.guimax.data.model.Currency
import com.yourcompany.guimax.databinding.ActivityLoginBinding
import com.yourcompany.guimax.utils.CurrencyManager
import org.json.JSONObject
import java.io.IOException

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var googleSignInClient: GoogleSignInClient

    private val handler = Handler(Looper.getMainLooper())
    private var isProcessing = false
    private val TAG = "LoginActivity"

    companion object {
        const val STATE_MACHINE_NAME = "State Machine 1"
        const val INPUT_CHECK = "Check"
        const val INPUT_LOOK = "Look"
        const val INPUT_HANDS_UP = "hands_up"
        const val TRIGGER_SUCCESS = "success"
        const val TRIGGER_FAIL = "fail"
        const val RC_SIGN_IN = 9001
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_login)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        checkCurrentUser()

        setupGoogleSignIn()
        animateEntry()
        setupInteractions()
        setupLoginButton()
        setupForgotPassword()
        setupRegisterLink()
        importarDatosDesdeJSON(this)
    }

    private fun checkCurrentUser() {
        val currentUser = auth.currentUser
        if (currentUser != null && currentUser.isEmailVerified) {
            val prefs = getSharedPreferences("PuriqPrefs", Context.MODE_PRIVATE)
            val onboardingCompleted = prefs.getBoolean("onboarding_completed", false)

            if (!onboardingCompleted) {
                startActivity(Intent(this, OnboardingActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
                return
            }

            loadUserCurrencyAndContinue(currentUser.uid)
        }
    }

    // 🔄 MIGRADO A FIRESTORE: Ahora busca las preferencias del usuario en la nueva base de datos
    private fun loadUserCurrencyAndContinue(userId: String) {
        getSharedPreferences("budget_prefs", MODE_PRIVATE).edit().clear().apply()
        getSharedPreferences("trip_prefs", MODE_PRIVATE).edit().clear().apply()
        getSharedPreferences("profile_data_prefs", MODE_PRIVATE).edit().clear().apply()

        val db = FirebaseFirestore.getInstance()
        db.collection("users").document(userId).get()
            .addOnSuccessListener { document ->
                if (document != null && document.exists()) {
                    val currencyCode = document.getString("currencyCode") ?: "USD"
                    val currencySymbol = document.getString("currencySymbol") ?: "$"
                    CurrencyManager.setCurrency(currencyCode, currencySymbol)
                    Log.d(TAG, "Moneda cargada desde Firestore: $currencyCode $currencySymbol")
                }

                startActivity(Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
                overridePendingTransition(0, 0)
            }
            .addOnFailureListener {
                startActivity(Intent(this, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                })
                finish()
                overridePendingTransition(0, 0)
            }
    }

    private fun setupLoginButton() {
        binding.loginButton.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                Log.d(TAG, "🖱️ Botón presionado - bloqueando cambio de foco del oso")
            }
            false
        }

        binding.loginButton.setOnClickListener {
            if (isProcessing) return@setOnClickListener

            val email = binding.usernameInput.text.toString().trim()
            val password = binding.passwordInput.text.toString().trim()

            if (email.isEmpty() || password.isEmpty()) {
                showError("Completa todos los campos")
                return@setOnClickListener
            }

            isProcessing = true
            hideKeyboard()

            auth.signInWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        val user = auth.currentUser!!

                        if (!user.isEmailVerified) {
                            showEmailNotVerifiedDialog(user)
                            isProcessing = false
                            return@addOnCompleteListener
                        }

                        handleLoginSuccess(user.uid)
                    } else {
                        handleError(task.exception?.message ?: "Error de autenticación")
                    }
                }
        }
    }

    private fun showEmailNotVerifiedDialog(user: com.google.firebase.auth.FirebaseUser) {
        AlertDialog.Builder(this)
            .setTitle("📧 Verifica tu correo")
            .setMessage("Debes verificar tu correo electrónico para continuar. ¿Deseas reenviar el correo de verificación?")
            .setPositiveButton("Reenviar") { _, _ ->
                user.sendEmailVerification()
                    .addOnSuccessListener {
                        Toast.makeText(this, "Correo reenviado", Toast.LENGTH_SHORT).show()
                    }
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun handleLoginSuccess(userId: String) {
        safeFireTrigger(TRIGGER_SUCCESS)

        binding.loginButton.text = "¡Bienvenido!"
        binding.loginButton.backgroundTintList = android.content.res.ColorStateList.valueOf(
            android.graphics.Color.parseColor("#4CAF50")
        )

        handler.postDelayed({
            startActivity(Intent(this, OnboardingActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            })
            finish()
        }, 1500)
    }

    private fun setupGoogleSignIn() {
        val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(getString(R.string.default_web_client_id))
            .requestEmail()
            .build()
        googleSignInClient = GoogleSignIn.getClient(this, gso)

        binding.googleButton.setOnClickListener {
            val signInIntent = googleSignInClient.signInIntent
            startActivityForResult(signInIntent, RC_SIGN_IN)
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)

        if (requestCode == RC_SIGN_IN) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(data)
            try {
                val account = task.getResult(ApiException::class.java)!!
                firebaseAuthWithGoogle(account.idToken!!, account)
            } catch (e: ApiException) {
                Log.w(TAG, "Google sign in failed", e)
                Toast.makeText(this, "Error al iniciar sesión con Google", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun firebaseAuthWithGoogle(idToken: String, account: com.google.android.gms.auth.api.signin.GoogleSignInAccount) {
        val credential = GoogleAuthProvider.getCredential(idToken, null)

        auth.signInWithCredential(credential)
            .addOnCompleteListener(this) { task ->
                if (task.isSuccessful) {
                    val user = auth.currentUser!!
                    val isNewUser = task.result?.additionalUserInfo?.isNewUser ?: false

                    if (isNewUser) {
                        createGoogleUserProfile(user.uid, account)
                    } else {
                        handleLoginSuccess(user.uid)
                    }
                } else {
                    handleError(task.exception?.message ?: "Autenticación fallida")
                }
            }
    }

    // 🔄 MIGRADO A FIRESTORE: Guarda el perfil del usuario autenticado con Google en colecciones Firestore
    private fun createGoogleUserProfile(userId: String, account: com.google.android.gms.auth.api.signin.GoogleSignInAccount) {
        val detectedCurrency = detectCurrencyFromEmail(account.email ?: "")
        val db = FirebaseFirestore.getInstance()

        val userData = hashMapOf(
            "name" to (account.displayName ?: ""),
            "email" to (account.email ?: ""),
            "photoUrl" to (account.photoUrl?.toString() ?: ""),
            "currencyCode" to detectedCurrency.code,
            "currencySymbol" to detectedCurrency.symbol,
            "currencyName" to detectedCurrency.name,
            "createdAt" to System.currentTimeMillis(),
            "provider" to "google"
        )

        db.collection("users").document(userId).set(userData)
            .addOnSuccessListener {
                CurrencyManager.setCurrency(detectedCurrency.code, detectedCurrency.symbol)
                handleLoginSuccess(userId)
            }
            .addOnFailureListener {
                handleLoginSuccess(userId)
            }
    }

    private fun detectCurrencyFromEmail(email: String): Currency {
        val found = when {
            email.endsWith(".br") -> Currency.POPULAR_TOURISM.find { it.code == "BRL" }
            email.endsWith(".mx") -> Currency.POPULAR_TOURISM.find { it.code == "MXN" }
            email.endsWith(".ar") -> Currency.POPULAR_TOURISM.find { it.code == "ARS" }
            email.endsWith(".pe") -> Currency.POPULAR_TOURISM.find { it.code == "PEN" }
            email.endsWith(".cl") -> Currency.POPULAR_TOURISM.find { it.code == "CLP" }
            email.endsWith(".co") -> Currency.POPULAR_TOURISM.find { it.code == "COP" }
            email.endsWith(".uy") -> Currency.POPULAR_TOURISM.find { it.code == "UYU" }
            email.endsWith(".es") || email.endsWith(".fr") || email.endsWith(".de") || email.endsWith(".it") -> Currency.POPULAR_TOURISM.find { it.code == "EUR" }
            email.endsWith(".uk") || email.endsWith(".co.uk") -> Currency.POPULAR_TOURISM.find { it.code == "GBP" }
            email.endsWith(".jp") -> Currency.POPULAR_TOURISM.find { it.code == "JPY" }
            email.endsWith(".ca") -> Currency.POPULAR_TOURISM.find { it.code == "CAD" }
            email.endsWith(".au") -> Currency.POPULAR_TOURISM.find { it.code == "AUD" }
            else -> null
        }
        return found ?: Currency.POPULAR_TOURISM.firstOrNull() ?: Currency("USD", "$", "US Dollar", "🇺🇸")
    }

    private fun setupForgotPassword() {
        binding.forgotPassword.setOnClickListener {
            showForgotPasswordDialog()
        }
    }

    private fun showForgotPasswordDialog() {
        val builder = AlertDialog.Builder(this)
        builder.setTitle("Recuperar contraseña")

        val input = android.widget.EditText(this).apply {
            hint = "Correo electrónico"
            inputType = android.text.InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS
        }

        val container = android.widget.FrameLayout(this)
        val params = android.widget.FrameLayout.LayoutParams(
            android.view.ViewGroup.LayoutParams.MATCH_PARENT,
            android.view.ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply {
            leftMargin = (40 * resources.displayMetrics.density).toInt()
            rightMargin = (40 * resources.displayMetrics.density).toInt()
        }
        input.layoutParams = params
        container.addView(input)

        builder.setView(container)

        builder.setPositiveButton("Enviar") { _, _ ->
            val email = input.text.toString().trim()
            if (email.isNotEmpty()) {
                auth.sendPasswordResetEmail(email)
                    .addOnSuccessListener {
                        Toast.makeText(this, "✉️ Correo enviado", Toast.LENGTH_LONG).show()
                        safeFireTrigger(TRIGGER_SUCCESS)
                    }
                    .addOnFailureListener { e ->
                        Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
                        safeFireTrigger(TRIGGER_FAIL)
                    }
            }
        }

        builder.setNegativeButton("Cancelar", null)
        builder.show()
    }

    private fun setupRegisterLink() {
        binding.registerLink.setOnClickListener {
            startActivity(Intent(this, RegisterActivity::class.java))
            finish()
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }
    }

    private fun animateEntry() {
        binding.loginCard.alpha = 0f
        binding.loginCard.translationY = 100f

        binding.loginCard.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(800)
            .setInterpolator(AnticipateOvershootInterpolator())
            .start()
    }

    private fun setupInteractions() {
        binding.usernameInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                val length = s?.length ?: 0
                val lookValue = (length * 5f).coerceIn(0f, 100f)
                safeSetBoolean(INPUT_CHECK, true)
                safeSetNumber(INPUT_LOOK, lookValue)
            }
            override fun afterTextChanged(s: Editable?) {}
        })

        binding.passwordInput.setOnFocusChangeListener { _, hasFocus ->
            if (!isProcessing) {
                safeSetBoolean(INPUT_HANDS_UP, hasFocus)
                if (hasFocus) safeSetBoolean(INPUT_CHECK, false)
            }
        }

        binding.usernameInput.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus && !isProcessing) {
                safeSetBoolean(INPUT_HANDS_UP, false)
                safeSetBoolean(INPUT_CHECK, true)
            }
        }
    }

    private fun handleError(errorMessage: String) {
        isProcessing = false

        try {
            binding.loginAnimation.reset()
        } catch (e: Exception) {
            Log.e(TAG, "Error al resetear: ${e.message}")
        }

        safeSetBoolean(INPUT_HANDS_UP, false)
        safeSetBoolean(INPUT_CHECK, false)
        safeSetNumber(INPUT_LOOK, 0f)

        handler.postDelayed({
            safeFireTrigger(TRIGGER_FAIL)
        }, 100)

        ObjectAnimator.ofFloat(binding.loginCard, "translationX",
            0f, -25f, 25f, -25f, 25f, -15f, 15f, -10f, 10f, 0f).apply {
            duration = 600
            start()
        }

        binding.loginButton.backgroundTintList = android.content.res.ColorStateList.valueOf(
            android.graphics.Color.parseColor("#F44336")
        )

        Toast.makeText(this, "❌ $errorMessage", Toast.LENGTH_LONG).show()

        handler.postDelayed({
            binding.loginButton.backgroundTintList = null
            binding.loginButton.isEnabled = true
        }, 1500)
    }

    private fun showError(message: String) {
        isProcessing = false

        try {
            binding.loginAnimation.reset()
        } catch (e: Exception) {
            Log.e(TAG, "Error al resetear: ${e.message}")
        }

        safeSetBoolean(INPUT_HANDS_UP, false)
        safeSetBoolean(INPUT_CHECK, false)
        safeSetNumber(INPUT_LOOK, 0f)

        handler.postDelayed({
            safeFireTrigger(TRIGGER_FAIL)
        }, 100)

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

        ObjectAnimator.ofFloat(binding.loginCard, "translationX",
            0f, -15f, 15f, -10f, 10f, 0f).apply {
            duration = 400
            start()
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.loginButton.windowToken, 0)
    }

    private fun safeSetBoolean(inputName: String, value: Boolean) {
        try {
            binding.loginAnimation.setBooleanState(STATE_MACHINE_NAME, inputName, value)
        } catch (e: Exception) {
            Log.e(TAG, "Error setBooleanState('$inputName'): ${e.message}")
        }
    }

    private fun safeSetNumber(inputName: String, value: Float) {
        try {
            binding.loginAnimation.setNumberState(STATE_MACHINE_NAME, inputName, value)
        } catch (e: Exception) {
            Log.e(TAG, "Error setNumberState('$inputName'): ${e.message}")
        }
    }

    private fun safeFireTrigger(triggerName: String) {
        try {
            Log.d(TAG, "🔥 Disparando trigger: $triggerName")
            binding.loginAnimation.fireState(STATE_MACHINE_NAME, triggerName)
        } catch (e: Exception) {
            Log.e(TAG, "❌ Error fireState('$triggerName'): ${e.message}")
        }
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacksAndMessages(null)
    }

    // 🔥 INTEGRADO: Función para leer el JSON masivo desde assets e insertarlo en Firestore de forma automática
    private fun importarDatosDesdeJSON(context: Context) {
        val db = FirebaseFirestore.getInstance()
        try {
            val jsonString = context.assets.open("datos_turismo.json").bufferedReader().use { it.readText() }
            val rootObject = JSONObject(jsonString)
            val colecciones = listOf("lugares_turisticos", "hoteles", "restaurantes")

            for (coleccionNombre in colecciones) {
                if (!rootObject.has(coleccionNombre)) continue

                val jsonArray = rootObject.getJSONArray(coleccionNombre)
                Log.d("FIRESTORE_UPLOAD", "Subiendo colección: $coleccionNombre (${jsonArray.length()} elementos)")

                for (i in 0 until jsonArray.length()) {
                    val item = jsonArray.getJSONObject(i)
                    val idDocumento = item.getString("id")

                    val datosMap = mutableMapOf<String, Any>()
                    val keys = item.keys()
                    while (keys.hasNext()) {
                        val key = keys.next()
                        if (key != "id") {
                            datosMap[key] = item.get(key)
                        }
                    }

                    db.collection(coleccionNombre)
                        .document(idDocumento)
                        .set(datosMap)
                        .addOnSuccessListener {
                            Log.d("FIRESTORE_UPLOAD", "Éxito: $idDocumento subido a $coleccionNombre")
                        }
                        .addOnFailureListener { e ->
                            Log.e("FIRESTORE_UPLOAD", "Error subiendo $idDocumento: ${e.message}")
                        }
                }
            }
        } catch (e: IOException) {
            Log.e("FIRESTORE_UPLOAD", "Error leyendo el archivo JSON: ${e.message}")
        }
    }
}