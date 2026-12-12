/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.tv

object FDroidTvCatalogPolicy {

    private val CURATED_PACKAGES = setOf(
        // TV-first media clients
        "app.smarttube.fdroid",
        "org.jellyfin.androidtv",
        "ar.kevinroberts.nicotind.tv",
        "net.asksakis.massdroidv2.tv",
        "nl.neerdael.projectmtv",
        "com.mskd.flux",
        "com.alexcantini.blockstv",
        // General media players
        "org.videolan.vlc",
        "com.brouken.player",
        "org.schabi.newpipe",
        "ch.blinkenlights.android.vanilla",
        "code.name.monkey.retromusic",
        "org.juanro.feedtv",
        "com.weenas.castbay",
        // TV utilities
        "app.fluffy",
        "com.luncher.launcher",
        "com.tvlauncher",
        "com.amaze.filemanager",
        "nl.asymmetrics.droidshows",
        "com.redcoracle.episodes",
        // Awesome-Android-TV-FOSS-Apps F-Droid entries
        "me.efesser.flauncher",
        "com.aurora.store",
        "com.looker.droidify",
        "eu.bubu1.fdroidclassic",
        "app.flicky",
        "com.machiav3lli.fdroid",
        "org.xbmc.kodi",
        "is.xyz.mpv",
        "org.courville.nova",
        "org.oxycblt.auxio",
        "com.github.lamarios.clipious",
        "github.daneren2005.dsub",
        "com.limelight",
        "org.fossify.filemanager",
        "com.ghostsq.commander",
        "me.zhanghai.android.files",
        "com.voyagerfiles",
        "com.biglybt.android.client",
        "com.tachibana.downloader",
        "ru.yourok.torrserve",
        "org.kde.kdeconnect_tp",
        "org.localsend.localsend_app",
        "com.atharok.btremote",
        "org.nslabs.ir_blaster",
        "com.monuk7735.nope.remote",
        "deckers.thibault.aves.libre",
        "dev.clombardo.dnsnet",
        "app.intra",
        "pan.alexander.tordnscrypt.stable",
        "de.blinkt.openvpn",
        "ch.protonvpn.android",
        "com.github.shadowsocks.tv",
        "com.tailscale.ipn",
        "com.windscribe.vpn",
        "io.github.muntashirakon.AppManager",
        "com.kgurgul.cpuinfo",
        "at.bitfire.davdroid",
        "io.github.sds100.keymapper",
        "news.androidtv.launchonboot",
        "com.machiav3lli.backup",
        "eu.faircode.netguard",
        "eu.darken.sdmse",
        "com.termux"
    )

    private val NAME_OVERRIDES = mapOf(
        "org.jellyfin.androidtv" to "Jellyfin TV",
        "app.smarttube.fdroid" to "SmartTube"
    )

    private val BLOCKED_ANTI_FEATURES = setOf(
        "KnownVirus",
        "Malware",
        "NSFW",
        "UpstreamNonFree"
    )

    private val HTML_TAG = Regex("<[^>]+>")

    fun isCurated(packageName: String): Boolean = packageName in CURATED_PACKAGES

    fun isAllowed(packageName: String, antiFeatures: Collection<String>): Boolean =
        isCurated(packageName) && antiFeatures.none { it in BLOCKED_ANTI_FEATURES }

    fun isGame(categories: Collection<String>): Boolean =
        categories.any { it.contains("game", ignoreCase = true) }

    fun displayName(packageName: String, rawName: String): String =
        NAME_OVERRIDES[packageName] ?: rawName.trim().ifBlank { packageName }

    fun summary(rawSummary: String): String = stripHtml(rawSummary).trim()

    fun description(rawDescription: String): String = rawDescription.trim()

    fun developerName(rawDeveloper: String): String =
        rawDeveloper.trim().ifBlank { "F-Droid community" }

    private fun stripHtml(text: String): String = HTML_TAG.replace(text, " ")
}
