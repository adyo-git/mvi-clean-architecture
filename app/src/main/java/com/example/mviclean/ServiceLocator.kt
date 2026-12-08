package com.example.mviclean

import com.example.mviclean.data.remote.UserApi
import com.example.mviclean.data.repository.UserRepositoryImpl
import com.example.mviclean.domain.repository.UserRepository
import com.example.mviclean.domain.usecase.GetUsersUseCase
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory

/**
 * Hand-rolled dependency graph. This is what Hilt was buying us — a single place
 * that knows how to build and cache the app's singletons.
 *
 * Trade-off: no scoping, no per-screen graphs, no test-replacement affordances.
 * For an app this size that's fine; grow it and swap to Hilt or Koin.
 */
object ServiceLocator {

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    private val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl("https://jsonplaceholder.typicode.com/")
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
    }

    private val userApi: UserApi by lazy { retrofit.create(UserApi::class.java) }

    private val userRepository: UserRepository by lazy { UserRepositoryImpl(userApi) }

    val getUsersUseCase: GetUsersUseCase by lazy { GetUsersUseCase(userRepository) }
}
