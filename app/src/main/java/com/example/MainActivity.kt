package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.authStateFlow
import com.example.core.configureAppCheck
import com.example.ui.navigation.UltronAppShell
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.theme.UltronTheme
import com.example.ui.viewmodel.UltronViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )

        setContent {
            UltronTheme {
                UltronRoot()
            }
        }
    }
}

@Composable
private fun UltronRoot() {
    var splashFinished by rememberSaveable { mutableStateOf(false) }

    if (!splashFinished) {
        SplashScreen(onFinished = { splashFinished = true })
        return
    }

    val auth = Firebase.auth
    val currentUser by auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {})
    } else {
        val uid = user.uid
        val context = LocalContext.current
        key(uid) {
            val viewModel: UltronViewModel = viewModel(
                key = uid,
                factory = UltronViewModel.provideFactory(
                    context = context,
                    userId = uid,
                    displayName = user.displayName.orEmpty().ifBlank { "Commander" },
                    email = user.email.orEmpty()
                )
            )
            UltronAppShell(viewModel = viewModel)
        }
    }
}
