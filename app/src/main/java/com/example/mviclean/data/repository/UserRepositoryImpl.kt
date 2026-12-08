package com.example.mviclean.data.repository

import com.example.mviclean.data.remote.UserApi
import com.example.mviclean.domain.model.User
import com.example.mviclean.domain.repository.UserRepository

/**
 * Concrete repository: fetches DTOs then maps to the domain model.
 * Instantiated by ServiceLocator.
 */
class UserRepositoryImpl(
    private val api: UserApi,
) : UserRepository {
    override suspend fun getUsers(): List<User> =
        api.getUsers().map { it.toDomain() }
}
