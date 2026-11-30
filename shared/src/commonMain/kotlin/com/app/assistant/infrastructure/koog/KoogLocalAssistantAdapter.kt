package com.app.assistant.infrastructure.koog

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.agent.singleRunStrategy
import ai.koog.agents.core.tools.ToolDescriptor
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.reflect.asTools
import ai.koog.prompt.Prompt
import ai.koog.prompt.dsl.ModerationResult
import ai.koog.prompt.executor.clients.LLMClient
import ai.koog.prompt.executor.llms.MultiLLMPromptExecutor
import ai.koog.prompt.llm.LLMCapability
import ai.koog.prompt.llm.LLMProvider
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.message.Message
import ai.koog.prompt.message.ResponseMetaInfo
import ai.koog.prompt.streaming.StreamFrame
import com.app.assistant.domain.service.AssistantEnginePort
import com.app.assistant.infrastructure.litert.LiteRtRuntimePort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterIsInstance
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList

class LiteRtGemmaClient(
    private val runtime: LiteRtRuntimePort
) : LLMClient() {

    override fun llmProvider(): LLMProvider = LLMProvider.Google

    override suspend fun execute(
        prompt: Prompt,
        model: LLModel,
        tools: List<ToolDescriptor>
    ): Message.Assistant {
        val fullText = executeStreaming(prompt, model, tools)
            .filterIsInstance<StreamFrame.TextDelta>()
            .toList()
            .joinToString("") { it.text }
        return Message.Assistant(content = fullText, metaInfo = ResponseMetaInfo.Empty)
    }

    override fun executeStreaming(
        prompt: Prompt,
        model: LLModel,
        tools: List<ToolDescriptor>
    ): Flow<StreamFrame> = flow {
        val gemmaPrompt = formatToGemma4Template(prompt)
        runtime.generateStream(gemmaPrompt).collect { token ->
            emit(StreamFrame.TextDelta(token))
        }
        emit(StreamFrame.End(finishReason = "stop"))
    }

    override suspend fun moderate(
        prompt: Prompt,
        model: LLModel
    ): ModerationResult = ModerationResult(isHarmful = false, categories = emptyMap())

    private fun formatToGemma4Template(prompt: Prompt): String = buildString {
        prompt.messages.forEach { msg ->
            when (msg) {
                is Message.System -> append("<start_of_turn>system\n${msg.textContent()}<end_of_turn>\n")
                is Message.User -> append("<start_of_turn>user\n${msg.textContent()}<end_of_turn>\n")
                is Message.Assistant -> append("<start_of_turn>model\n${msg.textContent()}<end_of_turn>\n")
                else -> {}
            }
        }
        append("<start_of_turn>model\n")
    }
}

class KoogLocalAssistantAdapter(
    runtime: LiteRtRuntimePort,
    taskToolSet: TaskDomainToolSet
) : AssistantEnginePort {

    private val gemma4Model = LLModel(
        provider = LLMProvider.Google,
        id = "gemma-4-E4B-it",
        capabilities = listOf(LLMCapability.Completion, LLMCapability.Tools),
        contextLength = 8192
    )

    private val toolRegistry = ToolRegistry {
        tools(taskToolSet.asTools())
    }

    private val agent = AIAgent.builder()
        .promptExecutor(MultiLLMPromptExecutor(LiteRtGemmaClient(runtime)))
        .llmModel(gemma4Model)
        .systemPrompt("Eres un asistente interno offline. Responde de forma breve y usa tus herramientas cuando te pidan datos de tareas.")
        .toolRegistry(toolRegistry)
        .graphStrategy(singleRunStrategy())
        .build()

    override fun askStream(conversationId: String, prompt: String): Flow<String> = flow {
        val result = agent.run(prompt)
        emit(result)
    }

    override suspend fun resetSession(conversationId: String) {
        // Reinicia el contexto de sesión del agente si es necesario
    }
}
