package com.example.mviclean.domain.usecase

import com.example.mviclean.domain.model.User
import com.example.mviclean.domain.repository.UserRepository

/**
 * One use case = one business action. Invoked as a function (operator invoke).
 * VMs depend on use cases, not repositories directly — that keeps VMs free of
 * cross-cutting logic (ordering, filtering, combining sources) that lives here.
 */
class GetUsersUseCase(
    private val repository: UserRepository,
) {
    suspend operator fun invoke(): List<User> =
        repository.getUsers().sortedBy { it.name }
}
