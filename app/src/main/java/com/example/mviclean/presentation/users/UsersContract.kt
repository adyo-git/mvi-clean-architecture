package com.example.mviclean.presentation.users

import com.example.mviclean.domain.model.User

/**
 * The MVI contract for the Users screen.
 *
 * - [UsersIntent]: everything the user can do (a closed set of events).
 * - [UsersState]: one immutable snapshot that fully describes what to render.
 *
 * Unidirectional flow: UI emits Intent → ViewModel reduces to new State →
 * UI recomposes from State.
 */
sealed interface UsersIntent {
    data object Load : UsersIntent
}

data class UsersState(
    val isLoading: Boolean = false,
    val users: List<User> = emptyList(),
    val error: String? = null,
)
