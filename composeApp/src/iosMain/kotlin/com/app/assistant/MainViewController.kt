package com.app.assistant

import androidx.compose.ui.window.ComposeUIViewController
import com.app.assistant.ui.AssistantApp
import platform.UIKit.UIViewController

fun MainViewController(): UIViewController = ComposeUIViewController { AssistantApp() }
