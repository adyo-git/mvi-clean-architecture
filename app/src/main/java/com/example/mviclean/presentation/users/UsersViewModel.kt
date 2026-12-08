package com.example.mviclean.presentation.users

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.mviclean.ServiceLocator
import com.example.mviclean.domain.usecase.GetUsersUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * The reducer. One [handle] entrypoint takes an Intent and mutates [state].
 * UI never calls the use case directly — it only sends Intents.
 *
 * The companion [Factory] is how Compose's viewModel() finds the GetUsersUseCase
 * without Hilt in the picture.
 */
class UsersViewModel(
    private val getUsers: GetUsersUseCase,
) : ViewModel() {

    private val _state = MutableStateFlow(UsersState())
    val state: StateFlow<UsersState> = _state.asStateFlow()

    init { handle(UsersIntent.Load) }

    fun handle(intent: UsersIntent) {
        when (intent) {
            UsersIntent.Load -> load()
        }
    }

    private fun load() {
        _state.update { it.copy(isLoading = true, error = null) }
        viewModelScope.launch {
            runCatching { getUsers() }
                .onSuccess { users ->
                    _state.update { it.copy(isLoading = false, users = users) }
                }
                .onFailure { t ->
                    _state.update { it.copy(isLoading = false, error = t.message ?: "Unknown error") }
                }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                UsersViewModel(ServiceLocator.getUsersUseCase)
            }
        }
    }
}
