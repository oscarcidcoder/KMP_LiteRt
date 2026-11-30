package com.app.assistant.ui.navigation

import androidx.navigation3.runtime.NavKey
import kotlinx.serialization.Serializable

@Serializable
sealed interface AssistantRoute : NavKey {
    @Serializable
    data object ModelSetup : AssistantRoute

    @Serializable
    data class Chat(val conversationId: String) : AssistantRoute
}
