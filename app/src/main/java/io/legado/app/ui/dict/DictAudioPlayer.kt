package io.legado.app.ui.dict

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/**
 * 词典发音：直接流式播放规则给出的音频地址（有道 `dictvoice`）。
 *
 * 约束：
 * - 只接受 http(s) 地址（由 [DictArticleParser] 把关），避免规则触发本地文件读取；
 * - 任何一步失败都必须释放已创建的 [MediaPlayer]，同一时刻只保留一个实例；
 * - 播放结束/出错/组合销毁都走 [release]，可重复调用。
 */
class DictAudioPlayer {

    private var player: MediaPlayer? = null

    fun play(url: String, onError: () -> Unit) {
        release()
        val created = MediaPlayer()
        val started = runCatching {
            created.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            created.setDataSource(url)
            created.setOnPreparedListener { prepared ->
                runCatching { prepared.start() }.onFailure { failAndRelease(created, onError) }
            }
            created.setOnCompletionListener { releaseInstance(created) }
            created.setOnErrorListener { _, _, _ ->
                failAndRelease(created, onError)
                true
            }
            created.prepareAsync()
        }
        if (started.isFailure) {
            // setDataSource/prepare 同步抛错时 created 还没有被收进 player 字段，必须单独释放
            runCatching { created.release() }
            onError()
            return
        }
        player = created
    }

    fun release() {
        player?.let(::releaseInstance)
        player = null
    }

    private fun failAndRelease(target: MediaPlayer, onError: () -> Unit) {
        releaseInstance(target)
        onError()
    }

    /** 只释放指定实例，避免旧回调把新一次播放的实例误杀。 */
    private fun releaseInstance(target: MediaPlayer) {
        if (player === target) player = null
        runCatching { if (target.isPlaying) target.stop() }
        runCatching { target.reset() }
        runCatching { target.release() }
    }
}

/** 组合内获取一个与当前组合生命周期绑定的发音播放器。 */
@Composable
fun rememberDictAudioPlayer(): DictAudioPlayer {
    val player = remember { DictAudioPlayer() }
    DisposableEffect(player) {
        onDispose { player.release() }
    }
    return player
}
