package com.app.assistant.ui.di

import com.app.assistant.ui.chat.ChatViewModel
import com.app.assistant.ui.modelmanager.ModelSetupViewModel
import org.koin.core.module.dsl.viewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val uiAssistantModule = module {
    viewModelOf(::ModelSetupViewModel)
    viewModel { (conversationId: String) ->
        ChatViewModel(
            conversationId = conversationId,
            observeConversationUseCase = get(),
            sendMessageUseCase = get()
        )
    }
}
