# Arquitectura Completa KMP: Asistente Virtual Offline (Koog + LiteRT-LM + Gemma 4B)

Este documento reúne todo el código fuente completo, organizado por capas y módulos siguiendo **DDD (Domain-Driven Design)** y **SOLID**, listo para integrar en un proyecto Kotlin Multiplatform para **Android** e **iOS**.

---

## Índice de Módulos y Archivos

1. **Configuración Gradle y Manifiesto** (`gradle/libs.versions.toml`, `shared/build.gradle.kts`, `composeApp/build.gradle.kts`, `AndroidManifest.xml`)
2. **Capa de Dominio (`shared/commonMain/domain`)** (`Message.kt`, `LocalModelConfig.kt`, `AssistantEnginePort.kt`, `ConversationRepository.kt`, `InternalTaskRepository.kt`)
3. **Capa de Aplicación (`shared/commonMain/application`)** (`ModelLifecycleCoordinator.kt`, `PrepareLocalModelUseCase.kt`, `SendMessageUseCase.kt`, `ObserveConversationUseCase.kt`)
4. **Capa de Infraestructura: LiteRT-LM & Almacenamiento (`shared`)** (`LiteRtRuntimePort.kt`, `BaseOkioModelStorage.kt`, `AndroidLiteRtEngine.kt`, `AndroidModelStorage.kt`, `IosLiteRtEngine.kt`, `IosModelStorage.kt`, `LiteRtSwiftBridge.swift`)
5. **Capa de Infraestructura: Persistencia Room KMP (`shared`)** (`Entities.kt`, `AssistantDaos.kt`, `AssistantDatabase.kt`, `DatabaseBuilder.android.kt`, `DatabaseBuilder.ios.kt`, `RoomRepositories.kt`)
6. **Capa de Infraestructura: Orquestación Koog (`shared/commonMain/infrastructure/koog`)** (`TaskDomainToolSet.kt`, `KoogLocalAssistantAdapter.kt`)
7. **Inyección de Dependencias con Koin (`shared` y `composeApp`)** (`AssistantModules.kt`, `PlatformAssistantModule.android.kt`, `PlatformAssistantModule.ios.kt`, `UiModule.kt`, `MainApplication.kt`, `iOSApp.swift`)
8. **Capa de Presentación: Compose Multiplatform + Navigation 3 (`composeApp/commonMain`)** (`AssistantRoute.kt`, `ModelSetupViewModel.kt`, `ChatViewModel.kt`, `AssistantApp.kt`)

---

## 1. Configuración Gradle y Manifiesto

### `gradle/libs.versions.toml`
```toml
[versions]
kotlin = "2.2.20"
agp = "8.9.1"
ksp = "2.2.20-2.0.2"
koog = "1.3.0"
litertlm = "0.19.1"
coroutines = "1.10.2"
serialization = "1.8.1"
ktor = "3.3.3"
koin = "4.1.0"
androidx-lifecycle = "2.9.0"
okio = "3.10.2"
compose-multiplatform = "1.10.0"
navigation3 = "1.0.0"
room = "2.7.1"
sqlite = "2.5.1"

[libraries]
# Koog (Orquestación de Agentes en commonMain)
koog-agents = { module = "ai.koog:koog-agents", version.ref = "koog" }

# LiteRT-LM (Motor local en Android)
litertlm-android = { module = "com.google.ai.edge.litertlm:litertlm-android", version.ref = "litertlm" }

# Core KMP & Red & Archivos
kotlinx-coroutines-core = { module = "org.jetbrains.kotlinx:kotlinx-coroutines-core", version.ref = "coroutines" }
kotlinx-serialization-json = { module = "org.jetbrains.kotlinx:kotlinx-serialization-json", version.ref = "serialization" }
ktor-client-core = { module = "io.ktor:ktor-client-core", version.ref = "ktor" }
ktor-client-okhttp = { module = "io.ktor:ktor-client-okhttp", version.ref = "ktor" }
ktor-client-darwin = { module = "io.ktor:ktor-client-darwin", version.ref = "ktor" }
okio = { module = "com.squareup.okio:okio", version.ref = "okio" }

# Koin DI
koin-core = { module = "io.insert-koin:koin-core", version.ref = "koin" }
koin-android = { module = "io.insert-koin:koin-android", version.ref = "koin" }
koin-compose = { module = "io.insert-koin:koin-compose", version.ref = "koin" }
koin-compose-viewmodel = { module = "io.insert-koin:koin-compose-viewmodel", version.ref = "koin" }

# Lifecycle & Navigation 3
androidx-lifecycle-process = { module = "androidx.lifecycle:lifecycle-process", version.ref = "androidx-lifecycle" }
lifecycle-viewmodel-compose = { module = "org.jetbrains.androidx.lifecycle:lifecycle-viewmodel-compose", version.ref = "androidx-lifecycle" }
lifecycle-runtime-compose = { module = "org.jetbrains.androidx.lifecycle:lifecycle-runtime-compose", version.ref = "androidx-lifecycle" }
navigation3-ui = { module = "org.jetbrains.androidx.navigation3:navigation3-ui", version.ref = "navigation3" }

# Room KMP
androidx-room-runtime = { module = "androidx.room:room-runtime", version.ref = "room" }
androidx-room-compiler = { module = "androidx.room:room-compiler", version.ref = "room" }
androidx-sqlite-bundled = { module = "androidx.sqlite:sqlite-bundled", version.ref = "sqlite" }

[plugins]
kotlinMultiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
androidLibrary = { id = "com.android.library", version.ref = "agp" }
kotlinSerialization = { id = "org.jetbrains.kotlin.plugin.serialization", version.ref = "kotlin" }
ksp = { id = "com.google.devtools.ksp", version.ref = "ksp" }
androidx-room = { id = "androidx.room", version.ref = "room" }
```

### `shared/build.gradle.kts`
```kotlin
plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.androidx.room)
}

kotlin {
    androidTarget {
        compilations.all {
            kotlinOptions { jvmTarget = "17" }
        }
    }

    listOf(iosArm64(), iosSimulatorArm64()).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "SharedAssistant"
            isStatic = true
        }
    }

    sourceSets {
        commonMain.dependencies {
            implementation(libs.koog.agents)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.ktor.client.core)
            implementation(libs.okio)
            implementation(libs.koin.core)
            implementation(libs.androidx.room.runtime)
            implementation(libs.androidx.sqlite.bundled)
        }
        androidMain.dependencies {
            implementation(libs.litertlm.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.koin.android)
            implementation(libs.androidx.lifecycle.process)
        }
        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
        }
    }
}

dependencies {
    add("kspAndroid", libs.androidx.room.compiler)
    add("kspIosArm64", libs.androidx.room.compiler)
    add("kspIosSimulatorArm64", libs.androidx.room.compiler)
}

room {
    schemaDirectory("$projectDir/schemas")
}

android {
    namespace = "com.app.assistant.shared"
    compileSdk = 35
    defaultConfig {
        minSdk = 24
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
```

### `composeApp/build.gradle.kts`
```kotlin
sourceSets {
    commonMain.dependencies {
        implementation(project(":shared"))
        implementation(compose.runtime)
        implementation(compose.foundation)
        implementation(compose.material3)
        implementation(compose.ui)
        implementation(libs.navigation3.ui)
        implementation(libs.lifecycle.viewmodel.compose)
        implementation(libs.lifecycle.runtime.compose)
        implementation(libs.koin.compose)
        implementation(libs.koin.compose.viewmodel)
    }
}
```

### `composeApp/src/androidMain/AndroidManifest.xml`
```xml
<uses-permission android:name="android.permission.INTERNET" />

<application ...>
    <!-- Habilita backend GPU / OpenCL para Gemma 4B en LiteRT-LM -->
    <uses-native-library android:name="libvndksupport.so" android:required="false" />
    <uses-native-library android:name="libOpenCL.so" android:required="false" />
</application>
```

---

## 2. Capa de Dominio (`shared/src/commonMain/kotlin/com/app/assistant/domain`)

### `domain/model/Message.kt`
```kotlin
package com.app.assistant.domain.model

data class Message(
    val id: String,
    val content: String,
    val role: Role,
    val timestamp: Long
) {
    enum class Role { USER, ASSISTANT, SYSTEM }
}
```

### `domain/model/LocalModelConfig.kt`
```kotlin
package com.app.assistant.domain.model

data class LocalModelConfig(
    val modelName: String = "gemma-4-E4B-it.litertlm",
    val maxTokens: Int = 2048,
    val temperature: Float = 0.7f
)
```

### `domain/service/AssistantEnginePort.kt`
```kotlin
package com.app.assistant.domain.service

import kotlinx.coroutines.flow.Flow

interface AssistantEnginePort {
    fun askStream(conversationId: String, prompt: String): Flow<String>
    suspend fun resetSession(conversationId: String)
}
```

### `domain/repository/ConversationRepository.kt`
```kotlin
package com.app.assistant.domain.repository

import com.app.assistant.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface ConversationRepository {
    fun observeMessages(conversationId: String): Flow<List<Message>>
    suspend fun saveMessage(conversationId: String, message: Message)
    suspend fun clearConversation(conversationId: String)
}
```

### `domain/repository/InternalTaskRepository.kt`
```kotlin
package com.app.assistant.domain.repository

data class InternalTask(
    val id: String,
    val title: String,
    val status: String,
    val assignee: String
)

interface InternalTaskRepository {
    suspend fun findTasksByStatus(status: String): List<InternalTask>
    suspend fun createTask(title: String, assignee: String): InternalTask
}
```

---

## 3. Capa de Aplicación (`shared/src/commonMain/kotlin/com/app/assistant/application`)

### `application/lifecycle/ModelLifecycleCoordinator.kt`
```kotlin
package com.app.assistant.application.lifecycle

import com.app.assistant.infrastructure.litert.LiteRtRuntimePort
import com.app.assistant.infrastructure.litert.ModelStoragePort
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

class ModelLifecycleCoordinator(
    private val runtime: LiteRtRuntimePort,
    private val modelStorage: ModelStoragePort
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val mutex = Mutex()
    private var isLoaded = false

    fun onAppForeground() {
        scope.launch {
            mutex.withLock {
                if (isLoaded) return@withLock
                val path = modelStorage.getLocalModelPath() ?: return@withLock
                if (modelStorage.isModelReady()) {
                    runtime.initialize(modelPath = path, useGpu = true)
                    isLoaded = true
                }
            }
        }
    }

    fun onAppBackground() {
        scope.launch {
            mutex.withLock {
                if (!isLoaded) return@withLock
                runtime.release()
                isLoaded = false
            }
        }
    }
}
```

### `application/usecase/PrepareLocalModelUseCase.kt`
```kotlin
package com.app.assistant.application.usecase

import com.app.assistant.application.lifecycle.ModelLifecycleCoordinator
import com.app.assistant.infrastructure.litert.ModelStoragePort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion

class PrepareLocalModelUseCase(
    private val modelStorage: ModelStoragePort,
    private val lifecycleCoordinator: ModelLifecycleCoordinator
) {
    operator fun invoke(downloadUrl: String, expectedSha256: String): Flow<Float> = flow {
        if (modelStorage.isModelReady()) {
            lifecycleCoordinator.onAppForeground()
            emit(1.0f)
            return@flow
        }

        modelStorage.downloadModel(downloadUrl, expectedSha256)
            .onCompletion { error ->
                if (error == null) {
                    lifecycleCoordinator.onAppForeground()
                }
            }
            .collect { progress ->
                emit(progress)
            }
    }
}
```

### `application/usecase/SendMessageUseCase.kt`
```kotlin
package com.app.assistant.application.usecase

import com.app.assistant.domain.model.Message
import com.app.assistant.domain.repository.ConversationRepository
import com.app.assistant.domain.service.AssistantEnginePort
import com.app.assistant.infrastructure.litert.ModelStoragePort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class SendMessageUseCase(
    private val assistantEngine: AssistantEnginePort,
    private val modelStorage: ModelStoragePort,
    private val conversationRepository: ConversationRepository
) {
    @OptIn(ExperimentalUuidApi::class, ExperimentalTime::class)
    operator fun invoke(conversationId: String, userText: String): Flow<String> = flow {
        require(modelStorage.isModelReady()) { "El modelo Gemma 4B no está descargado." }

        val userMessage = Message(
            id = Uuid.random().toString(),
            content = userText,
            role = Message.Role.USER,
            timestamp = Clock.System.now().toEpochMilliseconds()
        )
        conversationRepository.saveMessage(conversationId, userMessage)

        val responseBuffer = StringBuilder()
        assistantEngine.askStream(conversationId, userText).collect { token ->
            responseBuffer.append(token)
            emit(token)
        }

        val assistantMessage = Message(
            id = Uuid.random().toString(),
            content = responseBuffer.toString(),
            role = Message.Role.ASSISTANT,
            timestamp = Clock.System.now().toEpochMilliseconds()
        )
        conversationRepository.saveMessage(conversationId, assistantMessage)
    }
}
```

### `application/usecase/ObserveConversationUseCase.kt`
```kotlin
package com.app.assistant.application.usecase

import com.app.assistant.domain.model.Message
import com.app.assistant.domain.repository.ConversationRepository
import kotlinx.coroutines.flow.Flow

class ObserveConversationUseCase(
    private val conversationRepository: ConversationRepository
) {
    operator fun invoke(conversationId: String): Flow<List<Message>> {
        return conversationRepository.observeMessages(conversationId)
    }
}
```

---

## 4. Capa de Infraestructura: LiteRT-LM y Almacenamiento

### `commonMain/infrastructure/litert/LiteRtRuntimePort.kt`
```kotlin
package com.app.assistant.infrastructure.litert

import kotlinx.coroutines.flow.Flow

interface ModelStoragePort {
    suspend fun getLocalModelPath(): String?
    suspend fun isModelReady(): Boolean
    fun downloadModel(url: String, expectedSha256: String): Flow<Float>
}

interface LiteRtRuntimePort {
    suspend fun initialize(modelPath: String, useGpu: Boolean = true)
    fun generateStream(prompt: String): Flow<String>
    suspend fun cancelGeneration()
    suspend fun release()
}
```

### `commonMain/infrastructure/persistence/BaseOkioModelStorage.kt`
```kotlin
package com.app.assistant.infrastructure.persistence

import com.app.assistant.infrastructure.litert.ModelStoragePort
import io.ktor.client.HttpClient
import io.ktor.client.request.prepareGet
import io.ktor.client.statement.bodyAsChannel
import io.ktor.http.contentLength
import io.ktor.utils.io.readAvailable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okio.FileSystem
import okio.HashingSink
import okio.Path
import okio.SYSTEM
import okio.buffer

abstract class BaseOkioModelStorage(
    private val httpClient: HttpClient,
    private val fileName: String = "gemma-4-E4B-it.litertlm"
) : ModelStoragePort {

    protected abstract fun getBaseDirectory(): Path

    private val fileSystem = FileSystem.SYSTEM
    private val finalFilePath: Path get() = getBaseDirectory() / fileName
    private val tempFilePath: Path get() = getBaseDirectory() / "$fileName.tmp"

    override suspend fun getLocalModelPath(): String? = withContext(Dispatchers.IO) {
        if (fileSystem.exists(finalFilePath)) finalFilePath.toString() else null
    }

    override suspend fun isModelReady(): Boolean = withContext(Dispatchers.IO) {
        val metadata = fileSystem.metadataOrNull(finalFilePath)
        metadata != null && (metadata.size ?: 0L) > 0L
    }

    override fun downloadModel(url: String, expectedSha256: String): Flow<Float> = flow {
        val baseDir = getBaseDirectory()
        if (!fileSystem.exists(baseDir)) {
            fileSystem.createDirectories(baseDir)
        }

        if (fileSystem.exists(tempFilePath)) {
            fileSystem.delete(tempFilePath)
        }

        emit(0.0f)

        httpClient.prepareGet(url).execute { response ->
            val totalBytes = response.contentLength() ?: -1L
            val channel = response.bodyAsChannel()
            val buffer = ByteArray(64 * 1024)

            val rawSink = fileSystem.sink(tempFilePath)
            val hashingSink = HashingSink.sha256(rawSink)

            var downloadedBytes = 0L
            var lastEmittedProgress = 0f

            try {
                hashingSink.buffer().use { bufferedSink ->
                    while (!channel.isClosedForRead) {
                        val bytesRead = channel.readAvailable(buffer, 0, buffer.size)
                        if (bytesRead == -1) break
                        if (bytesRead > 0) {
                            bufferedSink.write(buffer, 0, bytesRead)
                            downloadedBytes += bytesRead

                            if (totalBytes > 0) {
                                val progress = (downloadedBytes.toFloat() / totalBytes).coerceIn(0f, 0.99f)
                                if (progress - lastEmittedProgress >= 0.01f) {
                                    lastEmittedProgress = progress
                                    emit(progress)
                                }
                            }
                        }
                    }
                    bufferedSink.flush()
                }

                val actualSha256 = hashingSink.hash.hex()
                if (!actualSha256.equals(expectedSha256.trim(), ignoreCase = true)) {
                    fileSystem.delete(tempFilePath)
                    throw SecurityException(
                        "Integridad comprometida. SHA-256 esperado: $expectedSha256, obtenido: $actualSha256"
                    )
                }

                if (fileSystem.exists(finalFilePath)) {
                    fileSystem.delete(finalFilePath)
                }
                fileSystem.atomicMove(tempFilePath, finalFilePath)

                emit(1.0f)
            } catch (e: Exception) {
                if (fileSystem.exists(tempFilePath)) {
                    fileSystem.delete(tempFilePath)
                }
                throw e
            }
        }
    }.flowOn(Dispatchers.IO)
}
```

### `androidMain/infrastructure/litert/AndroidLiteRtEngine.kt`
```kotlin
package com.app.assistant.infrastructure.litert

import com.google.ai.edge.litertlm.*
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

class AndroidLiteRtEngine : LiteRtRuntimePort {

    private val singleThreadDispatcher = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
    private var engine: Engine? = null
    private var conversation: Conversation? = null

    override suspend fun initialize(modelPath: String, useGpu: Boolean) = withContext(singleThreadDispatcher) {
        releaseInternal()
        val backend = if (useGpu) Backend.GPU() else Backend.CPU()
        val config = EngineConfig(
            modelPath = modelPath,
            backend = backend,
            maxNumTokens = 2048
        )
        engine = Engine(config).apply { initialize() }
        conversation = engine?.createConversation(
            ConversationConfig(
                samplerConfig = SamplerConfig(topK = 40, topP = 0.9, temperature = 0.7)
            )
        )
    }

    override fun generateStream(prompt: String): Flow<String> = callbackFlow {
        val activeConv = conversation ?: throw IllegalStateException("Motor LiteRT-LM no inicializado")

        activeConv.sendMessageAsync(
            prompt,
            object : MessageCallback {
                override fun onMessage(message: Message) {
                    trySend(message.toString())
                }
                override fun onDone() {
                    close()
                }
                override fun onError(throwable: Throwable) {
                    close(throwable)
                }
            }
        )

        awaitClose {
            activeConv.cancelProcess()
        }
    }.flowOn(singleThreadDispatcher)

    override suspend fun cancelGeneration() = withContext(singleThreadDispatcher) {
        conversation?.cancelProcess()
    }

    override suspend fun release() = withContext(singleThreadDispatcher) {
        releaseInternal()
    }

    private fun releaseInternal() {
        conversation?.close()
        conversation = null
        engine?.close()
        engine = null
    }
}
```

### `androidMain/infrastructure/persistence/AndroidModelStorage.kt`
```kotlin
package com.app.assistant.infrastructure.persistence

import android.content.Context
import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import okio.Path
import okio.Path.Companion.toOkioPath
import java.io.File
import java.util.concurrent.TimeUnit

class AndroidModelStorage(
    private val context: Context,
    httpClient: HttpClient = defaultAndroidHttpClient()
) : BaseOkioModelStorage(httpClient) {

    override fun getBaseDirectory(): Path {
        val modelsDir = File(context.filesDir, "litert_models")
        return modelsDir.toOkioPath()
    }

    companion object {
        private fun defaultAndroidHttpClient(): HttpClient = HttpClient(OkHttp) {
            engine {
                config {
                    connectTimeout(30, TimeUnit.SECONDS)
                    readTimeout(5, TimeUnit.MINUTES)
                    writeTimeout(5, TimeUnit.MINUTES)
                }
            }
        }
    }
}
```

### `iosMain/infrastructure/litert/IosLiteRtEngine.kt`
```kotlin
package com.app.assistant.infrastructure.litert

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

interface IosLiteRtNativeBridge {
    fun initialize(modelPath: String, useGpu: Boolean, onComplete: (String?) -> Unit)
    fun generateStream(
        prompt: String,
        onToken: (String) -> Unit,
        onDone: () -> Unit,
        onError: (String) -> Unit
    )
    fun cancel()
    fun release()
}

class IosLiteRtEngine(
    private val swiftBridge: IosLiteRtNativeBridge
) : LiteRtRuntimePort {

    override suspend fun initialize(modelPath: String, useGpu: Boolean) {
        kotlinx.coroutines.suspendCancellableCoroutine { cont ->
            swiftBridge.initialize(modelPath, useGpu) { errorMsg ->
                if (errorMsg == null) cont.resume(Unit) {}
                else cont.resumeWith(Result.failure(RuntimeException(errorMsg)))
            }
        }
    }

    override fun generateStream(prompt: String): Flow<String> = callbackFlow {
        swiftBridge.generateStream(
            prompt = prompt,
            onToken = { token -> trySend(token) },
            onDone = { close() },
            onError = { errorMsg -> close(RuntimeException(errorMsg)) }
        )
        awaitClose { swiftBridge.cancel() }
    }

    override suspend fun cancelGeneration() = swiftBridge.cancel()
    override suspend fun release() = swiftBridge.release()
}
```

### `iosMain/infrastructure/persistence/IosModelStorage.kt`
```kotlin
package com.app.assistant.infrastructure.persistence

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path
import okio.Path.Companion.toPath
import platform.Foundation.NSApplicationSupportDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.NSURLIsExcludedFromBackupKey
import platform.Foundation.NSUserDomainMask

class IosModelStorage(
    httpClient: HttpClient = defaultIosHttpClient()
) : BaseOkioModelStorage(httpClient) {

    @OptIn(ExperimentalForeignApi::class)
    override fun getBaseDirectory(): Path {
        val fileManager = NSFileManager.defaultManager
        val appSupportUrl = fileManager.URLForDirectory(
            directory = NSApplicationSupportDirectory,
            inDomain = NSUserDomainMask,
            appropriateForURL = null,
            create = true,
            error = null
        ) ?: throw IllegalStateException("No se pudo acceder a Application Support en iOS")

        val modelsDirUrl = appSupportUrl.URLByAppendingPathComponent("litert_models", isDirectory = true)
            ?: throw IllegalStateException("No se pudo construir la ruta de modelos en iOS")

        val pathString = requireNotNull(modelsDirUrl.path)

        if (!fileManager.fileExistsAtPath(pathString)) {
            fileManager.createDirectoryAtURL(
                url = modelsDirUrl,
                withIntermediateDirectories = true,
                attributes = null,
                error = null
            )
        }

        excludeFromBackup(modelsDirUrl)
        return pathString.toPath()
    }

    @OptIn(ExperimentalForeignApi::class)
    private fun excludeFromBackup(url: NSURL) {
        url.setResourceValue(
            value = true,
            forKey = NSURLIsExcludedFromBackupKey,
            error = null
        )
    }

    companion object {
        private fun defaultIosHttpClient(): HttpClient = HttpClient(Darwin) {
            engine {
                configureRequest {
                    setTimeoutInterval(300.0)
                }
            }
        }
    }
}
```

### `iosApp/iosApp/LiteRtSwiftBridge.swift`
```swift
import Foundation
import SharedAssistant
import LiteRTLM

final class LiteRtSwiftBridge: IosLiteRtNativeBridge {
    private var engine: Engine?
    private var conversation: Conversation?
    private let queue = DispatchQueue(label: "com.app.assistant.litert.serial")

    func initialize(modelPath: String, useGpu: Bool, onComplete: @escaping (String?) -> Void) {
        queue.async { [weak self] in
            self?.releaseSync()
            do {
                let backend: Backend = useGpu ? .gpu : .cpu
                let config = EngineConfig(modelPath: modelPath, backend: backend, maxNumTokens: 2048)
                let newEngine = try Engine(config: config)
                try newEngine.initialize()
                self?.engine = newEngine
                self?.conversation = try newEngine.createConversation()
                onComplete(nil)
            } catch {
                onComplete(error.localizedDescription)
            }
        }
    }

    func generateStream(
        prompt: String,
        onToken: @escaping (String) -> Void,
        onDone: @escaping () -> Void,
        onError: @escaping (String) -> Void
    ) {
        queue.async { [weak self] in
            guard let conv = self?.conversation else {
                onError("LiteRT-LM no inicializado en iOS")
                return
            }
            Task {
                do {
                    for try await chunk in conv.sendMessageStream(prompt) {
                        onToken(chunk.text)
                    }
                    onDone()
                } catch {
                    onError(error.localizedDescription)
                }
            }
        }
    }

    func cancel() {
        queue.async { [weak self] in self?.conversation?.cancel() }
    }

    func release() {
        queue.async { [weak self] in self?.releaseSync() }
    }

    private func releaseSync() {
        conversation = nil
        engine = nil
    }
}
```

---

## 5. Capa de Infraestructura: Persistencia Room KMP

### `commonMain/infrastructure/persistence/room/Entities.kt`
```kotlin
package com.app.assistant.infrastructure.persistence.room

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "messages",
    indices = [Index(value = ["conversationId", "timestamp"])]
)
data class MessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val content: String,
    val role: String,
    val timestamp: Long
)

@Entity(tableName = "internal_tasks")
data class InternalTaskEntity(
    @PrimaryKey val id: String,
    val title: String,
    val status: String,
    val assignee: String
)
```

### `commonMain/infrastructure/persistence/room/AssistantDaos.kt`
```kotlin
package com.app.assistant.infrastructure.persistence.room

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE conversationId = :conversationId ORDER BY timestamp ASC")
    fun observeMessages(conversationId: String): Flow<List<MessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: MessageEntity)

    @Query("DELETE FROM messages WHERE conversationId = :conversationId")
    suspend fun clearConversation(conversationId: String)
}

@Dao
interface InternalTaskDao {
    @Query("SELECT * FROM internal_tasks WHERE status = :status")
    suspend fun findByStatus(status: String): List<InternalTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: InternalTaskEntity)
}
```

### `commonMain/infrastructure/persistence/room/AssistantDatabase.kt`
```kotlin
package com.app.assistant.infrastructure.persistence.room

import androidx.room.ConstructedBy
import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.RoomDatabaseConstructor
import androidx.sqlite.driver.bundled.BundledSQLiteDriver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO

@Database(
    entities = [MessageEntity::class, InternalTaskEntity::class],
    version = 1,
    exportSchema = true
)
@ConstructedBy(AssistantDatabaseConstructor::class)
abstract class AssistantDatabase : RoomDatabase() {
    abstract fun messageDao(): MessageDao
    abstract fun internalTaskDao(): InternalTaskDao
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object AssistantDatabaseConstructor : RoomDatabaseConstructor<AssistantDatabase> {
    override fun initialize(): AssistantDatabase
}

fun buildAssistantDatabase(
    builder: RoomDatabase.Builder<AssistantDatabase>
): AssistantDatabase {
    return builder
        .setDriver(BundledSQLiteDriver())
        .setQueryCoroutineContext(Dispatchers.IO)
        .fallbackToDestructiveMigration(dropAllTables = true)
        .build()
}
```

### `androidMain/infrastructure/persistence/room/DatabaseBuilder.android.kt`
```kotlin
package com.app.assistant.infrastructure.persistence.room

import android.content.Context
import androidx.room.Room
import androidx.room.RoomDatabase

fun getAndroidDatabaseBuilder(context: Context): RoomDatabase.Builder<AssistantDatabase> {
    val appContext = context.applicationContext
    val dbFile = appContext.getDatabasePath("assistant_local.db")
    return Room.databaseBuilder<AssistantDatabase>(
        context = appContext,
        name = dbFile.absolutePath
    )
}
```

### `iosMain/infrastructure/persistence/room/DatabaseBuilder.ios.kt`
```kotlin
package com.app.assistant.infrastructure.persistence.room

import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.cinterop.ExperimentalForeignApi
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
fun getIosDatabaseBuilder(): RoomDatabase.Builder<AssistantDatabase> {
    val documentDirectory = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null
    )
    val dbFilePath = requireNotNull(documentDirectory?.path) + "/assistant_local.db"
    return Room.databaseBuilder<AssistantDatabase>(
        name = dbFilePath
    )
}
```

### `commonMain/infrastructure/persistence/RoomRepositories.kt`
```kotlin
package com.app.assistant.infrastructure.persistence

import com.app.assistant.domain.model.Message
import com.app.assistant.domain.repository.ConversationRepository
import com.app.assistant.domain.repository.InternalTask
import com.app.assistant.domain.repository.InternalTaskRepository
import com.app.assistant.infrastructure.persistence.room.InternalTaskDao
import com.app.assistant.infrastructure.persistence.room.InternalTaskEntity
import com.app.assistant.infrastructure.persistence.room.MessageDao
import com.app.assistant.infrastructure.persistence.room.MessageEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid

class RoomConversationRepository(
    private val messageDao: MessageDao
) : ConversationRepository {

    override fun observeMessages(conversationId: String): Flow<List<Message>> {
        return messageDao.observeMessages(conversationId).map { entities ->
            entities.map { entity ->
                Message(
                    id = entity.id,
                    content = entity.content,
                    role = Message.Role.valueOf(entity.role),
                    timestamp = entity.timestamp
                )
            }
        }
    }

    override suspend fun saveMessage(conversationId: String, message: Message) {
        messageDao.insertMessage(
            MessageEntity(
                id = message.id,
                conversationId = conversationId,
                content = message.content,
                role = message.role.name,
                timestamp = message.timestamp
            )
        )
    }

    override suspend fun clearConversation(conversationId: String) {
        messageDao.clearConversation(conversationId)
    }
}

class RoomInternalTaskRepository(
    private val taskDao: InternalTaskDao
) : InternalTaskRepository {

    override suspend fun findTasksByStatus(status: String): List<InternalTask> {
        return taskDao.findByStatus(status).map { entity ->
            InternalTask(
                id = entity.id,
                title = entity.title,
                status = entity.status,
                assignee = entity.assignee
            )
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    override suspend fun createTask(title: String, assignee: String): InternalTask {
        val newTask = InternalTask(
            id = Uuid.random().toString().take(8).uppercase(),
            title = title,
            status = "PENDIENTE",
            assignee = assignee
        )
        taskDao.insertTask(
            InternalTaskEntity(
                id = newTask.id,
                title = newTask.title,
                status = newTask.status,
                assignee = newTask.assignee
            )
        )
        return newTask
    }
}
```

---

## 6. Capa de Infraestructura: Orquestación Koog (`commonMain`)

### `commonMain/infrastructure/koog/TaskDomainToolSet.kt`
```kotlin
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
        return tasks.joinToString("
") { "- [${it.id}] ${it.title} (Asignada a: ${it.assignee})" }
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
```

### `commonMain/infrastructure/koog/KoogLocalAssistantAdapter.kt`
```kotlin
package com.app.assistant.infrastructure.koog

import ai.koog.agents.core.agent.AIAgent
import ai.koog.agents.core.tools.ToolDescriptor
import ai.koog.agents.core.tools.ToolRegistry
import ai.koog.agents.core.tools.reflect.asTools
import ai.koog.prompt.dsl.Prompt
import ai.koog.prompt.executor.clients.LLMClient
import ai.koog.prompt.executor.llms.SingleLLMPromptExecutor
import ai.koog.prompt.llm.LLMCapability
import ai.koog.prompt.llm.LLMProvider
import ai.koog.prompt.llm.LLModel
import ai.koog.prompt.message.Message
import ai.koog.prompt.message.ResponseMetaInfo
import ai.koog.prompt.streaming.StreamFrame
import com.app.assistant.domain.service.AssistantEnginePort
import com.app.assistant.infrastructure.litert.LiteRtRuntimePort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.toList

class LiteRtGemmaClient(
    private val runtime: LiteRtRuntimePort
) : LLMClient {

    override suspend fun execute(
        prompt: Prompt,
        model: LLModel,
        tools: List<ToolDescriptor>
    ): List<Message.Response> {
        val fullText = executeStreaming(prompt, model, tools)
            .map { (it as? StreamFrame.Append)?.text.orEmpty() }
            .toList()
            .joinToString("")
        return listOf(Message.Assistant(content = fullText, metaInfo = ResponseMetaInfo.Empty))
    }

    override fun executeStreaming(
        prompt: Prompt,
        model: LLModel,
        tools: List<ToolDescriptor>
    ): Flow<StreamFrame> = flow {
        val gemmaPrompt = formatToGemma4Template(prompt)
        runtime.generateStream(gemmaPrompt).collect { token ->
            emit(StreamFrame.Append(token))
        }
        emit(StreamFrame.End(finishReason = "stop"))
    }

    private fun formatToGemma4Template(prompt: Prompt): String = buildString {
        prompt.messages.forEach { msg ->
            when (msg) {
                is Message.System -> append("<start_of_turn>system
${msg.content}<end_of_turn>
")
                is Message.User -> append("<start_of_turn>user
${msg.content}<end_of_turn>
")
                is Message.Assistant -> append("<start_of_turn>model
${msg.content}<end_of_turn>
")
                else -> {}
            }
        }
        append("<start_of_turn>model
")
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

    private val agent = AIAgent(
        promptExecutor = SingleLLMPromptExecutor(LiteRtGemmaClient(runtime)),
        llmModel = gemma4Model,
        systemPrompt = "Eres un asistente interno offline. Responde de forma breve y usa tus herramientas cuando te pidan datos de tareas.",
        toolRegistry = toolRegistry
    )

    override fun askStream(conversationId: String, prompt: String): Flow<String> = flow {
        val result = agent.run(prompt)
        emit(result)
    }

    override suspend fun resetSession(conversationId: String) {
        // Reinicia el contexto de sesión del agente si es necesario
    }
}
```

---

## 7. Inyección de Dependencias con Koin y Ciclo de Vida

### `commonMain/di/AssistantModules.kt`
```kotlin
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
```

### `androidMain/di/PlatformAssistantModule.android.kt`
```kotlin
package com.app.assistant.di

import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import androidx.room.RoomDatabase
import com.app.assistant.application.lifecycle.ModelLifecycleCoordinator
import com.app.assistant.infrastructure.litert.AndroidLiteRtEngine
import com.app.assistant.infrastructure.litert.LiteRtRuntimePort
import com.app.assistant.infrastructure.litert.ModelStoragePort
import com.app.assistant.infrastructure.persistence.AndroidModelStorage
import com.app.assistant.infrastructure.persistence.room.AssistantDatabase
import com.app.assistant.infrastructure.persistence.room.getAndroidDatabaseBuilder
import org.koin.android.ext.koin.androidContext
import org.koin.core.module.Module
import org.koin.dsl.module

actual val platformAssistantModule: Module = module {
    single<RoomDatabase.Builder<AssistantDatabase>> {
        getAndroidDatabaseBuilder(context = androidContext())
    }
    single<ModelStoragePort> { AndroidModelStorage(context = androidContext()) }
    single<LiteRtRuntimePort> { AndroidLiteRtEngine() }
}

class AndroidModelLifecycleObserver(
    private val coordinator: ModelLifecycleCoordinator
) : DefaultLifecycleObserver {

    fun register() {
        ProcessLifecycleOwner.get().lifecycle.addObserver(this)
    }

    override fun onStart(owner: LifecycleOwner) {
        coordinator.onAppForeground()
    }

    override fun onStop(owner: LifecycleOwner) {
        coordinator.onAppBackground()
    }
}
```

### `iosMain/di/PlatformAssistantModule.ios.kt`
```kotlin
package com.app.assistant.di

import androidx.room.RoomDatabase
import com.app.assistant.application.lifecycle.ModelLifecycleCoordinator
import com.app.assistant.infrastructure.litert.IosLiteRtEngine
import com.app.assistant.infrastructure.litert.IosLiteRtNativeBridge
import com.app.assistant.infrastructure.litert.LiteRtRuntimePort
import com.app.assistant.infrastructure.litert.ModelStoragePort
import com.app.assistant.infrastructure.persistence.IosModelStorage
import com.app.assistant.infrastructure.persistence.room.AssistantDatabase
import com.app.assistant.infrastructure.persistence.room.getIosDatabaseBuilder
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.module.Module
import org.koin.dsl.module
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSOperationQueue
import platform.UIKit.UIApplicationDidBecomeActiveNotification
import platform.UIKit.UIApplicationDidEnterBackgroundNotification

private var swiftBridgeInstance: IosLiteRtNativeBridge? = null

actual val platformAssistantModule: Module = module {
    single<RoomDatabase.Builder<AssistantDatabase>> {
        getIosDatabaseBuilder()
    }
    single<ModelStoragePort> { IosModelStorage() }
    single<LiteRtRuntimePort> {
        val bridge = requireNotNull(swiftBridgeInstance) {
            "Debes llamar a IosKoinHelper.start(bridge) desde Swift antes de usar el asistente."
        }
        IosLiteRtEngine(swiftBridge = bridge)
    }
}

object IosKoinHelper : KoinComponent {
    fun start(swiftBridge: IosLiteRtNativeBridge, uiModules: List<Module> = emptyList()) {
        swiftBridgeInstance = swiftBridge
        initAssistantKoin(uiModules = uiModules)
        registerLifecycleObservers()
    }

    private fun registerLifecycleObservers() {
        val coordinator: ModelLifecycleCoordinator = get()
        val center = NSNotificationCenter.defaultCenter

        center.addObserverForName(
            name = UIApplicationDidBecomeActiveNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            coordinator.onAppForeground()
        }

        center.addObserverForName(
            name = UIApplicationDidEnterBackgroundNotification,
            `object` = null,
            queue = NSOperationQueue.mainQueue
        ) { _ ->
            coordinator.onAppBackground()
        }
    }
}
```

### `composeApp/commonMain/ui/di/UiModule.kt`
```kotlin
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
```

### `MainApplication.kt` (Android) e `iOSApp.swift` (iOS)
```kotlin
// MainApplication.kt (Android)
class MainApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        val koinApp = initAssistantKoin(uiModules = listOf(uiAssistantModule)) {
            androidContext(this@MainApplication)
        }
        val coordinator = koinApp.koin.get<ModelLifecycleCoordinator>()
        AndroidModelLifecycleObserver(coordinator).register()
    }
}
```

```swift
// iOSApp.swift (iOS)
import SwiftUI
import SharedAssistant

@main
struct iOSApp: App {
    init() {
        let swiftBridge = LiteRtSwiftBridge()
        IosKoinHelper.shared.start(swiftBridge: swiftBridge, uiModules: [UiModuleKt.uiAssistantModule])
    }

    var body: some Scene {
        WindowGroup {
            ContentView()
        }
    }
}
```

---

## 8. Capa de Presentación: Compose Multiplatform + Navigation 3

### `composeApp/commonMain/ui/navigation/AssistantRoute.kt`
```kotlin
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
```

### `composeApp/commonMain/ui/modelmanager/ModelSetupViewModel.kt`
```kotlin
package com.app.assistant.ui.modelmanager

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.assistant.application.usecase.PrepareLocalModelUseCase
import com.app.assistant.infrastructure.litert.ModelStoragePort
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ModelSetupUiState(
    val isChecking: Boolean = true,
    val isDownloading: Boolean = false,
    val progress: Float = 0f,
    val isReady: Boolean = false,
    val errorMessage: String? = null
)

class ModelSetupViewModel(
    private val modelStorage: ModelStoragePort,
    private val prepareLocalModel: PrepareLocalModelUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(ModelSetupUiState())
    val uiState: StateFlow<ModelSetupUiState> = _uiState.asStateFlow()

    private val modelUrl = "https://tu-servidor-interno.com/models/gemma-4-E4B-it.litertlm"
    private val expectedSha256 = "REEMPLAZAR_CON_SHA256_REAL_DEL_ARCHIVO_LITERTLM"

    init {
        checkInitialStatus()
    }

    private fun checkInitialStatus() {
        viewModelScope.launch {
            val ready = modelStorage.isModelReady()
            if (ready) {
                prepareLocalModel(modelUrl, expectedSha256).collect {
                    _uiState.update { it.copy(isChecking = false, isReady = true, progress = 1f) }
                }
            } else {
                _uiState.update { it.copy(isChecking = false, isReady = false) }
            }
        }
    }

    fun startDownload() {
        if (_uiState.value.isDownloading) return
        viewModelScope.launch {
            _uiState.update { it.copy(isDownloading = true, errorMessage = null, progress = 0f) }
            prepareLocalModel(modelUrl, expectedSha256)
                .catch { error ->
                    _uiState.update {
                        it.copy(
                            isDownloading = false,
                            errorMessage = error.message ?: "Error al descargar el modelo"
                        )
                    }
                }
                .collect { progress ->
                    _uiState.update {
                        it.copy(
                            progress = progress,
                            isDownloading = progress < 1.0f,
                            isReady = progress >= 1.0f
                        )
                    }
                }
        }
    }
}
```

### `composeApp/commonMain/ui/chat/ChatViewModel.kt`
```kotlin
package com.app.assistant.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.app.assistant.application.usecase.ObserveConversationUseCase
import com.app.assistant.application.usecase.SendMessageUseCase
import com.app.assistant.domain.model.Message
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<Message> = emptyList(),
    val inputText: String = "",
    val isGenerating: Boolean = false,
    val error: String? = null
)

class ChatViewModel(
    private val conversationId: String,
    observeConversationUseCase: ObserveConversationUseCase,
    private val sendMessageUseCase: SendMessageUseCase
) : ViewModel() {

    private val _inputText = MutableStateFlow("")
    private val _isGenerating = MutableStateFlow(false)
    private val _streamingContent = MutableStateFlow<String?>(null)
    private val _error = MutableStateFlow<String?>(null)

    private var generationJob: Job? = null

    val uiState: StateFlow<ChatUiState> = combine(
        observeConversationUseCase(conversationId),
        _inputText,
        _isGenerating,
        _streamingContent,
        _error
    ) { persistedMessages, input, generating, streamingText, errorMsg ->

        val combinedMessages = if (generating && streamingText != null) {
            persistedMessages + Message(
                id = STREAMING_MESSAGE_ID,
                content = streamingText,
                role = Message.Role.ASSISTANT,
                timestamp = Long.MAX_VALUE
            )
        } else {
            persistedMessages
        }

        ChatUiState(
            messages = combinedMessages,
            inputText = input,
            isGenerating = generating,
            error = errorMsg
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState()
    )

    fun onInputChanged(text: String) {
        _inputText.value = text
    }

    fun sendMessage() {
        val text = _inputText.value.trim()
        if (text.isEmpty() || _isGenerating.value) return

        _inputText.value = ""
        _error.value = null
        _isGenerating.value = true
        _streamingContent.value = ""

        generationJob = viewModelScope.launch {
            sendMessageUseCase(conversationId, text)
                .catch { throwable ->
                    _streamingContent.value = null
                    _isGenerating.value = false
                    _error.value = throwable.message ?: "Error al generar respuesta con Gemma 4B"
                }
                .onCompletion {
                    _streamingContent.value = null
                    _isGenerating.value = false
                }
                .collect { chunk ->
                    _streamingContent.update { current -> (current ?: "") + chunk }
                }
        }
    }

    fun stopGeneration() {
        generationJob?.cancel()
        _streamingContent.value = null
        _isGenerating.value = false
    }

    companion object {
        private const val STREAMING_MESSAGE_ID = "ephemeral-streaming-assistant-msg"
    }
}
```

### `composeApp/commonMain/ui/AssistantApp.kt`
```kotlin
package com.app.assistant.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.entry
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import com.app.assistant.domain.model.Message
import com.app.assistant.ui.chat.ChatViewModel
import com.app.assistant.ui.modelmanager.ModelSetupViewModel
import com.app.assistant.ui.navigation.AssistantRoute
import org.koin.compose.viewmodel.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun AssistantApp() {
    MaterialTheme {
        val backStack = rememberNavBackStack<AssistantRoute>(AssistantRoute.ModelSetup)

        NavDisplay(
            backStack = backStack,
            onBack = {
                if (backStack.size > 1) backStack.removeLastOrNull()
            },
            entryProvider = entryProvider {
                entry<AssistantRoute.ModelSetup> {
                    val viewModel: ModelSetupViewModel = koinViewModel()
                    ModelSetupScreen(
                        viewModel = viewModel,
                        onModelReady = {
                            backStack.clear()
                            backStack.add(AssistantRoute.Chat(conversationId = "default-session"))
                        }
                    )
                }

                entry<AssistantRoute.Chat> { route ->
                    val viewModel: ChatViewModel = koinViewModel {
                        parametersOf(route.conversationId)
                    }
                    ChatScreen(viewModel = viewModel)
                }
            }
        )
    }
}

@Composable
fun ModelSetupScreen(
    viewModel: ModelSetupViewModel,
    onModelReady: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(state.isReady) {
        if (state.isReady) onModelReady()
    }

    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Asistente Offline Gemma 4B",
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Se requiere descargar el modelo local (3.65 GB) para funcionar sin conexión.",
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(modifier = Modifier.height(24.dp))

            when {
                state.isChecking -> CircularProgressIndicator()
                state.isDownloading -> {
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${(state.progress * 100).toInt()}% descargado")
                }
                else -> {
                    Button(onClick = { viewModel.startDownload() }) {
                        Text("Descargar Modelo Local")
                    }
                }
            }

            state.errorMessage?.let { error ->
                Spacer(modifier = Modifier.height(16.dp))
                Text(text = error, color = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val listState = rememberLazyListState()

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.lastIndex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text("Asistente Interno (Offline)") })
        },
        bottomBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = state.inputText,
                    onValueChange = viewModel::onInputChanged,
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("Escribe tu consulta o tarea...") },
                    maxLines = 4
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (state.isGenerating) {
                    FilledTonalButton(onClick = viewModel::stopGeneration) {
                        Text("Detener")
                    }
                } else {
                    Button(
                        onClick = viewModel::sendMessage,
                        enabled = state.inputText.isNotBlank()
                    ) {
                        Text("Enviar")
                    }
                }
            }
        }
    ) { paddingValues ->
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(state.messages, key = { it.id }) { message ->
                MessageBubble(message)
            }
        }
    }
}

@Composable
private fun MessageBubble(message: Message) {
    val isUser = message.role == Message.Role.USER
    Box(
        modifier = Modifier.fillMaxWidth(),
        contentAlignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (isUser) MaterialTheme.colorScheme.primaryContainer
                    else MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.widthIn(max = 300.dp)
        ) {
            Text(
                text = message.content.ifEmpty { "Pensando..." },
                modifier = Modifier.padding(12.dp),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}
```
