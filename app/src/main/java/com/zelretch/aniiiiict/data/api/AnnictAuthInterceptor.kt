package com.zelretch.aniiiiict.data.api

import com.zelretch.aniiiiict.data.auth.TokenManager
import okhttp3.Interceptor
import okhttp3.Response

/**
 * Annict へのリクエストにアクセストークンを付ける。
 * ログアウトして入り直すとトークンが変わるので、リクエストのたびに読み直す。
 */
class AnnictAuthInterceptor(private val tokenManager: TokenManager) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = tokenManager.getAccessToken()
        val request = if (token.isNullOrBlank()) {
            chain.request()
        } else {
            chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        }
        return chain.proceed(request)
    }
}
