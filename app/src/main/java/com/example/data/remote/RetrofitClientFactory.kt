package com.example.data.remote

import com.example.BuildConfig
import com.example.data.model.ApiErrorResponse
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import java.util.concurrent.TimeUnit

class RetrofitClientFactory(
    private val tokenProvider: () -> String?
) {
    val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val authInterceptor = Interceptor { chain ->
        val original = chain.request()
        val token = tokenProvider()
        val request = if (!token.isNullOrBlank() && original.header("Authorization") == null) {
            original.newBuilder()
                .header("Authorization", "Bearer $token")
                .build()
        } else {
            original
        }
        chain.proceed(request)
    }

    private val loggingInterceptor = HttpLoggingInterceptor().apply {
        level = if (BuildConfig.DEBUG) {
            HttpLoggingInterceptor.Level.BODY
        } else {
            HttpLoggingInterceptor.Level.NONE
        }
    }

    private val ipv4FirstDns = object : okhttp3.Dns {
        override fun lookup(hostname: String): List<java.net.InetAddress> {
            val addresses = okhttp3.Dns.SYSTEM.lookup(hostname)
            val ipv4 = addresses.filterIsInstance<java.net.Inet4Address>()
            val ipv6 = addresses.filterIsInstance<java.net.Inet6Address>()
            return ipv4 + ipv6
        }
    }

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .dns(ipv4FirstDns)
        .addInterceptor(authInterceptor)
        .addInterceptor(loggingInterceptor)
        .retryOnConnectionFailure(true)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    val streamingOkHttpClient: OkHttpClient = OkHttpClient.Builder()
        .dns(ipv4FirstDns)
        .addInterceptor(authInterceptor)
        .retryOnConnectionFailure(true)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(120, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedRetrofit: Retrofit? = null

    @Volatile
    private var cachedApi: AgentAuthApi? = null

    @Volatile
    private var cachedPfpApi: PfpApi? = null

    private fun getRetrofit(baseUrl: String): Retrofit {
        val normalized = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
        val existing = cachedRetrofit
        if (existing != null && cachedBaseUrl == normalized) {
            return existing
        }
        synchronized(this) {
            val doubleCheck = cachedRetrofit
            if (doubleCheck != null && cachedBaseUrl == normalized) {
                return doubleCheck
            }
            val retrofit = Retrofit.Builder()
                .baseUrl(normalized)
                .client(okHttpClient)
                .addConverterFactory(MoshiConverterFactory.create(moshi))
                .build()
            cachedBaseUrl = normalized
            cachedRetrofit = retrofit
            cachedApi = null
            cachedPfpApi = null
            return retrofit
        }
    }

    fun getApi(baseUrl: String): AgentAuthApi {
        val retrofit = getRetrofit(baseUrl)
        return cachedApi ?: synchronized(this) {
            cachedApi ?: retrofit.create(AgentAuthApi::class.java).also { cachedApi = it }
        }
    }

    fun getPfpApi(baseUrl: String): PfpApi {
        val retrofit = getRetrofit(baseUrl)
        return cachedPfpApi ?: synchronized(this) {
            cachedPfpApi ?: retrofit.create(PfpApi::class.java).also { cachedPfpApi = it }
        }
    }

    fun parseErrorMessage(errorBody: String?, statusCode: Int): String {
        if (!errorBody.isNullOrBlank()) {
            try {
                val adapter = moshi.adapter(ApiErrorResponse::class.java)
                val parsed = adapter.fromJson(errorBody)
                val msg = parsed?.message?.takeIf { it.isNotBlank() }
                    ?: parsed?.error?.takeIf { it.isNotBlank() }
                if (!msg.isNullOrBlank()) {
                    return msg
                }
            } catch (_: Exception) {
                // Fallback to status-based message
            }
        }
        return when (statusCode) {
            400 -> "Проверьте корректность заполненных данных (400)"
            401 -> "Неверный email, пароль или истекла сессия (401)"
            403 -> "Доступ запрещён (403)"
            404 -> "Ресурс или маршрут не найден (404)"
            409 -> "Конфликт данных: возможно, email или Finam ID уже заняты (409)"
            502 -> "Ошибка внешнего сервиса (Resend / партнёрский API, 502)"
            else -> "Ошибка сервера (код $statusCode)"
        }
    }
}
