package com.esgi.sounddeck.data.remote

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object FreesoundApiFactory {

    private const val AUTHORIZATION_HEADER = "Authorization"

    /**
     * @param apiKey sent in the `Authorization` header rather than in the URL,
     * so that it does not end up in logs or in the request history.
     * @param enableLogging logs requests and responses in Logcat; the key is redacted.
     */
    fun create(apiKey: String, enableLogging: Boolean): FreesoundApi {
        val authInterceptor = Interceptor { chain ->
            val request = chain.request().newBuilder()
                .header(AUTHORIZATION_HEADER, "Token $apiKey")
                .build()
            chain.proceed(request)
        }

        val client = OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .apply {
                if (enableLogging) {
                    addInterceptor(
                        HttpLoggingInterceptor().apply {
                            level = HttpLoggingInterceptor.Level.BODY
                            redactHeader(AUTHORIZATION_HEADER)
                        },
                    )
                }
            }
            .build()

        return Retrofit.Builder()
            .baseUrl(FreesoundApi.BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(FreesoundApi::class.java)
    }
}
