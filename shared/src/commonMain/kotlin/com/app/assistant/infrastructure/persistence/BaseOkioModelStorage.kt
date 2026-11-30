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
