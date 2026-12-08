package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.auth.TokenManager
import com.zelretch.aniiiiict.data.local.LibraryEntryDao
import com.zelretch.aniiiiict.data.local.WatchRecordDao
import com.zelretch.aniiiiict.data.local.WatchedWorkDao
import com.zelretch.aniiiiict.data.repository.AnnictRepository
import timber.log.Timber
import javax.inject.Inject

/**
 * ログアウトする。
 * Annict 側でアクセストークンを失効させてから、端末のトークンとライブラリ・統計のキャッシュを消す。
 * 失効に失敗しても（オフラインなど）端末側のログアウトは続ける。
 * 作品の優先度（Tier）など端末だけで持っている設定は残す。
 */
class LogoutUseCase @Inject constructor(
    private val annictRepository: AnnictRepository,
    private val tokenManager: TokenManager,
    private val libraryEntryDao: LibraryEntryDao,
    private val watchRecordDao: WatchRecordDao,
    private val watchedWorkDao: WatchedWorkDao
) {
    suspend operator fun invoke() {
        annictRepository.revokeAccessToken().onFailure {
            Timber.w("トークンを失効できなかったが、端末側のログアウトは続ける")
        }
        tokenManager.clearAccessToken()
        libraryEntryDao.deleteAll()
        watchRecordDao.deleteAll()
        watchedWorkDao.deleteAll()
        Timber.i("ログアウトしました")
    }
}
