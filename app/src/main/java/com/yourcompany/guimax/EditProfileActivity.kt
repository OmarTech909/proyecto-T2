package com.yourcompany.guimax

import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.UserProfileChangeRequest
import com.google.firebase.database.FirebaseDatabase
import de.hdodenhof.circleimageview.CircleImageView

class EditProfileActivity : AppCompatActivity() {

    private lateinit var auth: FirebaseAuth

    private var selectedImageUri: Uri? = null
    private var currentPhotoUrl: String? = null
    private var isUploading = false

    private val DB_URL =
        "https://prueba-3a785-default-rtdb.firebaseio.com"

    private val pickImageLauncher =
        registerForActivityResult(
            ActivityResultContracts.GetContent()
        ) { uri ->

            if (uri != null) {

                selectedImageUri = uri

                findViewById<CircleImageView>(
                    R.id.ivEditAvatar
                ).setImageURI(uri)

                Toast.makeText(
                    this,
                    "Imagen seleccionada. Guarda los cambios para subirla.",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContentView(R.layout.activity_edit_profile)

        auth = FirebaseAuth.getInstance()

        setupToolbar()

        loadUserData()

        setupListeners()
    }

    private fun setupToolbar() {

        val toolbar =
            findViewById<com.google.android.material.appbar.MaterialToolbar>(
                R.id.toolbar
            )

        setSupportActionBar(toolbar)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        supportActionBar?.title = "Editar Perfil"
    }

    private fun setupListeners() {

        findViewById<CircleImageView>(
            R.id.ivEditAvatar
        ).setOnClickListener {

            if (!isUploading) {

                pickImageLauncher.launch("image/*")

            } else {

                Toast.makeText(
                    this,
                    "Espera a que termine la subida actual",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        findViewById<MaterialButton>(
            R.id.btnSaveProfile
        ).setOnClickListener {

            if (!isUploading) {

                saveProfile()

            } else {

                Toast.makeText(
                    this,
                    "Subiendo imagen, por favor espera...",
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    private fun loadUserData() {

        val user = auth.currentUser ?: return

        findViewById<TextInputEditText>(
            R.id.etEditName
        ).setText(user.displayName ?: "")

        findViewById<TextInputEditText>(
            R.id.etEditEmail
        ).setText(user.email ?: "")

        currentPhotoUrl = user.photoUrl?.toString()

        if (!currentPhotoUrl.isNullOrEmpty()) {

            Glide.with(this)
                .load(currentPhotoUrl)
                .placeholder(R.drawable.avatar_placeholder)
                .error(R.drawable.avatar_placeholder)
                .into(findViewById(R.id.ivEditAvatar))
        }

        FirebaseDatabase.getInstance(DB_URL)
            .getReference("users")
            .child(user.uid)
            .child("name")
            .get()
            .addOnSuccessListener { snapshot ->

                val name =
                    snapshot.getValue(String::class.java)

                if (!name.isNullOrBlank()) {

                    findViewById<TextInputEditText>(
                        R.id.etEditName
                    ).setText(name)
                }
            }
            .addOnFailureListener { e ->

                Log.e(
                    "EditProfile",
                    "Error loading name: ${e.message}"
                )
            }
    }

    private fun saveProfile() {

        val name =
            findViewById<TextInputEditText>(
                R.id.etEditName
            ).text?.toString()?.trim() ?: ""

        when {

            name.isEmpty() -> {

                Toast.makeText(
                    this,
                    "El nombre no puede estar vacío",
                    Toast.LENGTH_SHORT
                ).show()

                return
            }

            name.length < 3 -> {

                Toast.makeText(
                    this,
                    "El nombre debe tener al menos 3 caracteres",
                    Toast.LENGTH_SHORT
                ).show()

                return
            }
        }

        val btnSave =
            findViewById<MaterialButton>(
                R.id.btnSaveProfile
            )

        btnSave.isEnabled = false

        btnSave.text = "Guardando..."

        if (selectedImageUri != null) {

            uploadPhotoToCloudinary(
                name,
                btnSave
            )

        } else {

            updateProfileData(
                name,
                currentPhotoUrl,
                btnSave
            )
        }
    }

    private fun uploadPhotoToCloudinary(
        name: String,
        btnSave: MaterialButton
    ) {

        val user = auth.currentUser ?: return

        val imageUri = selectedImageUri ?: return

        isUploading = true

        Toast.makeText(
            this,
            "📤 Subiendo foto de perfil...",
            Toast.LENGTH_LONG
        ).show()

        try {

            MediaManager.get().upload(imageUri)

                // PRESET UNSIGNED
                .option(
                    "upload_preset",
                    "puriq_upload"
                )

                // MUY IMPORTANTE
                .option(
                    "unsigned",
                    true
                )

                .option(
                    "folder",
                    "profiles"
                )

                .option(
                    "public_id",
                    "profile_${user.uid}_${System.currentTimeMillis()}"
                )

                .callback(object : UploadCallback {

                    override fun onStart(
                        requestId: String?
                    ) {

                        Log.d(
                            "EditProfile",
                            "Upload iniciado: $requestId"
                        )

                        runOnUiThread {

                            btnSave.text =
                                "Subiendo foto..."
                        }
                    }

                    override fun onProgress(
                        requestId: String?,
                        bytes: Long,
                        totalBytes: Long
                    ) {

                        val progress =
                            (bytes * 100 / totalBytes).toInt()

                        runOnUiThread {

                            btnSave.text =
                                "Subiendo foto: $progress%"
                        }

                        Log.d(
                            "EditProfile",
                            "Progreso: $progress%"
                        )
                    }

                    override fun onSuccess(
                        requestId: String?,
                        resultData: Map<*, *>?
                    ) {

                        val imageUrl =
                            resultData?.get("secure_url")
                                    as? String ?: ""

                        Log.d(
                            "EditProfile",
                            "Upload exitoso: $imageUrl"
                        )

                        runOnUiThread {

                            isUploading = false

                            Toast.makeText(
                                this@EditProfileActivity,
                                "✅ Foto subida correctamente",
                                Toast.LENGTH_SHORT
                            ).show()

                            updateProfileData(
                                name,
                                imageUrl,
                                btnSave
                            )
                        }
                    }

                    override fun onError(
                        requestId: String?,
                        error: ErrorInfo?
                    ) {

                        Log.e(
                            "EditProfile",
                            "Error en upload: ${error?.description}"
                        )

                        runOnUiThread {

                            isUploading = false

                            btnSave.isEnabled = true

                            btnSave.text =
                                "Guardar Cambios"

                            Toast.makeText(
                                this@EditProfileActivity,
                                "❌ Error al subir foto: ${error?.description}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                    }

                    override fun onReschedule(
                        requestId: String?,
                        error: ErrorInfo?
                    ) {

                        Log.d(
                            "EditProfile",
                            "Upload reprogramado: $requestId"
                        )
                    }
                })

                .dispatch()

        } catch (e: Exception) {

            Log.e(
                "EditProfile",
                "Excepción en upload",
                e
            )

            isUploading = false

            btnSave.isEnabled = true

            btnSave.text = "Guardar Cambios"

            Toast.makeText(
                this,
                "❌ Error al subir foto",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    private fun updateProfileData(
        name: String,
        photoUrl: String?,
        btnSave: MaterialButton
    ) {

        val user = auth.currentUser ?: return

        val profileUpdates =
            UserProfileChangeRequest.Builder()

                .setDisplayName(name)

                .apply {

                    if (!photoUrl.isNullOrEmpty()) {

                        setPhotoUri(
                            Uri.parse(photoUrl)
                        )
                    }
                }

                .build()

        user.updateProfile(profileUpdates)

            .addOnSuccessListener {

                Log.d(
                    "EditProfile",
                    "Auth profile updated"
                )

                val updates =
                    mutableMapOf<String, Any>(

                        "name" to name,

                        "updatedAt" to
                                System.currentTimeMillis()
                    )

                if (!photoUrl.isNullOrEmpty()) {

                    updates["photoUrl"] =
                        photoUrl

                    currentPhotoUrl =
                        photoUrl
                }

                FirebaseDatabase.getInstance(DB_URL)
                    .getReference("users")
                    .child(user.uid)
                    .updateChildren(updates)

                    .addOnSuccessListener {

                        btnSave.isEnabled = true

                        btnSave.text =
                            "Guardar Cambios"

                        Toast.makeText(
                            this,
                            "✅ Perfil actualizado correctamente",
                            Toast.LENGTH_LONG
                        ).show()

                        if (!photoUrl.isNullOrEmpty()) {

                            Glide.with(this)
                                .load(photoUrl)
                                .placeholder(
                                    R.drawable.avatar_placeholder
                                )
                                .error(
                                    R.drawable.avatar_placeholder
                                )
                                .into(
                                    findViewById(
                                        R.id.ivEditAvatar
                                    )
                                )
                        }

                        finish()
                    }

                    .addOnFailureListener { e ->

                        btnSave.isEnabled = true

                        btnSave.text =
                            "Guardar Cambios"

                        Log.e(
                            "EditProfile",
                            "Error DB: ${e.message}"
                        )

                        Toast.makeText(
                            this,
                            "⚠️ Error en base de datos: ${e.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }
            }

            .addOnFailureListener { e ->

                btnSave.isEnabled = true

                btnSave.text =
                    "Guardar Cambios"

                Log.e(
                    "EditProfile",
                    "Error Auth: ${e.message}"
                )

                Toast.makeText(
                    this,
                    "❌ Error al actualizar: ${e.message}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    override fun onSupportNavigateUp(): Boolean {

        finish()

        return true
    }
}