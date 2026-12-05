/*
 * Copyright (C) 2026 Scrolless
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package com.scrolless.app.accessibility

import com.scrolless.app.R
import com.scrolless.app.core.model.BlockableApp

/** Covers inline videos on Instagram Home without treating photo posts as Reels. */
internal object InstagramFeedScreenDetector : ContentCoverDetector {
    override val app = BlockableApp.REELS
    override val scrollViewId = "android:id/list"
    override val viewIds =
        setOf("feed_tab", "tab_icon", "tab_bar", "action_bar_LinearLayout", scrollViewId, "clips_viewer_view_pager", "video_container")
    override val passThroughTouches = true
    override val titleRes = R.string.instagram_feed_blocked_title
    override val descriptionRes = R.string.instagram_feed_blocked_description

    /**
     * Requires the selected Home tab and the standalone video container. Photo carousels with
     * music use separate carousel video containers; playback-state views alone are not enough.
     * The tab stays available when scrolling hides or removes the Home header.
     * Leaves the full-screen viewer to its existing blocking and DM rules. An occluded video
     * stays covered only while its bounds still match a current cover. Cover every visible
     * video separately so the content between posts remains accessible.
     */
    override fun coverBounds(nodes: List<ContentCoverNode>, activeCoverBounds: List<ContentBounds>): List<ContentBounds> {
        if (!isHomeSelected(nodes)) return emptyList()
        if (nodes.any { it.viewId == "clips_viewer_view_pager" && it.isShown }) return emptyList()
        val viewport = viewport(nodes)
        return nodes.filter { it.viewId == "video_container" }
            .mapNotNull { node ->
                val bounds = if (viewport == null) node.bounds else node.bounds.intersect(viewport)
                bounds.takeIf { it.isVisible && (node.isVisible || it in activeCoverBounds) }
            }.distinct()
    }

    override fun viewport(nodes: List<ContentCoverNode>): ContentBounds? {
        val list = super.viewport(nodes) ?: return null
        val headerBottom = nodes.filter { it.viewId == "action_bar_LinearLayout" && it.isShown }.maxOfOrNull { it.bounds.bottom }
        val tabBarTop = nodes.filter { it.viewId == "tab_bar" && it.isShown }.minOfOrNull { it.bounds.top }
        return list.copy(
            top = maxOf(list.top, headerBottom ?: list.top),
            bottom = minOf(list.bottom, tabBarTop ?: list.bottom),
        )
    }

    private fun isHomeSelected(nodes: List<ContentCoverNode>): Boolean {
        val homeTab = nodes.firstOrNull { it.viewId == "feed_tab" && it.isShown } ?: return false
        return homeTab.isSelected || nodes.any { it.viewId == "tab_icon" && it.isSelected && it.isShown && it.bounds in homeTab.bounds }
    }
}
