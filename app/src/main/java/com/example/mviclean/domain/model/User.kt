package com.example.mviclean.domain.model

/**
 * Domain model. Pure Kotlin — knows nothing about JSON, Retrofit, or Android.
 * This is what the rest of the app (use cases, VMs, UI) depends on.
 */
data class User(
    val id: Int,
    val name: String,
    val email: String,
    val company: String,
)
