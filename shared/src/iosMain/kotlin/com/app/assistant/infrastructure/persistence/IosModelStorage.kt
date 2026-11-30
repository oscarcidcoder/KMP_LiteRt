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
