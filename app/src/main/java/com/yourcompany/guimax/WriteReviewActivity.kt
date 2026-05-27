package com.yourcompany.guimax

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.View
import android.widget.ImageView
import android.widget.RatingBar
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.bumptech.glide.Glide
import com.cloudinary.android.MediaManager
import com.cloudinary.android.callback.ErrorInfo
import com.cloudinary.android.callback.UploadCallback
import com.google.android.material.button.MaterialButton
import com.google.android.material.textfield.TextInputEditText
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.yourcompany.guimax.data.model.Review
import java.text.SimpleDateFormat
import java.util.*

class WriteReviewActivity : AppCompatActivity() {

    private lateinit var etComment: TextInputEditText
    private lateinit var ratingBar: RatingBar
    private lateinit var btnSubmit: MaterialButton
    private lateinit var btnSelectImage: MaterialButton
    private lateinit var btnRemoveImage: MaterialButton
    private lateinit var ivReviewPreview: ImageView
    private lateinit var tvTarget: TextView

    private var targetId: String = "app"
    private var targetName: String = "La aplicación"
    private var targetType: String = "app"
    private var selectedImageUri: Uri? = null

    private val DB_URL = "https://prueba-3a785-default-rtdb.firebaseio.com"

    private val selectImageLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            selectedImageUri = result.data?.data
            ivReviewPreview.visibility = View.VISIBLE
            btnRemoveImage.visibility = View.VISIBLE

            Glide.with(this)
                .load(selectedImageUri)
                .centerCrop()
                .into(ivReviewPreview)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_write_review)

        // Obtener datos de la intención
        targetId = intent.getStringExtra("target_id") ?: "app"
        targetName = intent.getStringExtra("target_name") ?: "La aplicación"
        targetType = intent.getStringExtra("target_type") ?: "app"

        // Inicializar vistas
        etComment = findViewById(R.id.etComment)
        ratingBar = findViewById(R.id.ratingBar)
        btnSubmit = findViewById(R.id.btnSubmitReview)
        btnSelectImage = findViewById(R.id.btnSelectImage)
        btnRemoveImage = findViewById(R.id.btnRemoveImage)
        ivReviewPreview = findViewById(R.id.ivReviewPreview)
        tvTarget = findViewById(R.id.tvReviewTarget)

        tvTarget.text = "Calificando: $targetName"

        // Configurar listeners
        setupListeners()
        setupRatingBarListener()
    }

    private fun setupListeners() {
        btnSelectImage.setOnClickListener {
            val intent = Intent(Intent.ACTION_PICK)
            intent.type = "image/*"
            selectImageLauncher.launch(intent)
        }

        btnRemoveImage.setOnClickListener {
            selectedImageUri = null
            ivReviewPreview.visibility = View.GONE
            btnRemoveImage.visibility = View.GONE
            ivReviewPreview.setImageDrawable(null)
            Toast.makeText(this, "Imagen eliminada", Toast.LENGTH_SHORT).show()
        }

        btnSubmit.setOnClickListener {
            submitReview()
        }
    }

    private fun setupRatingBarListener() {
        ratingBar.setOnRatingBarChangeListener { _, rating, _ ->
            if (rating > 0) {
                when (rating.toInt()) {
                    1 -> Toast.makeText(this, "Muy malo", Toast.LENGTH_SHORT).show()
                    2 -> Toast.makeText(this, "Malo", Toast.LENGTH_SHORT).show()
                    3 -> Toast.makeText(this, "Normal", Toast.LENGTH_SHORT).show()
                    4 -> Toast.makeText(this, "Bueno", Toast.LENGTH_SHORT).show()
                    5 -> Toast.makeText(this, "Excelente", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    private fun submitReview() {
        val comment = etComment.text.toString().trim()
        val rating = ratingBar.rating

        // Validaciones
        when {
            rating == 0f -> {
                Toast.makeText(this, "⭐ Por favor, selecciona una puntuación", Toast.LENGTH_SHORT).show()
                return
            }
            comment.isEmpty() -> {
                Toast.makeText(this, "📝 Escribe tu experiencia", Toast.LENGTH_SHORT).show()
                etComment.requestFocus()
                return
            }
            comment.length < 10 -> {
                Toast.makeText(this, "📝 Cuéntanos más detalles (mínimo 10 caracteres)", Toast.LENGTH_LONG).show()
                etComment.requestFocus()
                return
            }
            comment.length > 500 -> {
                Toast.makeText(this, "📝 La reseña no puede exceder 500 caracteres", Toast.LENGTH_SHORT).show()
                return
            }
        }

        val user = FirebaseAuth.getInstance().currentUser
        if (user == null) {
            showLoginDialog()
            return
        }

        // Deshabilitar botón durante el envío
        btnSubmit.isEnabled = false
        btnSubmit.text = "Publicando..."

        // Obtener nombre personalizado
        val sharedPref = getSharedPreferences("PURIQPrefs", MODE_PRIVATE)
        val customUserName = sharedPref.getString("user_display_name", null)
        val finalUserName = customUserName ?: user.displayName ?: "Explorador PURIQ"
        val finalUserAvatar = user.photoUrl?.toString() ?: ""

        if (selectedImageUri != null) {
            uploadImageToCloudinary(selectedImageUri!!) { imageUrl ->
                saveReviewToFirebase(
                    user.uid,
                    finalUserName,
                    finalUserAvatar,
                    rating,
                    comment,
                    imageUrl
                )
            }
        } else {
            saveReviewToFirebase(
                user.uid,
                finalUserName,
                finalUserAvatar,
                rating,
                comment,
                ""
            )
        }
    }

    private fun showLoginDialog() {
        AlertDialog.Builder(this)
            .setTitle("Inicio de sesión requerido")
            .setMessage("Para publicar una reseña, necesitas iniciar sesión. ¿Deseas hacerlo ahora?")
            .setPositiveButton("Iniciar sesión") { _, _ ->
                startActivity(Intent(this, LoginActivity::class.java))
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun uploadImageToCloudinary(uri: Uri, onSuccess: (String) -> Unit) {
        Toast.makeText(this, "📤 Subiendo imagen a Cloudinary...", Toast.LENGTH_SHORT).show()

        try {
            MediaManager.get().upload(uri)
                .option("upload_preset", "puriq_upload") // ASEGÚRATE QUE SEA 'UNSIGNED' EN CLOUDINARY
                .option("folder", "puriq_reviews")
                .option("unsigned", true)
                .callback(object : UploadCallback {
                    override fun onStart(requestId: String) {
                        Log.d("WriteReview", "🚀 Upload iniciado: $requestId")
                    }

                    override fun onProgress(requestId: String, bytes: Long, totalBytes: Long) {
                        val progress = if (totalBytes > 0) (bytes * 100 / totalBytes).toInt() else 0
                        runOnUiThread {
                            btnSubmit.text = "Subiendo imagen: $progress%"
                        }
                    }

                    override fun onSuccess(requestId: String, resultData: Map<*, *>) {
                        val imageUrl = resultData["secure_url"] as String
                        Log.d("WriteReview", "✅ Upload exitoso: $imageUrl")
                        runOnUiThread {
                            onSuccess(imageUrl)
                        }
                    }

                    override fun onError(requestId: String, error: ErrorInfo) {
                        Log.e("WriteReview", "❌ Error Cloudinary: ${error.description} (Código: ${error.code})")
                        runOnUiThread {
                            // Si falla la imagen, permitimos publicar sin ella para no frustrar al usuario
                            Toast.makeText(
                                this@WriteReviewActivity,
                                "⚠️ Error en imagen: ${error.description}. Publicando solo texto...",
                                Toast.LENGTH_LONG
                            ).show()

                            val user = FirebaseAuth.getInstance().currentUser ?: return@runOnUiThread
                            saveReviewToFirebase(
                                user.uid,
                                getFinalUserName(user),
                                user.photoUrl?.toString() ?: "",
                                ratingBar.rating,
                                etComment.text.toString().trim(),
                                ""
                            )
                        }
                    }

                    override fun onReschedule(requestId: String, error: ErrorInfo) {
                        Log.d("WriteReview", "🕒 Upload reprogramado")
                    }
                }).dispatch()
        } catch (e: Exception) {
            Log.e("WriteReview", "🚨 Excepción crítica en upload", e)
            runOnUiThread {
                btnSubmit.isEnabled = true
                btnSubmit.text = "Publicar Reseña"
                Toast.makeText(this, "Error al iniciar subida: ${e.message}", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun getFinalUserName(user: com.google.firebase.auth.FirebaseUser): String {
        val sharedPref = getSharedPreferences("PURIQPrefs", MODE_PRIVATE)
        return sharedPref.getString("user_display_name", null) ?: user.displayName ?: "Explorador PURIQ"
    }

    private fun saveReviewToFirebase(
        userId: String,
        userName: String,
        userAvatar: String,
        rating: Float,
        comment: String,
        imageUrl: String
    ) {
        Log.d("WriteReview", "💾 Guardando en Firebase...")
        val database = FirebaseDatabase.getInstance(DB_URL).getReference("reviews")
        val reviewId = database.push().key ?: UUID.randomUUID().toString()

        val sdf = SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())
        val currentDateTime = sdf.format(Date())

        val review = Review(
            id = reviewId,
            userId = userId,
            userName = userName,
            userAvatar = userAvatar,
            rating = rating,
            comment = comment,
            date = currentDateTime,
            location = targetName,
            targetType = targetType,
            imageUrl = imageUrl,
            helpfulCount = 0,
            reportCount = 0
        )

        database.child(reviewId).setValue(review)
            .addOnSuccessListener {
                Log.d("WriteReview", "🎉 Reseña guardada correctamente")
                Toast.makeText(this, "🎉 ¡Reseña publicada con éxito!", Toast.LENGTH_LONG).show()
                setResult(Activity.RESULT_OK)
                finish()
            }
            .addOnFailureListener { e ->
                Log.e("WriteReview", "❌ Error Firebase: ${e.message}")
                btnSubmit.isEnabled = true
                btnSubmit.text = "Publicar Reseña"
                Toast.makeText(this, "❌ Error al conectar con la base de datos", Toast.LENGTH_LONG).show()
            }
    }
}