package com.smaran.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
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
        setContent {
            SmaranTheme {
                SmaranApp(viewModel = viewModel)
            }
        }
    }
}
