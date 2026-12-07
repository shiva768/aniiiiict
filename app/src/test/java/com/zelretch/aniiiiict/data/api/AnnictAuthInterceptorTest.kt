package com.zelretch.aniiiiict.data.api

import com.zelretch.aniiiiict.data.auth.TokenManager
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import okhttp3.Interceptor
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("AnnictAuthInterceptor")
class AnnictAuthInterceptorTest {

    private val tokenManager = mockk<TokenManager>()
    private val interceptor = AnnictAuthInterceptor(tokenManager)

    private fun interceptAndCapture(): Request {
        val sent = slot<Request>()
        val chain = mockk<Interceptor.Chain> {
            every { request() } returns Request.Builder().url("https://api.annict.com/graphql").build()
            every { proceed(capture(sent)) } answers {
                Response.Builder()
                    .request(sent.captured)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("")
                    .body("".toResponseBody())
                    .build()
            }
        }
        interceptor.intercept(chain)
        return sent.captured
    }

    @Test
    @DisplayName("保存しているトークンをAuthorizationヘッダに付ける")
    fun addsBearerToken() {
        // Given
        every { tokenManager.getAccessToken() } returns "token1"

        // When
        val request = interceptAndCapture()

        // Then
        assertEquals("Bearer token1", request.header("Authorization"))
    }

    @Test
    @DisplayName("トークンが変わったら次のリクエストから新しいトークンを使う")
    fun usesLatestTokenAfterRelogin() {
        // Given
        every { tokenManager.getAccessToken() } returns "old_token"
        interceptAndCapture()
        every { tokenManager.getAccessToken() } returns "new_token"

        // When
        val request = interceptAndCapture()

        // Then
        assertEquals("Bearer new_token", request.header("Authorization"))
    }

    @Test
    @DisplayName("トークンがなければAuthorizationヘッダを付けない")
    fun noHeaderWithoutToken() {
        // Given
        every { tokenManager.getAccessToken() } returns null

        // When
        val request = interceptAndCapture()

        // Then
        assertNull(request.header("Authorization"))
    }
}
