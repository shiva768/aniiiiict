package com.zelretch.aniiiiict.domain.usecase

import com.zelretch.aniiiiict.data.auth.TokenManager
import com.zelretch.aniiiiict.data.local.LibraryEntryDao
import timber.log.Timber
import javax.inject.Inject

/**
 * ログアウトする。
 * アクセストークンと、Annict から取得したライブラリのキャッシュを消す。
 * 作品の優先度（Tier）など端末だけで持っている設定は残す。
 */
class LogoutUseCase @Inject constructor(
    private val tokenManager: TokenManager,
    private val libraryEntryDao: LibraryEntryDao
) {
    suspend operator fun invoke() {
        tokenManager.clearAccessToken()
        libraryEntryDao.deleteAll()
        Timber.i("ログアウトしました")
    }
}
