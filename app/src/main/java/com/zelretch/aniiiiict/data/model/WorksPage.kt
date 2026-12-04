package com.zelretch.aniiiiict.data.model

data class WorksPage(
    val works: List<Work>,
    val hasNextPage: Boolean,
    val endCursor: String?
)
