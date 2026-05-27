package com.yourcompany.guimax

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.cardview.widget.CardView
import androidx.viewpager2.widget.ViewPager2
import com.yourcompany.guimax.data.model.OnboardingPage
import com.yourcompany.guimax.databinding.ActivityOnboardingBinding

class OnboardingActivity : AppCompatActivity() {

    private lateinit var binding: ActivityOnboardingBinding
    private lateinit var adapter: OnboardingAdapter

    private val pages = listOf(
        OnboardingPage(
            imageRes = R.drawable.imagen_ia, // Tu imagen de IA/cerebro
            title = "Explora con\nInteligencia",
            description = "Rutas personalizadas con IA que se adaptan a tu estilo de viaje, presupuesto y preferencias únicas.",
            showChips = true
        ),
        OnboardingPage(
            imageRes = R.drawable.ic_lock_reset, // Tu imagen de escudo
            title = "Guías certificados y\nsoporte experto",
            description = "Tu seguridad es nuestra prioridad. Contamos con una red de profesionales validados y asistencia permanente durante toda tu expedición.",
            showBadge = true,
            showSecurityInfo = true
        ),
        OnboardingPage(
            imageRes = R.drawable.ic_email_purple, // Tu imagen de presupuesto
            title = "Tu Presupuesto,\nTu Aventura",
            description = "Controla tus gastos y ahorra en cada aventura. Presupuestos inteligentes que se ajustan a tu bolsillo en tiempo real."
        )
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityOnboardingBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupViewPager()
        setupButtons()
        updateUI(0)
    }

    private fun setupViewPager() {
        adapter = OnboardingAdapter(pages)
        binding.viewPager.adapter = adapter

        binding.viewPager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                updateUI(position)
            }
        })
    }

    private fun setupButtons() {
        // Botón Skip - saltar onboarding
        binding.btnSkip.setOnClickListener {
            finishOnboarding()
        }

        // Botón Siguiente / Comenzar
        binding.btnNext.setOnClickListener {
            val currentItem = binding.viewPager.currentItem
            if (currentItem < pages.size - 1) {
                // Ir a siguiente página
                binding.viewPager.setCurrentItem(currentItem + 1, true)
            } else {
                // Última página - comenzar aventura
                finishOnboarding()
            }
        }
    }

    private fun updateUI(position: Int) {
        val page = pages[position]

        // Actualizar indicadores
        updateIndicators(position)

        // Actualizar texto del botón
        binding.btnNext.text = if (position == pages.size - 1) {
            "COMENZAR AVENTURA"
        } else {
            "Siguiente →"
        }

        // Mostrar/ocultar chips (solo página 1)
        binding.layoutChips.visibility = if (page.showChips) View.VISIBLE else View.GONE

        // Mostrar/ocultar info de seguridad (solo página 2)
        binding.layoutInfoSeguridad.visibility = if (page.showSecurityInfo) View.VISIBLE else View.GONE
    }

    private fun updateIndicators(position: Int) {
        val indicators = listOf(binding.indicator1, binding.indicator2, binding.indicator3)

        indicators.forEachIndexed { index, view ->
            if (index == position) {
                view.setBackgroundResource(R.drawable.indicator_active)
                view.layoutParams.width = resources.getDimensionPixelSize(R.dimen.indicator_active_width)
            } else {
                view.setBackgroundResource(R.drawable.indicator_inactive)
                view.layoutParams.width = resources.getDimensionPixelSize(R.dimen.indicator_inactive_width)
            }
            view.requestLayout()
        }
    }

    private fun finishOnboarding() {
        // Guardar que ya vio el onboarding
        val prefs = getSharedPreferences("PuriqPrefs", Context.MODE_PRIVATE)
        prefs.edit().putBoolean("onboarding_completed", true).apply()

        // Ir a MainActivity
        startActivity(Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        })
        finish()
    }

    // Adapter interno
    inner class OnboardingAdapter(
        private val pages: List<OnboardingPage>
    ) : androidx.recyclerview.widget.RecyclerView.Adapter<OnboardingAdapter.PageViewHolder>() {

        inner class PageViewHolder(itemView: View) : androidx.recyclerview.widget.RecyclerView.ViewHolder(itemView) {
            val ivOnboarding: ImageView = itemView.findViewById(R.id.ivOnboarding)
            val tvTitle: TextView = itemView.findViewById(R.id.tvTitle)
            val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)
            val cardBadge: CardView = itemView.findViewById(R.id.cardBadge)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): PageViewHolder {
            val view = LayoutInflater.from(parent.context)
                .inflate(R.layout.item_onboarding_page, parent, false)
            return PageViewHolder(view)
        }

        override fun onBindViewHolder(holder: PageViewHolder, position: Int) {
            val page = pages[position]

            holder.ivOnboarding.setImageResource(page.imageRes)
            holder.tvTitle.text = page.title
            holder.tvDescription.text = page.description
            holder.cardBadge.visibility = if (page.showBadge) View.VISIBLE else View.GONE
        }

        override fun getItemCount() = pages.size
    }
}