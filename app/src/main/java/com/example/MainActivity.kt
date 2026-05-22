package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.ViewModelProvider
import com.example.data.AppDatabase
import com.example.data.ShortcutRepository
import com.example.ui.screens.*
import com.example.ui.theme.MyApplicationTheme
import com.example.viewmodel.QuickFlowViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Core repositories initialization
        val database = AppDatabase.getDatabase(applicationContext)
        val repository = ShortcutRepository(database.shortcutDao())
        val factory = QuickFlowViewModel.Factory(application, repository)
        val viewModel = ViewModelProvider(this, factory)[QuickFlowViewModel::class.java]

        setContent {
            MyApplicationTheme {
                var currentScreen by remember { mutableStateOf("main_scaffold") }

                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AnimatedContent(
                        targetState = currentScreen,
                        transitionSpec = {
                            fadeIn() togetherWith fadeOut()
                        },
                        label = "screen_navigation"
                    ) { screen ->
                        when (screen) {
                            "main_scaffold" -> {
                                MainScaffold(
                                    viewModel = viewModel,
                                    onNavigateToEditor = { shortcut ->
                                        viewModel.initEditor(shortcut)
                                        currentScreen = "editor"
                                    }
                                )
                            }
                            "editor" -> {
                                ShortcutEditorScreen(
                                    viewModel = viewModel,
                                    onBack = {
                                        currentScreen = "main_scaffold"
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun MainScaffold(
    viewModel: QuickFlowViewModel,
    onNavigateToEditor: (com.example.data.Shortcut?) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: 我的捷徑, 1: 自動化觸發, 2: 推薦探索

    Scaffold(
        bottomBar = {
            NavigationBar(
                modifier = Modifier.testTag("app_bottom_navigation")
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 0) Icons.Default.Widgets else Icons.Outlined.Widgets,
                            contentDescription = "My Shortcuts"
                        )
                    },
                    label = { Text("我的捷徑") },
                    modifier = Modifier.testTag("tab_home")
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 1) Icons.Default.Autorenew else Icons.Outlined.Autorenew,
                            contentDescription = "Automations"
                        )
                    },
                    label = { Text("自動化") },
                    modifier = Modifier.testTag("tab_automation")
                )

                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = {
                        Icon(
                            imageVector = if (selectedTab == 2) Icons.Default.Explore else Icons.Outlined.Explore,
                            contentDescription = "Explore Gallery"
                        )
                    },
                    label = { Text("探索") },
                    modifier = Modifier.testTag("tab_gallery")
                )
            }
        }
    ) { innerPadding ->
        when (selectedTab) {
            0 -> MyShortcutsScreen(
                viewModel = viewModel,
                onNavigateToEditor = onNavigateToEditor,
                modifier = Modifier.padding(innerPadding)
            )
            1 -> AutomationScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
            2 -> GalleryScreen(
                viewModel = viewModel,
                modifier = Modifier.padding(innerPadding)
            )
        }
    }
}
