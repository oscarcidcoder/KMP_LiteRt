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
