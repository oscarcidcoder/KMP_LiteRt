package com.app.assistant.infrastructure.koog

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import com.app.assistant.domain.repository.InternalTaskRepository

@LLMDescription("Herramientas internas para consultar y crear tareas del equipo.")
class TaskDomainToolSet(
    private val taskRepository: InternalTaskRepository
) : ToolSet {

    @Tool
    @LLMDescription("Busca tareas internas filtradas por estado (PENDIENTE, EN_PROGRESO, COMPLETADA).")
    suspend fun listTasksByStatus(
        @LLMDescription("Estado de la tarea a buscar") status: String
    ): String {
        val tasks = taskRepository.findTasksByStatus(status.uppercase())
        if (tasks.isEmpty()) return "No hay tareas con estado $status."
        return tasks.joinToString("\n") { "- [${it.id}] ${it.title} (Asignada a: ${it.assignee})" }
    }

    @Tool
    @LLMDescription("Crea una nueva tarea interna asignada a un miembro del equipo.")
    suspend fun createInternalTask(
        @LLMDescription("Título descriptivo de la tarea") title: String,
        @LLMDescription("Nombre de la persona responsable") assignee: String
    ): String {
        val created = taskRepository.createTask(title, assignee)
        return "Tarea creada con éxito: ID ${created.id} - '${created.title}' para ${created.assignee}."
    }
}
