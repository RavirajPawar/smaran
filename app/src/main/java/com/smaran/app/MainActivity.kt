package com.smaran.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.google.firebase.auth.FirebaseAuth
import com.smaran.app.ui.LoginScreen
import com.smaran.app.ui.SmaranApp
import com.smaran.app.ui.TaskViewModel
import com.smaran.app.ui.TaskViewModelFactory
import com.smaran.app.ui.theme.SmaranTheme

class MainActivity : ComponentActivity() {

    private val viewModel: TaskViewModel by viewModels {
        val app = application as SmaranApplication
        TaskViewModelFactory(app.repository, app.reminderScheduler)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as SmaranApplication
        setContent {
            SmaranTheme {
                val currentUser by app.currentUser.collectAsStateWithLifecycle()
                if (currentUser == null) {
                    LoginScreen()
                } else {
                    SmaranApp(
                        viewModel = viewModel,
                        onSignOut = { FirebaseAuth.getInstance().signOut() },
                    )
                }
            }
        }
    }
}
