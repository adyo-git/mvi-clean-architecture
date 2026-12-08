package com.example.mviclean.domain.repository

import com.example.mviclean.domain.model.User

/**
 * Abstraction the domain layer owns. The data layer implements it.
 * Keeps the domain independent of Retrofit, Room, or any other framework.
 */
interface UserRepository {
    suspend fun getUsers(): List<User>
}
