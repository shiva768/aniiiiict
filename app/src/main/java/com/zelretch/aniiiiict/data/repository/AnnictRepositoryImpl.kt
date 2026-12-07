package com.zelretch.aniiiiict.data.repository

import com.annict.CreateRecordMutation
import com.annict.DeleteRecordMutation
import com.annict.SearchWorksQuery
import com.annict.UpdateStatusMutation
import com.annict.ViewerProgramsQuery
import com.annict.ViewerRecordTimestampsQuery
import com.annict.ViewerRecordsQuery
import com.annict.ViewerWatchedWorksQuery
import com.annict.WorkDetailQuery
import com.annict.WorkEpisodesQuery
import com.annict.WorkSeriesListQuery
import com.annict.type.StatusState
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Error
import com.apollographql.apollo.api.Operation
import com.apollographql.apollo.api.Optional
import com.apollographql.apollo.exception.ApolloException
import com.zelretch.aniiiiict.data.api.AnnictApolloClient
import com.zelretch.aniiiiict.data.auth.AnnictAuthManager
import com.zelretch.aniiiiict.data.auth.TokenManager
import com.zelretch.aniiiiict.data.exception.NetworkException
import com.zelretch.aniiiiict.data.model.Episode
import com.zelretch.aniiiiict.data.model.LibraryEntriesPage
import com.zelretch.aniiiiict.data.model.LibraryEntry
import com.zelretch.aniiiiict.data.model.PaginatedRecords
import com.zelretch.aniiiiict.data.model.Record
import com.zelretch.aniiiiict.data.model.RecordTimestamp
import com.zelretch.aniiiiict.data.model.RecordTimestampsPage
import com.zelretch.aniiiiict.data.model.WatchedWork
import com.zelretch.aniiiiict.data.model.WatchedWorksPage
import com.zelretch.aniiiiict.data.model.Work
import com.zelretch.aniiiiict.data.model.WorkImage
import com.zelretch.aniiiiict.data.model.WorksPage
import com.zelretch.aniiiiict.domain.error.DomainError
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import timber.log.Timber
import java.io.IOException
import java.time.ZonedDateTime
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
@Suppress("TooManyFunctions")
class AnnictRepositoryImpl @Inject constructor(
    private val tokenManager: TokenManager,
    private val authManager: AnnictAuthManager,
    private val annictApolloClient: AnnictApolloClient
) : AnnictRepository {

    companion object {
        private const val AUTH_CODE_LOG_LENGTH = 5

        // 長期シリーズで無限にページを辿らないための上限（100話 × 20 = 2000話）
        private const val MAX_EPISODE_PAGES = 20
    }

    override suspend fun isAuthenticated(): Boolean {
        val result = tokenManager.hasValidToken()
        Timber.i("認証状態 = $result")
        return result
    }

    override suspend fun getAuthUrl(): String = authManager.getAuthorizationUrl()

    override suspend fun createRecord(episodeId: String, workId: String): Result<Unit> {
        if (episodeId.isEmpty() || workId.isEmpty()) {
            Timber.e("エピソードIDまたは作品IDがnullまたは空です")
            return Result.failure(
                DomainError.ValidationError.MissingRequiredParameter("episodeId or workId")
            )
        }

        return executeApiRequest("createRecord") {
            Timber.i("エピソード記録を実行: episodeId=$episodeId, workId=$workId")

            val mutation = CreateRecordMutation(episodeId = episodeId)
            val response = annictApolloClient.executeMutation(
                operation = mutation,
                context = "AnnictRepositoryImpl.createRecord"
            )

            Timber.i("GraphQLのレスポンス: ${response.data != null}, エラー: ${response.errors}")

            response.throwIfErrors { DomainError.BusinessError.RecordCreationFailed() }
        }
    }

    override suspend fun handleAuthCallback(code: String): Result<Unit> {
        Timber.i("認証コールバック処理開始 - コード: ${code.take(AUTH_CODE_LOG_LENGTH)}...")
        return runCatching {
            authManager.handleAuthorizationCode(code).getOrElse { e ->
                throw DomainError.AuthError.CallbackFailed(e)
            }
            Timber.i("認証成功")
        }.onFailure { e ->
            Timber.e(e, "認証コールバック処理に失敗")
        }
    }

    override suspend fun revokeAccessToken(): Result<Unit> {
        val token = tokenManager.getAccessToken() ?: return Result.success(Unit)
        return runCatching {
            authManager.revokeToken(token)
        }.onFailure { e ->
            Timber.e(e, "トークンの失効に失敗")
        }
    }

    override suspend fun getRawProgramsData(): Result<List<ViewerProgramsQuery.Node?>> =
        executeApiRequest("getRawProgramsData") {
            Timber.i("プログラム一覧の取得を開始")

            val query = ViewerProgramsQuery()
            val response = annictApolloClient.executeQuery(
                operation = query,
                context = "AnnictRepositoryImpl.getRawProgramsData"
            )

            Timber.i("GraphQLのレスポンス: ${response.data != null}")

            response.throwIfErrors { errors ->
                DomainError.ApiError.GraphQLError("Programs query failed: $errors")
            }

            val programs = response.data?.viewer?.programs?.nodes
            Timber.i("取得したプログラム数: ${programs?.size ?: 0}")
            programs ?: emptyList()
        }

    override suspend fun getRecords(after: String?): Result<PaginatedRecords> = executeApiRequest("getRecords") {
        Timber.i("記録履歴を取得中...")

        val query = ViewerRecordsQuery(
            after = after?.let { Optional.present(it) } ?: Optional.absent()
        )
        val response = annictApolloClient.executeQuery(
            operation = query,
            context = "AnnictRepositoryImpl.getRecords"
        )

        response.throwIfErrors { DomainError.BusinessError.RecordsLoadFailed() }

        val nodes = response.data?.viewer?.records?.nodes ?: emptyList()
        val pageInfo = response.data?.viewer?.records?.pageInfo
        val records = nodes.mapNotNull { node ->
            node?.let {
                val episode = it.episode
                val work = episode.work

                Record(
                    id = it.id,
                    comment = it.comment,
                    rating = it.rating,
                    createdAt = ZonedDateTime.parse(it.createdAt.toString()),
                    episode = Episode(
                        id = episode.id,
                        number = null,
                        numberText = episode.numberText ?: "",
                        title = episode.title ?: "",
                        viewerDidTrack = episode.viewerDidTrack
                    ),
                    work = Work(
                        id = work.id,
                        title = work.title,
                        media = null,
                        mediaText = "",
                        viewerStatusState = StatusState.UNKNOWN__,
                        seasonNameText = "",
                        image = work.image?.let { image ->
                            WorkImage(
                                recommendedImageUrl = image.recommendedImageUrl,
                                facebookOgImageUrl = image.facebookOgImageUrl
                            )
                        }
                    )
                )
            }
        }

        Timber.i("${records.size}件の記録を取得しました")
        PaginatedRecords(
            records = records,
            hasNextPage = pageInfo?.hasNextPage == true,
            endCursor = pageInfo?.endCursor
        )
    }

    override suspend fun getRecordTimestamps(after: String?): Result<RecordTimestampsPage> =
        executeApiRequest("getRecordTimestamps") {
            val query = ViewerRecordTimestampsQuery(
                after = after?.let { Optional.present(it) } ?: Optional.absent()
            )
            val response = annictApolloClient.executeQuery(
                operation = query,
                context = "AnnictRepositoryImpl.getRecordTimestamps"
            )

            response.throwIfErrors { DomainError.BusinessError.RecordsLoadFailed() }

            val viewer = response.data?.viewer ?: throw DomainError.BusinessError.RecordsLoadFailed()
            val records = viewer.records
            RecordTimestampsPage(
                totalCount = viewer.recordsCount,
                timestamps = records?.nodes.orEmpty().filterNotNull().map {
                    RecordTimestamp(
                        id = it.id,
                        createdAt = ZonedDateTime.parse(it.createdAt.toString()).toInstant()
                    )
                },
                hasNextPage = records?.pageInfo?.hasNextPage ?: false,
                endCursor = records?.pageInfo?.endCursor
            )
        }

    override suspend fun getWatchedWorks(after: String?): Result<WatchedWorksPage> =
        executeApiRequest("getWatchedWorks") {
            val query = ViewerWatchedWorksQuery(
                after = after?.let { Optional.present(it) } ?: Optional.absent()
            )
            val response = annictApolloClient.executeQuery(
                operation = query,
                context = "AnnictRepositoryImpl.getWatchedWorks"
            )

            response.throwIfErrors { DomainError.BusinessError.RecordsLoadFailed() }

            val viewer = response.data?.viewer ?: throw DomainError.BusinessError.RecordsLoadFailed()
            val entries = viewer.libraryEntries
            WatchedWorksPage(
                totalCount = viewer.watchedCount,
                works = entries?.nodes.orEmpty().filterNotNull().mapNotNull { node ->
                    // 「見た」にした日時が分からない作品は集計できないので外す
                    val status = node.status ?: return@mapNotNull null
                    WatchedWork(
                        workId = node.work.id,
                        watchedAt = ZonedDateTime.parse(status.createdAt.toString()).toInstant()
                    )
                },
                hasNextPage = entries?.pageInfo?.hasNextPage ?: false,
                endCursor = entries?.pageInfo?.endCursor
            )
        }

    override suspend fun deleteRecord(recordId: String): Result<Unit> = executeApiRequest("deleteRecord") {
        Timber.i("記録を削除中: $recordId")

        val mutation = DeleteRecordMutation(recordId)
        val response = annictApolloClient.executeMutation(
            operation = mutation,
            context = "AnnictRepositoryImpl.deleteRecord"
        )

        response.throwIfErrors { DomainError.BusinessError.RecordDeletionFailed() }

        Timber.i("記録を削除しました: $recordId")
    }

    override suspend fun updateWorkViewStatus(workId: String, state: StatusState): Result<Unit> =
        executeApiRequest("updateWorkStatus") {
            Timber.i("作品ステータスを更新中: workId=$workId, state=$state")

            val mutation = UpdateStatusMutation(workId = workId, state = state)
            val response = annictApolloClient.executeMutation(
                operation = mutation,
                context = "AnnictRepositoryImpl.updateWorkStatus"
            )

            response.throwIfErrors { DomainError.BusinessError.StatusUpdateFailed() }

            Timber.i("作品ステータスを更新しました: workId=$workId, state=$state")
        }

    override suspend fun getWorkDetail(workId: String): Result<WorkDetailQuery.Node?> =
        executeApiRequest("getWorkDetail") {
            Timber.i("作品詳細情報を取得中: workId=$workId")

            val query = WorkDetailQuery(workId = workId)
            val response = annictApolloClient.executeQuery(
                operation = query,
                context = "AnnictRepositoryImpl.getWorkDetail"
            )

            response.throwIfErrors { errors ->
                DomainError.ApiError.GraphQLError("Work detail query failed: $errors")
            }

            val node = response.data?.node
            Timber.i("作品詳細情報を取得しました: workId=$workId")
            node
        }

    override suspend fun getWorkSeriesList(workId: String): Result<WorkSeriesListQuery.Node?> =
        executeApiRequest("getWorkSeriesList") {
            Timber.i("シリーズ情報を取得中: workId=$workId")

            val query = WorkSeriesListQuery(workId = workId)
            val response = annictApolloClient.executeQuery(
                operation = query,
                context = "AnnictRepositoryImpl.getWorkSeriesList"
            )

            response.throwIfErrors { errors ->
                DomainError.ApiError.GraphQLError("Work series list query failed: $errors")
            }

            val node = response.data?.node
            Timber.i("シリーズ情報を取得しました: workId=$workId")
            node
        }

    override suspend fun getLibraryEntries(
        states: List<StatusState>,
        after: String?,
        seasons: List<String>?
    ): Result<LibraryEntriesPage> = executeApiRequest("getLibraryEntries") {
        Timber.i("ライブラリエントリーの取得を開始: states=$states, after=$after, seasons=$seasons")

        val query = com.annict.ViewerLibraryEntriesQuery(
            states = Optional.present(states),
            after = Optional.presentIfNotNull(after),
            seasons = Optional.presentIfNotNull(seasons)
        )
        val response = annictApolloClient.executeQuery(
            operation = query,
            context = "AnnictRepositoryImpl.getLibraryEntries"
        )

        response.throwIfErrors { errors ->
            DomainError.ApiError.GraphQLError("Library entries query failed: $errors")
        }

        val libraryEntries = response.data?.viewer?.libraryEntries
        val entries = libraryEntries?.nodes?.filterNotNull()?.mapNotNull { mapToLibraryEntry(it) } ?: emptyList()
        val pageInfo = libraryEntries?.pageInfo

        Timber.i("ライブラリエントリー取得完了: ${entries.size}件, hasNextPage=${pageInfo?.hasNextPage}")
        LibraryEntriesPage(
            entries = entries,
            hasNextPage = pageInfo?.hasNextPage == true,
            endCursor = pageInfo?.endCursor
        )
    }

    override suspend fun getWorkEpisodes(workId: String): Result<List<Episode>> = executeApiRequest("getWorkEpisodes") {
        Timber.i("エピソード一覧を取得中: workId=$workId")
        val episodes = mutableListOf<Episode>()
        var after: String? = null
        repeat(MAX_EPISODE_PAGES) {
            val response = annictApolloClient.executeQuery(
                operation = WorkEpisodesQuery(workId = workId, after = Optional.presentIfNotNull(after)),
                context = "AnnictRepositoryImpl.getWorkEpisodes"
            )
            response.throwIfErrors { errors ->
                DomainError.ApiError.GraphQLError("Work episodes query failed: $errors")
            }
            val connection = response.data?.node?.onWork?.episodes ?: return@repeat
            connection.nodes?.filterNotNull()?.mapTo(episodes) { node ->
                Episode(
                    id = node.id,
                    number = node.number,
                    numberText = node.numberText,
                    title = node.title,
                    viewerDidTrack = node.viewerDidTrack
                )
            }
            if (!connection.pageInfo.hasNextPage) {
                Timber.i("エピソード一覧を取得しました: workId=$workId, ${episodes.size}件")
                return@executeApiRequest episodes
            }
            after = connection.pageInfo.endCursor
        }
        Timber.w("エピソード一覧が上限に達したため打ち切り: workId=$workId, ${episodes.size}件")
        episodes
    }

    override suspend fun searchWorks(titles: List<String>?, seasons: List<String>?, after: String?): Result<WorksPage> =
        executeApiRequest("searchWorks") {
            Timber.i("作品検索を開始: titles=$titles, seasons=$seasons, after=$after")
            val response = annictApolloClient.executeQuery(
                operation = SearchWorksQuery(
                    titles = Optional.presentIfNotNull(titles),
                    seasons = Optional.presentIfNotNull(seasons),
                    after = Optional.presentIfNotNull(after)
                ),
                context = "AnnictRepositoryImpl.searchWorks"
            )
            response.throwIfErrors { errors ->
                DomainError.ApiError.GraphQLError("Search works query failed: $errors")
            }
            val connection = response.data?.searchWorks
            val works = connection?.nodes?.filterNotNull()?.map { node ->
                Work(
                    id = node.id,
                    title = node.title,
                    seasonName = node.seasonName,
                    seasonYear = node.seasonYear,
                    media = node.media.rawValue,
                    malAnimeId = node.malAnimeId,
                    // 未登録の作品は null が返る
                    viewerStatusState = node.viewerStatusState ?: StatusState.NO_STATE,
                    noEpisodes = node.noEpisodes,
                    image = node.image?.let { image ->
                        WorkImage(
                            recommendedImageUrl = image.recommendedImageUrl,
                            facebookOgImageUrl = image.facebookOgImageUrl
                        )
                    }
                )
            } ?: emptyList()
            Timber.i("作品検索完了: ${works.size}件, hasNextPage=${connection?.pageInfo?.hasNextPage}")
            WorksPage(
                works = works,
                hasNextPage = connection?.pageInfo?.hasNextPage == true,
                endCursor = connection?.pageInfo?.endCursor
            )
        }

    private fun mapToLibraryEntry(node: com.annict.ViewerLibraryEntriesQuery.Node): LibraryEntry? {
        val viewerStatus = node.work.viewerStatusState ?: return null
        val statusState = node.status?.state
        return LibraryEntry(
            id = node.id,
            work = Work(
                id = node.work.id,
                title = node.work.title,
                seasonName = node.work.seasonName,
                seasonYear = node.work.seasonYear,
                media = node.work.media.rawValue,
                malAnimeId = node.work.malAnimeId,
                viewerStatusState = viewerStatus,
                noEpisodes = node.work.noEpisodes,
                image = node.work.image?.let { image ->
                    WorkImage(
                        recommendedImageUrl = image.recommendedImageUrl,
                        facebookOgImageUrl = image.facebookOgImageUrl
                    )
                }
            ),
            nextEpisode = node.nextEpisode?.let { episode ->
                Episode(
                    id = episode.id,
                    number = episode.number,
                    numberText = episode.numberText,
                    title = episode.title
                )
            } ?: firstEpisodeForWannaWatch(statusState, node.work.noEpisodes) {
                node.work.episodes?.nodes?.firstOrNull()
                    ?.let { ep ->
                        Episode(id = ep.id, number = ep.number, numberText = ep.numberText, title = ep.title)
                    }
            },
            statusState = statusState
        )
    }

    /**
     * 共通のAPIリクエスト処理を行うヘルパーメソッド
     * エラーをDomainErrorにマッピングしてResult<T>で返す
     */
    private suspend fun <T> executeApiRequest(operation: String, request: suspend () -> T): Result<T> {
        val token = tokenManager.getAccessToken()
        if (!currentCoroutineContext().isActive) {
            return Result.failure(DomainError.Unknown("処理がキャンセルされました"))
        }
        if (token.isNullOrEmpty()) {
            Timber.w("トークンが未設定: operation=$operation")
            return Result.failure(DomainError.AuthError.InvalidToken())
        }

        return try {
            Result.success(request())
        } catch (e: CancellationException) {
            throw e
        } catch (e: DomainError) {
            Timber.e(e, "[$operation] Domain error")
            Result.failure(e)
        } catch (e: NetworkException) {
            Timber.e(e, "[$operation] Network error")
            Result.failure(mapNetworkException(e))
        } catch (e: ApolloException) {
            val cause = e.cause
            if (cause is NetworkException) {
                Timber.e(e, "[$operation] Network error (via Apollo)")
                Result.failure(mapNetworkException(cause))
            } else {
                Timber.e(e, "[$operation] API error")
                Result.failure(DomainError.ApiError.Unknown(e))
            }
        } catch (e: IOException) {
            Timber.e(e, "[$operation] Network IO error")
            Result.failure(DomainError.NetworkError.NoConnection(e))
        } catch (e: Exception) {
            Timber.e(e, "[$operation] Unexpected error")
            Result.failure(DomainError.Unknown(cause = e))
        }
    }

    private fun mapNetworkException(e: NetworkException): DomainError = when (e) {
        is NetworkException.TimeoutException -> DomainError.NetworkError.Timeout(e)
        is NetworkException.NoNetworkException -> DomainError.NetworkError.NoConnection(e)
        is NetworkException.SecurityException -> DomainError.NetworkError.Unknown(e)
        is NetworkException.UnauthorizedException -> DomainError.AuthError.InvalidToken(e)
        is NetworkException.ServerErrorException -> DomainError.ApiError.ServerError(e)
        is NetworkException.ForbiddenException -> DomainError.ApiError.ClientError(e.code, e)
        is NetworkException.NotFoundException -> DomainError.ApiError.ClientError(e.code, e)
        is NetworkException.RateLimitException -> DomainError.ApiError.ClientError(e.code, e)
        is NetworkException.UnknownHttpException -> DomainError.ApiError.ClientError(e.code, e)
        else -> DomainError.NetworkError.Unknown(e)
    }
}

private inline fun firstEpisodeForWannaWatch(
    statusState: StatusState?,
    noEpisodes: Boolean,
    episodeFetcher: () -> Episode?
): Episode? = if (statusState == StatusState.WANNA_WATCH && !noEpisodes) episodeFetcher() else null

/**
 * GraphQLのエラーがあればログを出して [error] が返すDomainErrorをスローする
 */
private inline fun <D : Operation.Data> ApolloResponse<D>.throwIfErrors(error: (List<Error>?) -> DomainError) {
    if (hasErrors()) {
        Timber.e("GraphQLエラー: $errors")
        throw error(errors)
    }
}
