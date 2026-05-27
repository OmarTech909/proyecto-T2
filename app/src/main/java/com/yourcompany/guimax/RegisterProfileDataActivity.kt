package com.yourcompany.guimax

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore

class RegisterProfileDataActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_register_profile_data)

        val toolbar = findViewById<com.google.android.material.appbar.MaterialToolbar>(R.id.toolbar)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = "Registro de Perfil"

        val rgTipo = findViewById<RadioGroup>(R.id.rgTipo)
        val layoutGuiaExtra = findViewById<LinearLayout>(R.id.layoutGuiaExtra)

        rgTipo.setOnCheckedChangeListener { _, checkedId ->
            if (checkedId == R.id.rbGuia) {
                layoutGuiaExtra.visibility = View.VISIBLE
            } else {
                layoutGuiaExtra.visibility = View.GONE
            }
        }

        loadExistingData()

        findViewById<com.google.android.material.button.MaterialButton>(R.id.btnGuardar).setOnClickListener {
            guardar()
        }
    }

    private fun loadExistingData() {
        val prefs = getSharedPreferences("profile_data_prefs", Context.MODE_PRIVATE)
        findViewById<TextInputEditText>(R.id.etNombres).setText(prefs.getString("nombres", ""))
        findViewById<TextInputEditText>(R.id.etApellidos).setText(prefs.getString("apellidos", ""))
        findViewById<TextInputEditText>(R.id.etEdad).setText(prefs.getString("edad", ""))
        findViewById<TextInputEditText>(R.id.etDepartamento).setText(prefs.getString("departamento", ""))

        // Guía extra info
        findViewById<TextInputEditText>(R.id.etTelefono).setText(prefs.getString("telefono", ""))
        findViewById<TextInputEditText>(R.id.etExperiencia).setText(prefs.getString("experiencia", ""))
        findViewById<TextInputEditText>(R.id.etEspecialidades).setText(prefs.getString("especialidades", ""))
        findViewById<TextInputEditText>(R.id.etIdiomas).setText(prefs.getString("idiomas", ""))
        findViewById<TextInputEditText>(R.id.etBiografia).setText(prefs.getString("biografia", ""))

        val tipo = prefs.getString("tipo", "")
        if (tipo == "Guia" || tipo == "guia") {
            findViewById<RadioButton>(R.id.rbGuia).isChecked = true
            findViewById<LinearLayout>(R.id.layoutGuiaExtra).visibility = View.VISIBLE
        } else {
            findViewById<RadioButton>(R.id.rbExplorador).isChecked = true
            findViewById<LinearLayout>(R.id.layoutGuiaExtra).visibility = View.GONE
        }
    }

    private fun guardar() {
        val nombres = findViewById<TextInputEditText>(R.id.etNombres).text?.toString()?.trim() ?: ""
        val apellidos = findViewById<TextInputEditText>(R.id.etApellidos).text?.toString()?.trim() ?: ""
        val edad = findViewById<TextInputEditText>(R.id.etEdad).text?.toString()?.trim() ?: ""
        val departamento = findViewById<TextInputEditText>(R.id.etDepartamento).text?.toString()?.trim() ?: ""

        if (nombres.isEmpty() || apellidos.isEmpty() || edad.isEmpty() || departamento.isEmpty()) {
            Toast.makeText(this, "Completa todos los campos básicos", Toast.LENGTH_SHORT).show()
            return
        }

        val rbExplorador = findViewById<RadioButton>(R.id.rbExplorador)
        val tipo = if (rbExplorador.isChecked) "explorador" else "Guia"

        val prefs = getSharedPreferences("profile_data_prefs", Context.MODE_PRIVATE)
        val editor = prefs.edit()
            .putString("nombres", nombres)
            .putString("apellidos", apellidos)
            .putString("edad", edad)
            .putString("departamento", departamento)
            .putString("tipo", tipo)

        val updateData = mutableMapOf<String, Any>(
            "nombres" to nombres,
            "apellidos" to apellidos,
            "edad" to edad,
            "departamento" to departamento,
            "tipo" to tipo
        )

        if (tipo == "guia") {
            val telefono = findViewById<TextInputEditText>(R.id.etTelefono).text?.toString()?.trim() ?: ""
            val experiencia = findViewById<TextInputEditText>(R.id.etExperiencia).text?.toString()?.trim() ?: ""
            val especialidades = findViewById<TextInputEditText>(R.id.etEspecialidades).text?.toString()?.trim() ?: ""
            val idiomas = findViewById<TextInputEditText>(R.id.etIdiomas).text?.toString()?.trim() ?: ""
            val biografia = findViewById<TextInputEditText>(R.id.etBiografia).text?.toString()?.trim() ?: ""

            editor.putString("telefono", telefono)
                .putString("experiencia", experiencia)
                .putString("especialidades", especialidades)
                .putString("idiomas", idiomas)
                .putString("biografia", biografia)

            updateData["telefono"] = telefono
            updateData["experiencia"] = experiencia
            updateData["especialidades"] = especialidades
            updateData["idiomas"] = idiomas
            updateData["biografia"] = biografia
        }

        editor.apply()

        // Sync with Firestore if user is logged in
        val userId = FirebaseAuth.getInstance().currentUser?.uid
        if (userId != null) {
            FirebaseFirestore.getInstance().collection("users").document(userId)
                .update(updateData)
                .addOnSuccessListener {
                    Toast.makeText(this, "Perfil sincronizado con la nube", Toast.LENGTH_SHORT).show()
                }
        }

        Toast.makeText(this, "Perfil guardado localmente", Toast.LENGTH_SHORT).show()

        if (intent.getBooleanExtra("is_first_registration", false)) {
            startActivity(Intent(this, MainActivity::class.java))
        }
        finish()
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
