package com.alxnophis.simpleradio.radioplayer.playback.car

import android.content.Context
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader

/** Puts [content] in Coil's disk cache, as a finished download would. */
@OptIn(ExperimentalCoilApi::class)
internal fun cacheLogo(
    context: Context,
    url: String,
    content: String = "logo",
) {
    val cache = checkNotNull(context.imageLoader.diskCache)
    val editor = checkNotNull(cache.openEditor(url))
    editor.data.toFile().writeText(content)
    editor.metadata.toFile().writeText("")
    editor.commit()
}
