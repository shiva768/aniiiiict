package com.zelretch.aniiiiict.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zelretch.aniiiiict.data.datastore.ThemePreferences
import com.zelretch.aniiiiict.domain.sync.LibrarySyncService
import com.zelretch.aniiiiict.domain.sync.SyncStatus
import com.zelretch.aniiiiict.domain.usecase.LogoutUseCase
import com.zelretch.aniiiiict.ui.theme.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val librarySyncService: LibrarySyncService,
    private val themePreferences: ThemePreferences,
    private val logoutUseCase: LogoutUseCase
) : ViewModel() {

    val syncStatus: StateFlow<SyncStatus> = librarySyncService.status
        .stateIn(viewModelScope, SharingStarted.Eagerly, SyncStatus.Idle)

    val themeMode: StateFlow<ThemeMode> = themePreferences.themeMode
        .stateIn(viewModelScope, SharingStarted.Eagerly, ThemeMode.SYSTEM)

    private val _isLoggedOut = MutableStateFlow(false)

    /** ログアウトが終わったら true になる。画面側はこれを見て認証状態を確認し直す */
    val isLoggedOut: StateFlow<Boolean> = _isLoggedOut.asStateFlow()

    fun syncLibrary() {
        viewModelScope.launch {
            librarySyncService.sync()
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            themePreferences.setThemeMode(mode)
        }
    }

    fun logout() {
        viewModelScope.launch {
            logoutUseCase()
            _isLoggedOut.value = true
        }
    }
}
