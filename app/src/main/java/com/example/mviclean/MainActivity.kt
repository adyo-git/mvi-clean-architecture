package com.example.mviclean

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.mviclean.presentation.users.UsersScreen
import com.example.mviclean.ui.theme.MviCleanTheme

/**
 * This file started as the stock Empty Activity template. The only delta from
 * the template: setContent { } now hosts UsersScreen instead of the Greeting
 * sample, and the Greeting composable + its @Preview have been removed.
 *
 * MviCleanTheme itself is the template's EmptyActivityTheme — only the name
 * was changed when the package was renamed.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MviCleanTheme {
                UsersScreen()
            }
        }
    }
}
