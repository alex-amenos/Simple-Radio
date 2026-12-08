package com.alxnophis.simpleradio.home.ui.composable

import com.alxnophis.simpleradio.home.ui.contract.HomeTab

internal object HomeTags {
    const val TAG_HOME_CONTENT = "home_content"
    const val TAG_HOME_MINI_PLAYER = "home_mini_player"

    fun tabTag(tab: HomeTab): String = "home_tab_${tab.name.lowercase()}"
}
