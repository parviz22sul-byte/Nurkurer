package com.rork.app.data

import io.ktor.client.HttpClient
import io.ktor.client.engine.android.Android
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.serialization.kotlinx.json.json
import io.ktor.client.call.body
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class RequestCodeRequest(val phone: String)

@Serializable
data class VerifyCodeRequest(val phone: String, val code: String)

@Serializable
data class RequestCodeResponse(
    val success: Boolean = false,
    // "telegram" — код отправлен в Телеграм автоматически;
    // "need_link" — нужен один переход в бота по deep link.
    val sent: String? = null,
    val botUrl: String? = null,
    val error: String? = null,
)

@Serializable
data class VerifyCodeResponse(
    val valid: Boolean = false,
    val error: String? = null,
)

object VerificationService {

    private val baseUrl: String = "https://nur-dostavka-backend.rork.app"

    private val client by lazy {
        HttpClient(Android) {
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                    encodeDefaults = true
                })
            }
        }
    }

    suspend fun requestCode(phone: String): RequestCodeResponse {
        return try {
            client.post("$baseUrl/api/request-code") {
                contentType(ContentType.Application.Json)
                setBody(RequestCodeRequest(phone))
            }.body()
        } catch (e: Exception) {
            RequestCodeResponse(success = false, error = "network_error")
        }
    }

    suspend fun verifyCode(phone: String, code: String): VerifyCodeResponse {
        return try {
            client.post("$baseUrl/api/verify-code") {
                contentType(ContentType.Application.Json)
                setBody(VerifyCodeRequest(phone, code))
            }.body()
        } catch (e: Exception) {
            VerifyCodeResponse(valid = false, error = "network_error")
        }
    }
}
