package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.auth.TokenManager
import com.zelretch.aniiiiict.data.local.LibraryEntryDao
import com.zelretch.aniiiiict.data.local.WatchRecordDao
import com.zelretch.aniiiiict.data.local.WatchedWorkDao
import com.zelretch.aniiiiict.data.repository.AnnictRepository
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Test
import java.io.IOException

@DisplayName("LogoutUseCase")
class LogoutUseCaseTest {

    private val annictRepository = mockk<AnnictRepository>()
    private val tokenManager = mockk<TokenManager>(relaxed = true)
    private val libraryEntryDao = mockk<LibraryEntryDao>(relaxed = true)
    private val watchRecordDao = mockk<WatchRecordDao>(relaxed = true)
    private val watchedWorkDao = mockk<WatchedWorkDao>(relaxed = true)
    private val useCase = LogoutUseCase(annictRepository, tokenManager, libraryEntryDao, watchRecordDao, watchedWorkDao)

    @Test
    @DisplayName("トークンを失効させてから、アクセストークンとライブラリ・統計のキャッシュを消す")
    fun revokesThenClearsTokenAndLibraryCache() = runTest {
        // Given
        coEvery { annictRepository.revokeAccessToken() } returns Result.success(Unit)

        // When
        useCase()

        // Then
        coVerifyOrder {
            annictRepository.revokeAccessToken()
            tokenManager.clearAccessToken()
        }
        coVerify(exactly = 1) { libraryEntryDao.deleteAll() }
        coVerify(exactly = 1) { watchRecordDao.deleteAll() }
        coVerify(exactly = 1) { watchedWorkDao.deleteAll() }
    }

    @Test
    @DisplayName("トークンの失効に失敗しても端末側のログアウトは続ける")
    fun clearsLocalDataEvenIfRevokeFails() = runTest {
        // Given
        coEvery { annictRepository.revokeAccessToken() } returns Result.failure(IOException("offline"))

        // When
        useCase()

        // Then
        verify(exactly = 1) { tokenManager.clearAccessToken() }
        coVerify(exactly = 1) { libraryEntryDao.deleteAll() }
        coVerify(exactly = 1) { watchRecordDao.deleteAll() }
        coVerify(exactly = 1) { watchedWorkDao.deleteAll() }
    }
}
