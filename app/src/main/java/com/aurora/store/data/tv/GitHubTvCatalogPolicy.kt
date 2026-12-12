/*
 * SPDX-FileCopyrightText: 2026 Corus
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.data.tv

object GitHubTvCatalogPolicy {

    private val CURATED_PACKAGES = setOf(
        "0a5ab48fb3d4d0fa1acbbf5662360d8fd5cc651f9bcdceae3269ac4a26c5dfd5",
        "150d052f0913b53e8285a99b2da6d5082aaad1513b636a30e71a9ef62a4a1b9c",
        "2258b9c2d2d875c826ca7df99930eabd3fedd6daad26b6e4d89461bbb867e749",
        "740f71e852649c0eff87ff4b98e63888121f88be78332b43cfd0d4c1c2ad5acf",
        "99815a346c8a402929d9b04596f64824d4a3064e4a3303366e3ebe3fae992075",
        "app.aura.home",
        "app.couchtv.launcher",
        "app.cyberstream.player",
        "app.flicky",
        "app.fluffy",
        "app.nottilo.launcher",
        "app.tiviate",
        "app.zapitch.tv",
        "b74c76f2fbb0f6dab75f10aa3f9b9166d0849d18d9e868595d472d24bfaad6df",
        "c6c13312d5278bb71deedb3c4cca68269f621dd306b79a8ca78dea4d78e5b854",
        "cc.xdan.aperture",
        "ch.protonvpn.android.reproducible",
        "cn.toside.music.mobile",
        "com.ajit.tvhero",
        "com.amaze.filemanager",
        "com.ambient.tvclock.firetv",
        "com.aniultimatium.tv",
        "com.auroratv.store",
        "com.bansify.browser",
        "com.brouken.player",
        "com.controlx.gbatvplayer",
        "com.developerscoffee.tv.midas",
        "com.dpadninja.blck",
        "com.esamyo.luxurytv",
        "com.example.cctvtv",
        "com.example.wizsync",
        "com.fasthometv.launcher",
        "com.flex.elefin",
        "com.flixclusive",
        "com.gathin.tvhome",
        "com.ghosten.player",
        "com.github.damontecres.wholphin",
        "com.github.kev506.starlight",
        "com.gothwad.launcher",
        "com.hereliesaz.illumera",
        "com.homekey.tv",
        "com.hushtile.home",
        "com.imshakil.bdiptv.tv",
        "com.johncorser.telly",
        "com.jordanadema.nebula",
        "com.kashif.myjlt",
        "com.kgurgul.cpuinfo",
        "com.leanbitlab.ltvL",
        "com.limelight",
        "com.looker.droidify",
        "com.luncher.launcher",
        "com.machiav3lli.backup",
        "com.machiav3lli.fdroid",
        "com.malakaonline.tv7reals",
        "com.maxhayim.shackscreen",
        "com.meow.runtime.python",
        "com.moviesshumtimes.tv",
        "com.music.bitchord.tv",
        "com.neilturner.aerialviews",
        "com.olustiff.app",
        "com.omeda.arc",
        "com.openvista.prototype",
        "com.orion.store",
        "com.phlox.tvwebbrowser",
        "com.raulshma.jellyplay.tv",
        "com.saihgupr.btcontrol",
        "com.secreto.tvcleaner",
        "com.secreto.tvshortcuts",
        "com.sesbyte.sesnet",
        "com.simplekeyboardtv.ime",
        "com.streamnator.app",
        "com.streamvault.app",
        "com.tailscale.ipn",
        "com.thecontract.tv",
        "com.threethan.launcher",
        "com.tvpicker.shim",
        "com.udpfs.app",
        "com.voyagerfiles",
        "com.wasimaster.wmkeyboard",
        "com.windscribe.vpn",
        "d4030081a050a2b5021fcd81aa9686fea7f458a53ffad88e910b223b47b76b60",
        "de.blinkt.openvpn",
        "deckers.thibault.aves.libre",
        "dev.clombardo.dnsnet",
        "dev.glidian.homedeck",
        "dev.glidian.kido",
        "dev.koolest",
        "dev.midnightbeam",
        "dev.plume",
        "dev.tezvizard.launcher",
        "dev.tvremote.apps",
        "eu.darken.sdmse",
        "eu.faircode.netguard",
        "f210dc4342b74fb8287531a9252193850dba16ee935d021dcd9fb4559303af6d",
        "f2876b1527493b74c15145fa99f824951a4d65f62ac60df6cba7dee6f9553201",
        "f50814041b52352cdd12ce8006999a17634f03853577d8be64f8f4697b8f96df",
        "fb422b3eb41344b9ad1e4a02bd48c1e931a67910de4d43a8c0929fb1aac80ffc",
        "github.baigcoder.rivulet",
        "github.dereferencex.prysm",
        "github.dracu_lah.tmplayer",
        "github.ensodai.avalon_media_card",
        "github.llqw0dni.wetube",
        "github.talha_ashraf420.lumen_app",
        "github.varunsalian.debrify",
        "io.gh.reisxd.tizentube.cobalt",
        "io.github.aedev.flow.nightly",
        "io.github.hazymorning.klangbild",
        "io.github.highwindbr.introleap",
        "io.github.lucasclgibson.nimbus",
        "io.github.mehmetemreak.stickhome",
        "io.github.muntashirakon.AppManager",
        "io.github.sds100.keymapper",
        "io.github.wingedpanther.cleanmytv.home",
        "io.mykidstv",
        "is.xyz.mpv",
        "me.zhanghai.android.files",
        "mon.launcher",
        "net.mrowser",
        "nl.giejay.android.tv.immich",
        "org.courville.nova",
        "org.fossify.filemanager",
        "org.jellyfin.androidtv",
        "org.localsend.localsend_app",
        "org.oxycblt.auxio",
        "org.phoenicx.nova",
        "org.schabi.newpipe",
        "org.smarttube.beta",
        "pan.alexander.tordnscrypt",
        "ps.salsa.tvlauncher",
        "ru.yourok.torrserve.silo",
        "space.nicart.watchbox.tv",
        "tv.lounge.launcher",
        "tv.own.owntv",
        "tv.projectivy.plugin.wallpaperprovider.minimalistic",
        "tv.rajra.liquidhome",
        "tvbro.app"
    )

    private val HTML_TAG = Regex("<[^>]+>")

    fun isCurated(packageName: String): Boolean = packageName in CURATED_PACKAGES

    fun displayName(packageName: String, rawName: String): String =
        rawName.trim().ifBlank { packageName }

    fun summary(rawSummary: String): String = stripHtml(rawSummary).trim()

    fun description(rawDescription: String): String = rawDescription.trim()

    fun developerName(rawDeveloper: String): String =
        rawDeveloper.trim().ifBlank { "GitHub community" }

    fun imageUrl(rawUrl: String): String {
        val trimmed = rawUrl.trim()
        return if (trimmed.startsWith("https://") || trimmed.startsWith("file:///android_asset/")) {
            trimmed
        } else {
            ""
        }
    }

    fun highlights(rawHighlights: List<String>): List<String> = rawHighlights
        .map { stripHtml(it).trim() }
        .filter { it.isNotBlank() }

    fun changelog(rawChangelog: String): String = rawChangelog.trim()

    private fun stripHtml(text: String): String = HTML_TAG.replace(text, " ")
}