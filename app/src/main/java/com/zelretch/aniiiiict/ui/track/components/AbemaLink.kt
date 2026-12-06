package com.zelretch.aniiiiict.ui.track.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.core.net.toUri
import timber.log.Timber
import java.net.URLEncoder

/**
 * ABEMA の検索結果画面へのリンク。
 * 放送チャンネルが ABEMA の番組から、作品タイトルで ABEMA を検索した画面を開く。
 */
internal object AbemaLink {
    private const val SEARCH_URL = "https://abema.tv/search?q="

    /** チャンネル名が ABEMA（ABEMAアニメ、AbemaTV など）かどうか */
    fun isAbema(channelName: String): Boolean = channelName.contains("abema", ignoreCase = true)

    /** 作品タイトルで検索する ABEMA の URL */
    fun searchUrl(title: String): String = SEARCH_URL + URLEncoder.encode(title, "UTF-8").replace("+", "%20")

    /** ABEMA の検索結果を開く。ABEMA アプリが入っていればアプリで、なければブラウザで開く */
    fun open(context: Context, title: String) {
        val url = searchUrl(title)
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        } catch (e: ActivityNotFoundException) {
            Timber.w(e, "ABEMA の検索結果を開けない: $url")
            Toast.makeText(context, "開けるアプリが見つかりません", Toast.LENGTH_SHORT).show()
        }
    }
}
