package com.zelretch.aniiiiict.data.repository

import com.annict.CreateRecordMutation
import com.annict.DeleteRecordMutation
import com.annict.UpdateStatusMutation
import com.annict.ViewerProgramsQuery
import com.annict.ViewerRecordTimestampsQuery
import com.annict.ViewerRecordsQuery
import com.annict.ViewerWatchedWorksQuery
import com.annict.type.StatusState
import com.apollographql.apollo.api.ApolloResponse
import com.apollographql.apollo.api.Error
import com.apollographql.apollo.api.Mutation
import com.apollographql.apollo.api.Query
import com.apollographql.apollo.exception.ApolloNetworkException
import com.benasher44.uuid.Uuid
import com.zelretch.aniiiiict.data.api.AnnictApolloClient
import com.zelretch.aniiiiict.data.auth.AnnictAuthManager
import com.zelretch.aniiiiict.data.auth.TokenManager
import com.zelretch.aniiiiict.data.exception.NetworkException
import com.zelretch.aniiiiict.data.model.Record
import com.zelretch.aniiiiict.domain.error.DomainError
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertInstanceOf
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.io.IOException
import java.time.Instant

@DisplayName("AnnictRepositoryImpl")
class AnnictRepositoryImplTest {

    private lateinit var tokenManager: TokenManager
    private lateinit var authManager: AnnictAuthManager
    private lateinit var annictApolloClient: AnnictApolloClient
    private lateinit var repository: AnnictRepositoryImpl

    @BeforeEach
    fun setup() {
        tokenManager = mockk()
        authManager = mockk()
        annictApolloClient = mockk()
        repository = AnnictRepositoryImpl(tokenManager, authManager, annictApolloClient)
    }

    @Nested
    @DisplayName("isAuthenticatedメソッド")
    inner class IsAuthenticated {

        @Test
        @DisplayName("有効なトークンがある場合trueを返す")
        fun 有効なトークンがある場合trueを返す() = runTest {
            // Given
            coEvery { tokenManager.hasValidToken() } returns true

            // When
            val result = repository.isAuthenticated()

            // Then
            assertTrue(result)
        }

        @Test
        @DisplayName("有効なトークンがない場合falseを返す")
        fun 有効なトークンがない場合falseを返す() = runTest {
            // Given
            coEvery { tokenManager.hasValidToken() } returns false

            // When
            val result = repository.isAuthenticated()

            // Then
            assertFalse(result)
        }
    }

    @Nested
    @DisplayName("getAuthUrlメソッド")
    inner class GetAuthUrl {

        @Test
        @DisplayName("認証URL取得に成功した場合正しいURLを返す")
        fun 認証URL取得に成功した場合正しいURLを返す() = runTest {
            // Given
            val expectedUrl = "https://example.com/auth"
            coEvery { authManager.getAuthorizationUrl() } returns expectedUrl

            // When
            val result = repository.getAuthUrl()

            // Then
            assertEquals(expectedUrl, result)
        }

        @Test
        @DisplayName("認証URL取得に失敗した場合例外をスローする")
        fun 認証URL取得に失敗した場合例外をスローする() = runTest {
            // Given
            val expectedException = RuntimeException("Failed to get auth URL")
            coEvery { authManager.getAuthorizationUrl() } throws expectedException

            // When
            var caughtException: Exception? = null
            try {
                repository.getAuthUrl()
            } catch (e: Exception) {
                caughtException = e
            }

            // Then
            assertEquals(expectedException, caughtException)
        }
    }

    @Nested
    @DisplayName("createRecordメソッド")
    inner class CreateRecord {

        private val episodeId = "123"
        private val workId = "456"

        @Test
        @DisplayName("episodeIdが空の場合falseを返す")
        fun episodeIdが空の場合falseを返す() = runTest {
            // When
            val result = repository.createRecord("", workId)

            // Then
            assertTrue(result.isFailure)
        }

        @Test
        @DisplayName("workIdが空の場合falseを返す")
        fun workIdが空の場合falseを返す() = runTest {
            // When
            val result = repository.createRecord(episodeId, "")

            // Then
            assertTrue(result.isFailure)
        }

        @Test
        @DisplayName("アクセストークンがない場合falseを返す")
        fun アクセストークンがない場合falseを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns null

            // When
            val result = repository.createRecord(episodeId, workId)

            // Then
            assertTrue(result.isFailure)
        }

        @Test
        @DisplayName("API呼び出し成功時にtrueを返す")
        fun API呼び出し成功時にtrueを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val mockResponse = ApolloResponse.Builder(
                operation = CreateRecordMutation(episodeId = episodeId),
                requestUuid = Uuid(1, 1)
            ).data(CreateRecordMutation.Data(createRecord = null)).build()
            coEvery {
                annictApolloClient.executeMutation(
                    any<Mutation<*>>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.createRecord(episodeId, workId)

            // Then
            assertTrue(result.isSuccess)
        }

        @Test
        @DisplayName("API呼び出しがエラーを返す場合falseを返す")
        fun API呼び出しがエラーを返す場合falseを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val mockResponse = ApolloResponse.Builder(
                operation = CreateRecordMutation(episodeId = episodeId),
                requestUuid = Uuid(1, 1)
            ).errors(listOf(Error.Builder(message = "API Error").build())).build()
            coEvery {
                annictApolloClient.executeMutation(
                    any<Mutation<*>>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.createRecord(episodeId, workId)

            // Then
            assertTrue(result.isFailure)
            assertInstanceOf(DomainError.BusinessError.RecordCreationFailed::class.java, result.exceptionOrNull())
        }

        @Test
        @DisplayName("API呼び出しが例外をスローする場合例外が伝播される")
        fun API呼び出しが例外をスローする場合例外が伝播される() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery {
                annictApolloClient.executeMutation(
                    any<Mutation<*>>(),
                    any<String>()
                )
            } throws RuntimeException("Network Error")

            // When
            val result = repository.createRecord(episodeId, workId)

            // Then
            assertTrue(result.isFailure)
        }
    }

    @Nested
    @DisplayName("handleAuthCallbackメソッド")
    inner class HandleAuthCallback {

        private val code = "test_code"

        @Test
        @DisplayName("認証成功時にtrueを返す")
        fun 認証成功時にtrueを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery { authManager.handleAuthorizationCode(code) } returns Result.success(Unit)

            // When
            val result = repository.handleAuthCallback(code)

            // Then
            assertTrue(result.isSuccess)
        }

        @Test
        @DisplayName("認証失敗時にfalseを返す")
        fun 認証失敗時にfalseを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery { authManager.handleAuthorizationCode(code) } returns
                Result.failure(RuntimeException("Auth failed"))

            // When
            val result = repository.handleAuthCallback(code)

            // Then
            assertTrue(result.isFailure)
        }

        @Test
        @DisplayName("認証中に例外が発生した場合falseを返す")
        fun 認証中に例外が発生した場合falseを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery { authManager.handleAuthorizationCode(code) } throws RuntimeException("Network error")

            // When
            val result = repository.handleAuthCallback(code)

            // Then
            assertTrue(result.isFailure)
        }
    }

    @Nested
    @DisplayName("revokeAccessTokenメソッド")
    inner class RevokeAccessToken {

        @Test
        @DisplayName("保存しているトークンを失効させる")
        fun 保存しているトークンを失効させる() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery { authManager.revokeToken("token") } returns Unit

            // When
            val result = repository.revokeAccessToken()

            // Then
            assertTrue(result.isSuccess)
            coVerify(exactly = 1) { authManager.revokeToken("token") }
        }

        @Test
        @DisplayName("トークンがなければ失効リクエストを送らない")
        fun トークンがなければ失効リクエストを送らない() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns null

            // When
            val result = repository.revokeAccessToken()

            // Then
            assertTrue(result.isSuccess)
            coVerify(exactly = 0) { authManager.revokeToken(any()) }
        }

        @Test
        @DisplayName("失効リクエストが失敗したらfailureを返す")
        fun 失効リクエストが失敗したらfailureを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery { authManager.revokeToken("token") } throws IOException("offline")

            // When
            val result = repository.revokeAccessToken()

            // Then
            assertTrue(result.isFailure)
        }
    }

    @Nested
    @DisplayName("getRawProgramsDataメソッド")
    inner class GetRawProgramsData {

        @Test
        @DisplayName("アクセストークンがない場合空のリストをemitする")
        fun アクセストークンがない場合空のリストをemitする() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns null

            // When
            val result = repository.getRawProgramsData()

            // Then
            assertTrue(result.isFailure)
        }

        @Test
        @DisplayName("API呼び出し成功しデータがある場合ノードリストをemitする")
        fun API呼び出し成功しデータがある場合ノードリストをemitする() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val mockResponse = ApolloResponse.Builder(
                operation = ViewerProgramsQuery(),
                requestUuid = Uuid(1, 1)
            ).data(
                ViewerProgramsQuery.Data(
                    viewer = ViewerProgramsQuery.Viewer(
                        programs = ViewerProgramsQuery.Programs(
                            ViewerProgramsQuery.PageInfo("", false),
                            listOf(mockk(relaxed = true))
                        )
                    )
                )
            ).build()
            coEvery {
                annictApolloClient.executeQuery(
                    any<Query<*>>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.getRawProgramsData()

            // Then
            assertTrue(result.isSuccess)
            assertNotEquals(emptyList<ViewerProgramsQuery.Node?>(), result.getOrNull())
        }

        @Test
        @DisplayName("API呼び出しがエラーを返す場合空のリストをemitする")
        fun API呼び出しがエラーを返す場合空のリストをemitする() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val mockResponse = ApolloResponse.Builder(
                operation = ViewerProgramsQuery(),
                requestUuid = Uuid(1, 1)
            ).errors(listOf(Error.Builder(message = "API Error").build())).build()
            coEvery {
                annictApolloClient.executeQuery(
                    any<Query<*>>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.getRawProgramsData()

            // Then
            assertTrue(result.isFailure)
            assertInstanceOf(DomainError.ApiError.GraphQLError::class.java, result.exceptionOrNull())
        }

        @Test
        @DisplayName("API呼び出しが例外をスローする場合空のリストをemitする")
        fun API呼び出しが例外をスローする場合空のリストをemitする() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery {
                annictApolloClient.executeQuery(
                    any<Query<*>>(),
                    any<String>()
                )
            } throws RuntimeException("Network Error")

            // When
            val result = repository.getRawProgramsData()

            // Then
            assertTrue(result.isFailure)
        }

        @Test
        @DisplayName("コルーチンがキャンセルされた場合CancellationExceptionがスローされる")
        fun コルーチンがキャンセルされた場合CancellationExceptionがスローされる() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery {
                annictApolloClient.executeQuery(
                    any<Query<*>>(),
                    any<String>()
                )
            } throws CancellationException("Cancelled")

            // When
            var exceptionThrown = false
            try {
                repository.getRawProgramsData()
            } catch (e: CancellationException) {
                exceptionThrown = true
            }

            // Then
            assertTrue(exceptionThrown)
        }
    }

    @Nested
    @DisplayName("getRecordsメソッド")
    inner class GetRecords {

        @Test
        @DisplayName("アクセストークンがない場合空のPaginatedRecordsを返す")
        fun アクセストークンがない場合空のPaginatedRecordsを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns null

            // When
            val result = repository.getRecords()

            // Then
            assertTrue(result.isFailure)
        }

        @Test
        @DisplayName("API呼び出し成功しデータがある場合変換されたPaginatedRecordsを返す")
        fun API呼び出し成功しデータがある場合変換されたPaginatedRecordsを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val mockResponse = ApolloResponse.Builder(
                operation = ViewerRecordsQuery(),
                requestUuid = Uuid(1, 1)
            ).data(
                ViewerRecordsQuery.Data(
                    viewer = ViewerRecordsQuery.Viewer(
                        records = ViewerRecordsQuery.Records(
                            nodes = listOf(
                                ViewerRecordsQuery.Node(
                                    id = "123",
                                    comment = "",
                                    rating = 1.1,
                                    createdAt = "2020-01-01T00:00:00+09:00",
                                    episode = mockk<ViewerRecordsQuery.Episode>(
                                        relaxed = true
                                    )
                                )
                            ),
                            pageInfo = mockk<ViewerRecordsQuery.PageInfo>(relaxed = true)
                        )
                    )
                )
            ).build()
            coEvery {
                annictApolloClient.executeQuery(
                    any<Query<*>>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.getRecords()

            // Then
            assertTrue(result.isSuccess)
            assertNotEquals(emptyList<Record>(), result.getOrNull()!!.records)
        }

        @Test
        @DisplayName("記録の作品画像URLが変換結果に含まれる")
        fun 記録の作品画像URLが変換結果に含まれる() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val image = mockk<ViewerRecordsQuery.Image> {
                every { recommendedImageUrl } returns "https://example.com/recommended.png"
                every { facebookOgImageUrl } returns "https://example.com/og.png"
            }
            val work = mockk<ViewerRecordsQuery.Work>(relaxed = true) {
                every { id } returns "work1"
                every { title } returns "作品タイトル"
                every { this@mockk.image } returns image
            }
            val episode = mockk<ViewerRecordsQuery.Episode>(relaxed = true) {
                every { this@mockk.work } returns work
            }
            val mockResponse = ApolloResponse.Builder(
                operation = ViewerRecordsQuery(),
                requestUuid = Uuid(1, 1)
            ).data(
                ViewerRecordsQuery.Data(
                    viewer = ViewerRecordsQuery.Viewer(
                        records = ViewerRecordsQuery.Records(
                            nodes = listOf(
                                ViewerRecordsQuery.Node(
                                    id = "123",
                                    comment = "",
                                    rating = null,
                                    createdAt = "2020-01-01T00:00:00+09:00",
                                    episode = episode
                                )
                            ),
                            pageInfo = mockk<ViewerRecordsQuery.PageInfo>(relaxed = true)
                        )
                    )
                )
            ).build()
            coEvery {
                annictApolloClient.executeQuery(
                    any<Query<*>>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.getRecords()

            // Then
            val record = result.getOrNull()!!.records.single()
            assertEquals("https://example.com/og.png", record.work.image?.imageUrl)
        }

        @Test
        @DisplayName("API呼び出しがエラーを返す場合空のPaginatedRecordsを返す")
        fun API呼び出しがエラーを返す場合空のPaginatedRecordsを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val mockResponse = ApolloResponse.Builder(
                operation = ViewerRecordsQuery(),
                requestUuid = Uuid(1, 1)
            ).errors(listOf(Error.Builder(message = "API Error").build())).build()
            coEvery {
                annictApolloClient.executeQuery(
                    any<ViewerRecordsQuery>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.getRecords()

            // Then
            assertTrue(result.isFailure)
            assertInstanceOf(DomainError.BusinessError.RecordsLoadFailed::class.java, result.exceptionOrNull())
        }

        @Test
        @DisplayName("API呼び出しが例外をスローする場合空のPaginatedRecordsを返す")
        fun API呼び出しが例外をスローする場合空のPaginatedRecordsを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery {
                annictApolloClient.executeQuery(
                    any<Query<*>>(),
                    any<String>()
                )
            } throws RuntimeException("Network Error")

            // When
            val result = repository.getRecords()

            // Then
            assertTrue(result.isFailure)
        }
    }

    @Nested
    @DisplayName("getRecordTimestampsメソッド")
    inner class GetRecordTimestamps {

        @Test
        @DisplayName("記録の日時と総数、次ページの情報を返す")
        fun returnsTimestampsAndPageInfo() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val response = ApolloResponse.Builder(
                operation = ViewerRecordTimestampsQuery(),
                requestUuid = Uuid(1, 1)
            ).data(
                ViewerRecordTimestampsQuery.Data(
                    viewer = ViewerRecordTimestampsQuery.Viewer(
                        recordsCount = 250,
                        records = ViewerRecordTimestampsQuery.Records(
                            pageInfo = ViewerRecordTimestampsQuery.PageInfo(endCursor = "c1", hasNextPage = true),
                            nodes = listOf(
                                ViewerRecordTimestampsQuery.Node(id = "r1", createdAt = "2026-01-01T00:30:00+09:00")
                            )
                        )
                    )
                )
            ).build()
            coEvery { annictApolloClient.executeQuery(any<ViewerRecordTimestampsQuery>(), any<String>()) } returns
                response

            // When
            val result = repository.getRecordTimestamps()

            // Then
            val page = result.getOrThrow()
            assertEquals(250, page.totalCount)
            assertEquals("r1", page.timestamps.single().id)
            assertEquals(Instant.parse("2025-12-31T15:30:00Z"), page.timestamps.single().createdAt)
            assertTrue(page.hasNextPage)
            assertEquals("c1", page.endCursor)
        }

        @Test
        @DisplayName("APIがエラーを返したら RecordsLoadFailed で失敗する")
        fun failsWhenApiReturnsErrors() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val response = ApolloResponse.Builder(
                operation = ViewerRecordTimestampsQuery(),
                requestUuid = Uuid(1, 1)
            ).errors(listOf(Error.Builder(message = "API Error").build())).build()
            coEvery { annictApolloClient.executeQuery(any<ViewerRecordTimestampsQuery>(), any<String>()) } returns
                response

            // When
            val result = repository.getRecordTimestamps()

            // Then
            assertInstanceOf(DomainError.BusinessError.RecordsLoadFailed::class.java, result.exceptionOrNull())
        }
    }

    @Nested
    @DisplayName("getWatchedWorksメソッド")
    inner class GetWatchedWorks {

        @Test
        @DisplayName("「見た」の作品と見たにした日時を返し、日時の分からない作品は外す")
        fun returnsWatchedWorks() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val response = ApolloResponse.Builder(
                operation = ViewerWatchedWorksQuery(),
                requestUuid = Uuid(1, 1)
            ).data(
                ViewerWatchedWorksQuery.Data(
                    viewer = ViewerWatchedWorksQuery.Viewer(
                        watchedCount = 2,
                        libraryEntries = ViewerWatchedWorksQuery.LibraryEntries(
                            pageInfo = ViewerWatchedWorksQuery.PageInfo(endCursor = "c1", hasNextPage = false),
                            nodes = listOf(
                                ViewerWatchedWorksQuery.Node(
                                    work = ViewerWatchedWorksQuery.Work(id = "w1"),
                                    status = ViewerWatchedWorksQuery.Status(createdAt = "2026-01-01T00:30:00+09:00")
                                ),
                                ViewerWatchedWorksQuery.Node(
                                    work = ViewerWatchedWorksQuery.Work(id = "w2"),
                                    status = null
                                )
                            )
                        )
                    )
                )
            ).build()
            coEvery { annictApolloClient.executeQuery(any<ViewerWatchedWorksQuery>(), any<String>()) } returns
                response

            // When
            val result = repository.getWatchedWorks()

            // Then
            val page = result.getOrThrow()
            assertEquals(2, page.totalCount)
            assertEquals("w1", page.works.single().workId)
            assertEquals(Instant.parse("2025-12-31T15:30:00Z"), page.works.single().watchedAt)
            assertFalse(page.hasNextPage)
        }

        @Test
        @DisplayName("APIがエラーを返したら RecordsLoadFailed で失敗する")
        fun failsWhenApiReturnsErrors() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val response = ApolloResponse.Builder(
                operation = ViewerWatchedWorksQuery(),
                requestUuid = Uuid(1, 1)
            ).errors(listOf(Error.Builder(message = "API Error").build())).build()
            coEvery { annictApolloClient.executeQuery(any<ViewerWatchedWorksQuery>(), any<String>()) } returns
                response

            // When
            val result = repository.getWatchedWorks()

            // Then
            assertInstanceOf(DomainError.BusinessError.RecordsLoadFailed::class.java, result.exceptionOrNull())
        }
    }

    @Nested
    @DisplayName("deleteRecordメソッド")
    inner class DeleteRecord {

        private val recordId = "record123"

        @Test
        @DisplayName("アクセストークンがない場合falseを返す")
        fun アクセストークンがない場合falseを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns null

            // When
            val result = repository.deleteRecord(recordId)

            // Then
            assertTrue(result.isFailure)
        }

        @Test
        @DisplayName("API呼び出し成功時にtrueを返す")
        fun API呼び出し成功時にtrueを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val mockResponse = ApolloResponse.Builder(
                operation = DeleteRecordMutation(recordId = recordId),
                requestUuid = Uuid(1, 1)
            ).data(DeleteRecordMutation.Data(deleteRecord = null)).build()
            coEvery {
                annictApolloClient.executeMutation(
                    any<Mutation<*>>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.deleteRecord(recordId)

            // Then
            assertTrue(result.isSuccess)
        }

        @Test
        @DisplayName("API呼び出しがエラーを返す場合falseを返す")
        fun API呼び出しがエラーを返す場合falseを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val mockResponse = ApolloResponse.Builder(
                operation = DeleteRecordMutation(recordId = recordId),
                requestUuid = Uuid(1, 1)
            ).errors(listOf(Error.Builder(message = "API Error").build())).build()
            coEvery {
                annictApolloClient.executeMutation(
                    any<Mutation<*>>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.deleteRecord(recordId)

            // Then
            assertTrue(result.isFailure)
            assertInstanceOf(DomainError.BusinessError.RecordDeletionFailed::class.java, result.exceptionOrNull())
        }

        @Test
        @DisplayName("API呼び出しが例外をスローする場合falseを返す")
        fun API呼び出しが例外をスローする場合falseを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery {
                annictApolloClient.executeMutation(
                    any<Mutation<*>>(),
                    any<String>()
                )
            } throws RuntimeException("Network Error")

            // When
            val result = repository.deleteRecord(recordId)

            // Then
            assertTrue(result.isFailure)
        }
    }

    @Nested
    @DisplayName("updateWorkViewStatusメソッド")
    inner class UpdateWorkViewStatus {

        private val workId = "work123"
        private val status = StatusState.WATCHING

        @Test
        @DisplayName("アクセストークンがない場合falseを返す")
        fun アクセストークンがない場合falseを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns null

            // When
            val result = repository.updateWorkViewStatus(workId, status)

            // Then
            assertTrue(result.isFailure)
        }

        @Test
        @DisplayName("API呼び出し成功時にtrueを返す")
        fun API呼び出し成功時にtrueを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val mockResponse = ApolloResponse.Builder(
                operation = UpdateStatusMutation(workId = workId, state = status),
                requestUuid = Uuid(1, 1)
            ).data(UpdateStatusMutation.Data(updateStatus = null)).build()
            coEvery {
                annictApolloClient.executeMutation(
                    any<Mutation<*>>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.updateWorkViewStatus(workId, status)

            // Then
            assertTrue(result.isSuccess)
        }

        @Test
        @DisplayName("API呼び出しがエラーを返す場合falseを返す")
        fun API呼び出しがエラーを返す場合falseを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val mockResponse = ApolloResponse.Builder(
                operation = UpdateStatusMutation(workId = workId, state = status),
                requestUuid = Uuid(1, 1)
            ).errors(listOf(Error.Builder(message = "API Error").build())).build()
            coEvery {
                annictApolloClient.executeMutation(
                    any<Mutation<*>>(),
                    any<String>()
                )
            } returns mockResponse

            // When
            val result = repository.updateWorkViewStatus(workId, status)

            // Then
            assertTrue(result.isFailure)
            assertInstanceOf(DomainError.BusinessError.StatusUpdateFailed::class.java, result.exceptionOrNull())
        }

        @Test
        @DisplayName("API呼び出しが例外をスローする場合falseを返す")
        fun API呼び出しが例外をスローする場合falseを返す() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery {
                annictApolloClient.executeMutation(
                    any<Mutation<*>>(),
                    any<String>()
                )
            } throws RuntimeException("Network Error")

            // When
            val result = repository.updateWorkViewStatus(workId, status)

            // Then
            assertTrue(result.isFailure)
        }
    }

    @Nested
    @DisplayName("ネットワークエラーのハンドリング")
    inner class NetworkErrorHandling {

        @Test
        @DisplayName("NetworkException.TimeoutExceptionがDomainError.NetworkError.Timeoutにマッピングされる")
        fun タイムアウト例外がNetworkErrorTimeoutにマッピングされる() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery {
                annictApolloClient.executeQuery(any<Query<*>>(), any<String>(), any())
            } throws NetworkException.TimeoutException("timeout")

            // When
            val result = repository.getRawProgramsData()

            // Then
            assertTrue(result.isFailure)
            assertInstanceOf(DomainError.NetworkError.Timeout::class.java, result.exceptionOrNull())
        }

        @Test
        @DisplayName("NetworkException.NoNetworkExceptionがDomainError.NetworkError.NoConnectionにマッピングされる")
        fun 未接続例外がNetworkErrorNoConnectionにマッピングされる() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery {
                annictApolloClient.executeQuery(any<Query<*>>(), any<String>(), any())
            } throws NetworkException.NoNetworkException("no network")

            // When
            val result = repository.getRawProgramsData()

            // Then
            assertTrue(result.isFailure)
            assertInstanceOf(DomainError.NetworkError.NoConnection::class.java, result.exceptionOrNull())
        }

        @Test
        @DisplayName("NetworkException.ServerErrorExceptionがDomainError.ApiError.ServerErrorにマッピングされる")
        fun サーバーエラー例外がApiErrorServerErrorにマッピングされる() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery {
                annictApolloClient.executeQuery(any<Query<*>>(), any<String>(), any())
            } throws NetworkException.ServerErrorException(500, null, "server error")

            // When
            val result = repository.getRawProgramsData()

            // Then
            assertTrue(result.isFailure)
            assertInstanceOf(DomainError.ApiError.ServerError::class.java, result.exceptionOrNull())
        }

        @Test
        @DisplayName("NetworkException.UnauthorizedExceptionがDomainError.AuthError.InvalidTokenにマッピングされる")
        fun 認証エラー例外がAuthErrorInvalidTokenにマッピングされる() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            coEvery {
                annictApolloClient.executeQuery(any<Query<*>>(), any<String>(), any())
            } throws NetworkException.UnauthorizedException(401, null, "unauthorized")

            // When
            val result = repository.getRawProgramsData()

            // Then
            assertTrue(result.isFailure)
            assertInstanceOf(DomainError.AuthError.InvalidToken::class.java, result.exceptionOrNull())
        }

        @Test
        @DisplayName("ApolloExceptionの原因がNetworkExceptionの場合適切なDomainErrorにマッピングされる")
        fun Apollo経由のNetworkExceptionが適切にマッピングされる() = runTest {
            // Given
            coEvery { tokenManager.getAccessToken() } returns "token"
            val networkCause = NetworkException.TimeoutException("timeout")
            coEvery {
                annictApolloClient.executeQuery(any<Query<*>>(), any<String>(), any())
            } throws ApolloNetworkException("apollo network error", networkCause)

            // When
            val result = repository.getRawProgramsData()

            // Then
            assertTrue(result.isFailure)
            assertInstanceOf(DomainError.NetworkError.Timeout::class.java, result.exceptionOrNull())
        }
    }
}
