package com.zelretch.aniiiiict.ui.track.components

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test

@DisplayName("AbemaLink")
class AbemaLinkTest {

    @Nested
    @DisplayName("isAbema")
    inner class IsAbema {

        @Test
        @DisplayName("ABEMA系のチャンネル名は大文字小文字を問わずtrue")
        fun abemaChannels() {
            assertTrue(AbemaLink.isAbema("ABEMA"))
            assertTrue(AbemaLink.isAbema("ABEMAアニメ"))
            assertTrue(AbemaLink.isAbema("AbemaTV"))
        }

        @Test
        @DisplayName("ABEMA以外のチャンネル名はfalse")
        fun otherChannels() {
            assertFalse(AbemaLink.isAbema("テレビ東京"))
            assertFalse(AbemaLink.isAbema("dアニメストア"))
        }
    }

    @Nested
    @DisplayName("searchUrl")
    inner class SearchUrl {

        @Test
        @DisplayName("作品タイトルをURLエンコードして検索URLにする")
        fun encodesTitle() {
            assertEquals(
                "https://abema.tv/search?q=%E3%81%A6%E3%81%99%E3%81%A8",
                AbemaLink.searchUrl("てすと")
            )
        }

        @Test
        @DisplayName("空白は%20、記号もエンコードする")
        fun encodesSpacesAndSymbols() {
            assertEquals(
                "https://abema.tv/search?q=Re%3AZero%20%26%202nd",
                AbemaLink.searchUrl("Re:Zero & 2nd")
            )
        }
    }
}
