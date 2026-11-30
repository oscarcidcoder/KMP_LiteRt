package com.app.assistant.di

import com.app.assistant.application.lifecycle.ModelLifecycleCoordinator
import com.app.assistant.application.usecase.ObserveConversationUseCase
import com.app.assistant.application.usecase.PrepareLocalModelUseCase
import com.app.assistant.application.usecase.SendMessageUseCase
import com.app.assistant.domain.repository.ConversationRepository
import com.app.assistant.domain.repository.InternalTaskRepository
import com.app.assistant.domain.service.AssistantEnginePort
import com.app.assistant.infrastructure.koog.KoogLocalAssistantAdapter
import com.app.assistant.infrastructure.koog.TaskDomainToolSet
import com.app.assistant.infrastructure.persistence.RoomConversationRepository
import com.app.assistant.infrastructure.persistence.RoomInternalTaskRepository
import com.app.assistant.infrastructure.persistence.room.AssistantDatabase
import com.app.assistant.infrastructure.persistence.room.buildAssistantDatabase
import org.koin.core.context.startKoin
import org.koin.core.module.Module
import org.koin.dsl.KoinAppDeclaration
import org.koin.dsl.module

expect val platformAssistantModule: Module

val sharedAssistantModule = module {
    // Base de datos Room y DAOs
    single<AssistantDatabase> { buildAssistantDatabase(builder = get()) }
    single { get<AssistantDatabase>().messageDao() }
    single { get<AssistantDatabase>().internalTaskDao() }

    // Repositorios DDD respaldados por Room KMP
    single<ConversationRepository> { RoomConversationRepository(messageDao = get()) }
    single<InternalTaskRepository> { RoomInternalTaskRepository(taskDao = get()) }

    // Herramientas Koog
    factory { TaskDomainToolSet(taskRepository = get()) }

    // Motor Koog + LiteRT-LM
    single<AssistantEnginePort> {
        KoogLocalAssistantAdapter(
            runtime = get(),
            taskToolSet = get()
        )
    }

    // Coordinador de RAM y Ciclo de Vida
    single {
        ModelLifecycleCoordinator(
            runtime = get(),
            modelStorage = get()
        )
    }

    // Casos de uso
    factory { PrepareLocalModelUseCase(modelStorage = get(), lifecycleCoordinator = get()) }
    factory { ObserveConversationUseCase(conversationRepository = get()) }
    factory {
        SendMessageUseCase(
            assistantEngine = get(),
            modelStorage = get(),
            conversationRepository = get()
        )
    }
}

fun initAssistantKoin(
    uiModules: List<Module> = emptyList(),
    appDeclaration: KoinAppDeclaration = {}
) = startKoin {
    appDeclaration()
    modules(listOf(platformAssistantModule, sharedAssistantModule) + uiModules)
}
