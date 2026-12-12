/*
 * SPDX-FileCopyrightText: 2026 Aurora OSS (TV adaptation)
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.tv

import com.aurora.gplayapi.model.App
import com.aurora.store.data.mapper.FDroidAppMapper
import com.aurora.store.data.mapper.GitHubAppMapper
import com.aurora.store.data.model.FDroidApp
import com.aurora.store.data.model.GitHubApp

data class FossCategoryRow(
    val title: String,
    val apps: List<App>
)

/**
 * Exact section order and F-Droid package placement from
 * https://github.com/Generator/Awesome-Android-TV-FOSS-Apps.
 */
object AwesomeFossOrder {

    val SECTIONS = listOf(
        "Launcher",
        "Keyboard",
        "App Store",
        "Web Browser",
        "Media Player",
        "Music Player",
        "Streaming - YouTube",
        "Streaming - Movies/TV",
        "Streaming - Anime/Asian Drama/Manga",
        "Streaming - IPTV",
        "Streaming - Self-hosted",
        "Streaming - Twitch",
        "Streaming - Other",
        "File Browser",
        "Download Manager",
        "Connectivity",
        "Remote",
        "Gallery",
        "Notifications",
        "Screen Saver",
        "DNS Proxy",
        "VPN",
        "Capturing",
        "System Utilities",
        "Debloat"
    )

    private val SECTION_INDEX = SECTIONS.withIndex().associate { (index, name) -> name to index }

    /**
     * F-Droid packages listed in Awesome-Android-TV-FOSS-Apps with their exact (section, order).
     * Ensures apps hosted primarily on F-Droid / GitLab still appear in the FOSS rows in order.
     */
    val FDROID_FOSS_ENTRIES: Map<String, Pair<String, Int>> = mapOf(
        "me.efesser.flauncher" to ("Launcher" to 4),
        "com.luncher.launcher" to ("Launcher" to 14),
        "com.aurora.store" to ("App Store" to 24),
        "com.looker.droidify" to ("App Store" to 25),
        "eu.bubu1.fdroidclassic" to ("App Store" to 26),
        "app.flicky" to ("App Store" to 27),
        "com.machiav3lli.fdroid" to ("App Store" to 28),
        "com.brouken.player" to ("Media Player" to 38),
        "org.xbmc.kodi" to ("Media Player" to 39),
        "is.xyz.mpv" to ("Media Player" to 40),
        "org.courville.nova" to ("Media Player" to 42),
        "org.videolan.vlc" to ("Media Player" to 43),
        "org.oxycblt.auxio" to ("Music Player" to 44),
        "com.github.lamarios.clipious" to ("Streaming - YouTube" to 46),
        "org.schabi.newpipe" to ("Streaming - YouTube" to 48),
        "app.smarttube.fdroid" to ("Streaming - YouTube" to 51),
        "github.daneren2005.dsub" to ("Streaming - Self-hosted" to 84),
        "org.jellyfin.androidtv" to ("Streaming - Self-hosted" to 85),
        "com.limelight" to ("Streaming - Other" to 90),
        "com.amaze.filemanager" to ("File Browser" to 92),
        "app.fluffy" to ("File Browser" to 94),
        "org.fossify.filemanager" to ("File Browser" to 95),
        "com.ghostsq.commander" to ("File Browser" to 96),
        "me.zhanghai.android.files" to ("File Browser" to 97),
        "com.voyagerfiles" to ("File Browser" to 100),
        "com.biglybt.android.client" to ("Download Manager" to 101),
        "com.tachibana.downloader" to ("Download Manager" to 103),
        "ru.yourok.torrserve" to ("Download Manager" to 104),
        "org.kde.kdeconnect_tp" to ("Connectivity" to 106),
        "org.localsend.localsend_app" to ("Connectivity" to 108),
        "com.atharok.btremote" to ("Remote" to 109),
        "org.nslabs.ir_blaster" to ("Remote" to 112),
        "com.monuk7735.nope.remote" to ("Remote" to 115),
        "deckers.thibault.aves.libre" to ("Gallery" to 118),
        "dev.clombardo.dnsnet" to ("DNS Proxy" to 124),
        "app.intra" to ("DNS Proxy" to 125),
        "pan.alexander.tordnscrypt.stable" to ("DNS Proxy" to 126),
        "de.blinkt.openvpn" to ("VPN" to 127),
        "ch.protonvpn.android" to ("VPN" to 128),
        "com.github.shadowsocks.tv" to ("VPN" to 129),
        "com.tailscale.ipn" to ("VPN" to 130),
        "com.windscribe.vpn" to ("VPN" to 131),
        "io.github.muntashirakon.AppManager" to ("System Utilities" to 134),
        "com.kgurgul.cpuinfo" to ("System Utilities" to 136),
        "at.bitfire.davdroid" to ("System Utilities" to 137),
        "io.github.sds100.keymapper" to ("System Utilities" to 140),
        "news.androidtv.launchonboot" to ("System Utilities" to 141),
        "com.machiav3lli.backup" to ("System Utilities" to 143),
        "eu.faircode.netguard" to ("System Utilities" to 144),
        "eu.darken.sdmse" to ("System Utilities" to 145),
        "com.termux" to ("System Utilities" to 147)
    )

    private data class OrderedFossItem(
        val section: String,
        val order: Int,
        val app: App
    )

    fun buildSortedFossRows(
        githubApps: List<GitHubApp>,
        fdroidApps: List<FDroidApp>
    ): List<FossCategoryRow> {
        val byPackage = linkedMapOf<String, OrderedFossItem>()

        githubApps
            .filter { it.fossCategory.isNotBlank() }
            .forEach { entry ->
                byPackage[entry.packageName] = OrderedFossItem(
                    section = entry.fossCategory,
                    order = entry.fossOrder,
                    app = GitHubAppMapper.toApp(entry)
                )
            }

        fdroidApps.forEach { entry ->
            if (entry.packageName !in byPackage) {
                val mapped = FDROID_FOSS_ENTRIES[entry.packageName] ?: return@forEach
                byPackage[entry.packageName] = OrderedFossItem(
                    section = mapped.first,
                    order = mapped.second,
                    app = FDroidAppMapper.toApp(entry)
                )
            }
        }

        return byPackage.values
            .groupBy { it.section }
            .entries
            .sortedBy { (section, _) -> SECTION_INDEX[section] ?: Int.MAX_VALUE }
            .map { (section, items) ->
                FossCategoryRow(
                    title = section,
                    apps = items
                        .sortedWith(compareBy<OrderedFossItem> { it.order }.thenBy { it.app.displayName.lowercase() })
                        .map { it.app }
                )
            }
            .filter { it.apps.isNotEmpty() }
    }
}
