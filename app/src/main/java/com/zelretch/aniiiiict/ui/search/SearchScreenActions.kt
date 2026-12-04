package com.zelretch.aniiiiict.ui.search

/** さがす画面の操作 */
data class SearchScreenActions(
    val onNavigateBack: () -> Unit,
    val onQueryChange: (String) -> Unit,
    val onPreviousSeason: () -> Unit,
    val onNextSeason: () -> Unit,
    val onRetry: () -> Unit,
    val onLoadMore: () -> Unit,
    val onWorkClick: (String) -> Unit
)
