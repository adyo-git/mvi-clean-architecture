package com.example.mviclean.data.remote

import com.example.mviclean.data.remote.dto.UserDto
import retrofit2.http.GET

/**
 * Retrofit service for https://jsonplaceholder.typicode.com/users — free, no auth.
 */
interface UserApi {
    @GET("users")
    suspend fun getUsers(): List<UserDto>
}
