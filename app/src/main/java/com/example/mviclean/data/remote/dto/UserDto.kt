package com.example.mviclean.data.remote.dto

import com.example.mviclean.domain.model.User

/**
 * Wire format from JSONPlaceholder. Lives in data/ so the domain never sees JSON shape.
 * Moshi reads this via reflection (moshi-kotlin + KotlinJsonAdapterFactory) — no
 * annotation processor needed.
 */
data class UserDto(
    val id: Int,
    val name: String,
    val email: String,
    val company: CompanyDto,
) {
    fun toDomain(): User = User(
        id = id,
        name = name,
        email = email,
        company = company.name,
    )
}

data class CompanyDto(val name: String)
