package com.yourcompany.guimax.data.model

import androidx.annotation.DrawableRes

data class OnboardingPage(
    val imageRes: Int,
    val title: String,
    val description: String,
    val showBadge: Boolean = false,
    val showChips: Boolean = false,
    val showSecurityInfo: Boolean = false
)