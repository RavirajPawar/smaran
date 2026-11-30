package com.smaran.app.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class SmaranTab(
    val label: String,
    val title: String,
    val icon: ImageVector,
) {
    TODO(
        label = "Todo",
        title = "Smaran — Todo",
        icon = Icons.AutoMirrored.Filled.FormatListBulleted,
    ),
    PLANNED(
        label = "Planned",
        title = "Smaran — Planned",
        icon = Icons.Default.CalendarMonth,
    ),
    DONE(
        label = "Done",
        title = "Smaran — Done",
        icon = Icons.Default.CheckCircle,
    ),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SmaranApp(
    viewModel: TaskViewModel,
    modifier: Modifier = Modifier,
) {
    var selectedTab by remember { mutableStateOf(SmaranTab.TODO) }
    var showAddDialog by remember { mutableStateOf(value = false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = selectedTab.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        bottomBar = {
            NavigationBar {
                SmaranTab.entries.forEach { tab ->
                    NavigationBarItem(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        icon = {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                            )
                        },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = "Capture voice note",
                )
            }
        },
    ) { innerPadding ->
        when (selectedTab) {
            SmaranTab.TODO -> TodoScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding),
            )
            SmaranTab.PLANNED -> PlannedScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding),
            )
            SmaranTab.DONE -> DoneScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    if (showAddDialog) {
        // TODO(Phase 3): Replace with OfflineSpeechManager
        var taskText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddDialog = false },
            title = { Text("Add Voice Note (Simulated)") },
            text = {
                Column {
                    Text(
                        text = "Phase 2 testing hook: enter task text below. Phase 3 will replace this with offline speech capture.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = taskText,
                        onValueChange = { taskText = it },
                        label = { Text("Task description") },
                        placeholder = { Text("e.g. Visit Aunt Rani at Wakad") },
                        singleLine = false,
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (taskText.isNotBlank()) {
                            viewModel.addTask(taskText)
                            showAddDialog = false
                        }
                    },
                    enabled = taskText.isNotBlank(),
                ) {
                    Text("Add")
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddDialog = false }) {
                    Text("Cancel")
                }
            },
        )
    }
}
