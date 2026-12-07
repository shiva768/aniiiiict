package com.zelretch.aniiiiict.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.zelretch.aniiiiict.domain.sync.SyncStatus
import com.zelretch.aniiiiict.ui.theme.ThemeMode

const val LOGOUT_CONFIRM_TEST_TAG = "logout_confirm"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    syncStatus: SyncStatus,
    themeMode: ThemeMode,
    onSyncLibrary: () -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onLogout: () -> Unit,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "設定",
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "戻る")
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SectionTitle("テーマ")
            ThemeModeSelector(selected = themeMode, onSelect = onThemeModeChange)
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionTitle("ライブラリ")
            LibrarySyncSection(syncStatus = syncStatus, onSyncLibrary = onSyncLibrary)
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            SectionTitle("アカウント")
            LogoutButton(onLogout = onLogout)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary
    )
}

@Composable
private fun ThemeModeSelector(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Column(modifier = Modifier.selectableGroup()) {
        ThemeMode.entries.forEach { mode ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .selectable(
                        selected = mode == selected,
                        onClick = { onSelect(mode) },
                        role = Role.RadioButton
                    )
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                RadioButton(selected = mode == selected, onClick = null)
                Text(
                    text = mode.label,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(start = 12.dp)
                )
            }
        }
    }
}

@Composable
private fun LibrarySyncSection(syncStatus: SyncStatus, onSyncLibrary: () -> Unit) {
    Button(
        onClick = onSyncLibrary,
        enabled = syncStatus !is SyncStatus.Syncing,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = if (syncStatus is SyncStatus.Syncing) "更新中..." else "ライブラリを更新する"
        )
    }
    if (syncStatus is SyncStatus.Error) {
        Text(
            text = syncStatus.message,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall
        )
    }
}

@Composable
private fun LogoutButton(onLogout: () -> Unit) {
    var showConfirm by remember { mutableStateOf(false) }
    OutlinedButton(
        onClick = { showConfirm = true },
        modifier = Modifier.fillMaxWidth(),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
    ) {
        Text(text = "ログアウト")
    }
    if (showConfirm) {
        AlertDialog(
            onDismissRequest = { showConfirm = false },
            title = { Text(text = "ログアウトしますか？") },
            text = { Text(text = "この端末からログアウトし、ログイン画面に戻ります。") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showConfirm = false
                        onLogout()
                    },
                    modifier = Modifier.testTag(LOGOUT_CONFIRM_TEST_TAG)
                ) {
                    Text(text = "ログアウト", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showConfirm = false }) {
                    Text(text = "キャンセル")
                }
            }
        )
    }
}
