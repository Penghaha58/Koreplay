package com.github.tvbox.osc.mobile.ext.thunder

import com.github.tvbox.osc.mobile.extension.ExtensionRegistry
import com.github.tvbox.osc.mobile.extension.MobileExtension
import com.github.tvbox.osc.mobile.extension.PlayUrlResolver
import com.github.tvbox.osc.util.thunder.Thunder
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/**
 * 迅雷扩展：把 `tvbox-torrent:N` / `tvbox-oth:N` 交给迅雷内核，
 * 等它起好本地 http 流后把地址回给界面插件。
 */
class PluginEntry : MobileExtension {
    override fun register(registry: ExtensionRegistry) {
        registry.registerFeature(PlayUrlResolver::class.java, ThunderResolver)
    }
}

private object ThunderResolver : PlayUrlResolver {
    override suspend fun resolve(url: String): String? = withTimeoutOrNull(90_000L) {
        suspendCancellableCoroutine { continuation ->
            val callback = object : Thunder.ThunderCallback {
                override fun status(code: Int, info: String) {
                    if (continuation.isActive) continuation.resume(null)
                }

                override fun list(urlMap: MutableMap<Int, String>?) {
                    // 选集列表在详情页阶段已经由宿主处理，这里只需要 play 回调
                }

                override fun play(url: String) {
                    if (continuation.isActive) continuation.resume(url)
                }
            }
            val started = runCatching { Thunder.play(url, callback) }.getOrDefault(false)
            if (!started && continuation.isActive) continuation.resume(null)
        }
    }
}
