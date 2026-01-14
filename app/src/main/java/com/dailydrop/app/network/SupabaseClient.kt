package com.dailydrop.app.network

import android.util.Log
import com.dailydrop.app.BuildConfig
import io.ktor.client.*
import io.ktor.client.engine.android.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.logging.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

object SupabaseClient {
    private const val TAG = "SupabaseClient"

    val httpClient = HttpClient(Android) {
        // Content negotiation for JSON
        install(ContentNegotiation) {
            json(Json {
                prettyPrint = true
                isLenient = true
                ignoreUnknownKeys = true
            })
        }

        // Logging
        install(Logging) {
            logger = object : Logger {
                override fun log(message: String) {
                    Log.d(TAG, message)
                }
            }
            level = LogLevel.INFO
        }

        // Default request configuration
        install(DefaultRequest) {
            url(BuildConfig.SUPABASE_URL)
            header("apikey", BuildConfig.SUPABASE_KEY)
            header("Authorization", "Bearer ${BuildConfig.SUPABASE_KEY}")
            contentType(ContentType.Application.Json)
        }

        // Timeout configuration
        install(HttpTimeout) {
            requestTimeoutMillis = 30000
            connectTimeoutMillis = 15000
            socketTimeoutMillis = 15000
        }
    }

    fun isConfigured(): Boolean {
        return BuildConfig.SUPABASE_URL.isNotEmpty() && BuildConfig.SUPABASE_KEY.isNotEmpty()
    }
}
