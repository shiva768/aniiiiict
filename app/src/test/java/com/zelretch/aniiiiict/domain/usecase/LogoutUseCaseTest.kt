package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.auth.TokenManager
import com.zelretch.aniiiiict.data.local.LibraryEntryDao
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test

@DisplayName("LogoutUseCase")
class LogoutUseCaseTest {

    private val tokenManager = mockk<TokenManager>(relaxed = true)
    private val libraryEntryDao = mockk<LibraryEntryDao>(relaxed = true)
    private val useCase = LogoutUseCase(tokenManager, libraryEntryDao)

    @Test
    @DisplayName("アクセストークンとライブラリのキャッシュを消す")
    fun clearsTokenAndLibraryCache() = runTest {
        // When
        useCase()

        // Then
        verify(exactly = 1) { tokenManager.clearAccessToken() }
        coVerify(exactly = 1) { libraryEntryDao.deleteAll() }
    }
}
