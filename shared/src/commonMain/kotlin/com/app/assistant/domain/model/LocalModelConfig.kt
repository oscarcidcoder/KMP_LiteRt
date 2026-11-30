package com.app.assistant.domain.model

data class LocalModelConfig(
    val modelName: String = "gemma-4-E4B-it.litertlm",
    val maxTokens: Int = 2048,
    val temperature: Float = 0.7f
)
