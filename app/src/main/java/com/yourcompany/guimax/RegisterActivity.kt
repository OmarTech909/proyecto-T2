package com.yourcompany.guimax

import android.animation.ObjectAnimator
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.LayoutInflater
import android.view.inputmethod.InputMethodManager
import android.view.animation.AnticipateOvershootInterpolator
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.yourcompany.guimax.data.model.Currency
import com.yourcompany.guimax.databinding.ActivityRegisterBinding
import android.util.Log

class RegisterActivity : AppCompatActivity() {

    private lateinit var binding: ActivityRegisterBinding
    private lateinit var auth: FirebaseAuth
    private val handler = Handler(Looper.getMainLooper())
    private val TAG = "RegisterRive"

    private var selectedCurrency: Currency = Currency.POPULAR_TOURISM[0]

    companion object {
        const val STATE_MACHINE_NAME = "State Machine 1"
        const val TRIGGER_CORRECT = "Correct"
        const val TRIGGER_INCORRECT = "Incorrect"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityRegisterBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()

        animateEntry()
        setupCurrencySelector()
        setupRegisterButton()
        setupLoginLink()
    }

    private fun setupCurrencySelector() {
        binding.currencyButton.setOnClickListener {
            showCurrencyPickerDialog()
        }
        updateCurrencyButtonText()
    }

    private fun showCurrencyPickerDialog() {
        val dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_currency_picker, null)
        val radioGroup = dialogView.findViewById<RadioGroup>(R.id.currency_radio_group)

        Currency.POPULAR_TOURISM.forEachIndexed { index, currency ->
            val radioButton = RadioButton(this).apply {
                id = index
                text = "${currency.flagEmoji} ${currency.code} - ${currency.name} (${currency.symbol})"
                textSize = 16f
                setPadding(16, 16, 16, 16)
                if (currency.code == selectedCurrency.code) {
                    isChecked = true
                }
            }
            radioGroup.addView(radioButton)
        }

        val dialog = AlertDialog.Builder(this)
            .setTitle("Selecciona tu moneda")
            .setView(dialogView)
            .setPositiveButton("Confirmar") { _, _ ->
                val selectedId = radioGroup.checkedRadioButtonId
                if (selectedId >= 0) {
                    selectedCurrency = Currency.POPULAR_TOURISM[selectedId]
                    updateCurrencyButtonText()
                    safeFireTrigger(TRIGGER_CORRECT)
                }
            }
            .setNegativeButton("Cancelar", null)
            .create()

        dialog.show()
    }

    private fun updateCurrencyButtonText() {
        binding.currencyText.text = "${selectedCurrency.flagEmoji} ${selectedCurrency.code} ${selectedCurrency.symbol} - Cambiar"
    }

    private fun setupRegisterButton() {
        binding.registerButton.setOnClickListener {
            val name = binding.nameInput.text.toString().trim()
            val email = binding.emailInput.text.toString().trim()
            val password = binding.passwordInput.text.toString().trim()
            val confirmPassword = binding.confirmPasswordInput.text.toString().trim()

            when {
                name.isEmpty() || email.isEmpty() || password.isEmpty() -> {
                    showError("Completa todos los campos")
                    return@setOnClickListener
                }
                password.length < 6 -> {
                    showError("La contraseña debe tener al menos 6 caracteres")
                    return@setOnClickListener
                }
                password != confirmPassword -> {
                    showError("Las contraseñas no coinciden")
                    return@setOnClickListener
                }
                !android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches() -> {
                    showError("Ingresa un correo válido")
                    return@setOnClickListener
                }
            }

            hideKeyboard()
            binding.registerButton.isEnabled = false
            binding.registerButton.text = "Creando cuenta..."

            auth.createUserWithEmailAndPassword(email, password)
                .addOnCompleteListener(this) { task ->
                    if (task.isSuccessful) {
                        saveUserDataToDatabase(name, email, selectedCurrency)
                    } else {
                        handleError(task.exception?.message ?: "Error desconocido")
                    }
                }
        }
    }

    private fun saveUserDataToDatabase(name: String, email: String, currency: Currency) {
        val userId = auth.currentUser?.uid ?: return

        // Set displayName in Auth profile so ProfileActivity can read it immediately
        auth.currentUser?.updateProfile(
            com.google.firebase.auth.UserProfileChangeRequest.Builder()
                .setDisplayName(name)
                .build()
        )

        val db = FirebaseFirestore.getInstance()
        val userRef = db.collection("users").document(userId)

        val userData = hashMapOf(
            "name" to name,
            "email" to email,
            "currencyCode" to currency.code,
            "currencySymbol" to currency.symbol,
            "currencyName" to currency.name,
            "createdAt" to System.currentTimeMillis(),
            "emailVerified" to false
        )

        userRef.set(userData)
            .addOnSuccessListener {
                Log.d(TAG, "Datos de usuario guardados en Firestore: $currency")
                handleSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error guardando datos en Firestore: ${e.message}")
                // Procedemos de todos modos para no bloquear al usuario si el registro en Auth fue exitoso
                handleSuccess()
            }
    }

    private fun setupLoginLink() {
        binding.loginLink.setOnClickListener {
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
            overridePendingTransition(R.anim.slide_in_left, R.anim.slide_out_right)
        }
    }

    private fun animateEntry() {
        binding.registerCard.alpha = 0f
        binding.registerCard.translationY = 100f

        binding.registerCard.animate()
            .alpha(1f)
            .translationY(0f)
            .setDuration(800)
            .setInterpolator(AnticipateOvershootInterpolator())
            .start()
    }

    private fun handleSuccess() {
        getSharedPreferences("budget_prefs", MODE_PRIVATE).edit().clear().apply()
        getSharedPreferences("trip_prefs", MODE_PRIVATE).edit().clear().apply()
        getSharedPreferences("profile_data_prefs", MODE_PRIVATE).edit().clear().apply()
        safeFireTrigger(TRIGGER_CORRECT)
        auth.currentUser?.sendEmailVerification()

        binding.registerButton.text = "¡Cuenta creada!"
        binding.registerButton.backgroundTintList = android.content.res.ColorStateList.valueOf(
            android.graphics.Color.parseColor("#4CAF50")
        )

        Toast.makeText(this, "✅ Cuenta creada. Verifica tu correo.", Toast.LENGTH_LONG).show()

        handler.postDelayed({
            val intent = Intent(this, RegisterProfileDataActivity::class.java).apply {
                putExtra("is_first_registration", true)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
            }
            startActivity(intent)
            finish()
            overridePendingTransition(R.anim.slide_in_right, R.anim.slide_out_left)
        }, 2000)
    }

    private fun handleError(errorMessage: String) {
        safeFireTrigger(TRIGGER_INCORRECT)

        ObjectAnimator.ofFloat(binding.registerCard, "translationX",
            0f, -25f, 25f, -25f, 25f, -15f, 15f, -10f, 10f, 0f).apply {
            duration = 600
            start()
        }

        binding.registerButton.isEnabled = true
        binding.registerButton.text = "Crear Cuenta"
        binding.registerButton.backgroundTintList = android.content.res.ColorStateList.valueOf(
            android.graphics.Color.parseColor("#F44336")
        )

        Toast.makeText(this, "❌ Error: $errorMessage", Toast.LENGTH_LONG).show()

        handler.postDelayed({
            binding.registerButton.backgroundTintList = null
        }, 1500)
    }

    private fun showError(message: String) {
        safeFireTrigger(TRIGGER_INCORRECT)
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

        ObjectAnimator.ofFloat(binding.registerCard, "translationX",
            0f, -15f, 15f, -10f, 10f, 0f).apply {
            duration = 400
            start()
        }
    }

    private fun safeFireTrigger(triggerName: String) {
        try {
            Log.d(TAG, "Disparando trigger: $triggerName")
            binding.registerAnimation.controller.fireState(STATE_MACHINE_NAME, triggerName)
        } catch (e: Exception) {
            Log.e(TAG, "Error al disparar '$triggerName': ${e.message}")
        }
    }

    private fun hideKeyboard() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        currentFocus?.let {
            imm.hideSoftInputFromWindow(it.windowToken, 0)
        }
        binding.passwordInput.clearFocus()
        binding.confirmPasswordInput.clearFocus()
        binding.nameInput.clearFocus()
        binding.emailInput.clearFocus()
    }

    override fun onPause() {
        super.onPause()
        handler.removeCallbacksAndMessages(null)
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacksAndMessages(null)
    }
}