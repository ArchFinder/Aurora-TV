/*
 * SPDX-FileCopyrightText: 2025 The Calyx Institute
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.aurora.store.compose.ui.preferences

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewWrapper
import com.aurora.extensions.isSAndAbove
import com.aurora.extensions.setAppTheme
import com.aurora.store.R
import com.aurora.store.compose.composable.TopAppBar
import com.aurora.store.compose.preview.ThemePreviewProvider
import com.aurora.store.compose.ui.preferences.network.SingleChoiceDialog
import com.aurora.store.util.AppStyle
import com.aurora.store.util.AppStyleManager
import com.aurora.store.util.LocalAppStyle
import com.aurora.store.util.Preferences
import com.aurora.store.util.Preferences.PREFERENCE_DEFAULT_SELECTED_TAB
import com.aurora.store.util.Preferences.PREFERENCE_DYNAMIC_COLORS
import com.aurora.store.util.Preferences.PREFERENCE_FOR_YOU
import com.aurora.store.util.Preferences.PREFERENCE_FORCE_TV
import com.aurora.store.util.Preferences.PREFERENCE_THEME_STYLE
import com.aurora.store.util.save

@Composable
fun UIPreferenceScreen() {
    ScreenContent()
}

@Composable
private fun ScreenContent() {
    val context = LocalContext.current
    val currentStyle = LocalAppStyle.current
    var selectedAppStyle by remember(currentStyle) { mutableStateOf(currentStyle) }

    val themeEntries = stringArrayResource(R.array.pref_theme_style)
    var themeStyle by remember {
        mutableIntStateOf(Preferences.getInteger(context, PREFERENCE_THEME_STYLE))
    }
    val tabEntries = stringArrayResource(R.array.pref_default_tab)
    var selectedTab by remember {
        mutableIntStateOf(Preferences.getInteger(context, PREFERENCE_DEFAULT_SELECTED_TAB))
    }
    var forYou by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_FOR_YOU, true))
    }
    var forceTv by remember {
        mutableStateOf(Preferences.getBoolean(context, PREFERENCE_FORCE_TV, false))
    }
    var dynamicColors by remember {
        mutableStateOf(
            Preferences.getBoolean(
                context,
                PREFERENCE_DYNAMIC_COLORS,
                Preferences.dynamicColorsDefault
            )
        )
    }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showTabDialog by remember { mutableStateOf(false) }

    if (showThemeDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.pref_ui_theme),
            options = themeEntries.toList(),
            selected = themeStyle,
            onSelect = { index ->
                themeStyle = index
                context.save(PREFERENCE_THEME_STYLE, index)
                setAppTheme(index)
                showThemeDialog = false
            },
            onDismiss = { showThemeDialog = false }
        )
    }

    if (showTabDialog) {
        SingleChoiceDialog(
            title = stringResource(R.string.pref_ui_layout_tab),
            options = tabEntries.toList(),
            selected = selectedTab,
            onSelect = { index ->
                selectedTab = index
                context.save(PREFERENCE_DEFAULT_SELECTED_TAB, index)
                showTabDialog = false
            },
            onDismiss = { showTabDialog = false }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = stringResource(R.string.pref_ui_title)
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier
                .padding(paddingValues)
                .fillMaxSize()
        ) {
            item {
                ListItem(
                    headlineContent = {
                        Text(
                            text = stringResource(R.string.pref_ui_styles),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                )
            }
            item {
                val selectAuroraTv = {
                    selectedAppStyle = AppStyle.AURORA_TV
                    AppStyleManager.applyStyle(context, AppStyle.AURORA_TV)
                }
                ListItem(
                    modifier = Modifier.clickable(onClick = selectAuroraTv),
                    headlineContent = { Text(stringResource(R.string.pref_ui_style_aurora_tv)) },
                    supportingContent = {
                        Text(stringResource(R.string.pref_ui_style_aurora_tv_desc))
                    },
                    trailingContent = {
                        RadioButton(
                            selected = selectedAppStyle == AppStyle.AURORA_TV,
                            onClick = selectAuroraTv
                        )
                    }
                )
            }
            item {
                val selectJio = {
                    selectedAppStyle = AppStyle.JIO
                    AppStyleManager.applyStyle(context, AppStyle.JIO)
                }
                ListItem(
                    modifier = Modifier.clickable(onClick = selectJio),
                    headlineContent = { Text(stringResource(R.string.pref_ui_style_jio)) },
                    supportingContent = {
                        Text(stringResource(R.string.pref_ui_style_jio_desc))
                    },
                    trailingContent = {
                        RadioButton(
                            selected = selectedAppStyle == AppStyle.JIO,
                            onClick = selectJio
                        )
                    }
                )
            }
            item {
                val selectPlayStore = {
                    selectedAppStyle = AppStyle.PLAY_STORE
                    AppStyleManager.applyStyle(context, AppStyle.PLAY_STORE)
                }
                ListItem(
                    modifier = Modifier.clickable(onClick = selectPlayStore),
                    headlineContent = { Text(stringResource(R.string.pref_ui_style_play_store)) },
                    supportingContent = {
                        Text(stringResource(R.string.pref_ui_style_play_store_desc))
                    },
                    trailingContent = {
                        RadioButton(
                            selected = selectedAppStyle == AppStyle.PLAY_STORE,
                            onClick = selectPlayStore
                        )
                    }
                )
            }
            item { HorizontalDivider() }
            item {
                ListItem(headlineContent = { Text(stringResource(R.string.pref_ui_appearance)) })
            }
            item {
                ListItem(
                    modifier = Modifier.clickable { showThemeDialog = true },
                    headlineContent = { Text(stringResource(R.string.pref_ui_theme)) },
                    supportingContent = { Text(themeEntries.getOrElse(themeStyle) { "" }) }
                )
            }
            if (isSAndAbove) {
                item {
                    ListItem(
                        modifier = Modifier.clickable {
                            dynamicColors = !dynamicColors
                            context.save(PREFERENCE_DYNAMIC_COLORS, dynamicColors)
                        },
                        headlineContent = { Text(stringResource(R.string.pref_ui_dynamic_color)) },
                        supportingContent = {
                            Text(stringResource(R.string.pref_ui_dynamic_color_desc))
                        },
                        trailingContent = {
                            Switch(
                                checked = dynamicColors,
                                onCheckedChange = { checked ->
                                    dynamicColors = checked
                                    context.save(PREFERENCE_DYNAMIC_COLORS, checked)
                                }
                            )
                        }
                    )
                }
            }
            item { HorizontalDivider() }
            item {
                ListItem(headlineContent = { Text(stringResource(R.string.pref_ui_layout)) })
            }
            item {
                ListItem(
                    modifier = Modifier.clickable { showTabDialog = true },
                    headlineContent = { Text(stringResource(R.string.pref_ui_layout_tab)) },
                    supportingContent = { Text(tabEntries.getOrElse(selectedTab) { "" }) }
                )
            }
            item { HorizontalDivider() }
            item {
                ListItem(headlineContent = { Text(stringResource(R.string.pref_common_extra)) })
            }
            item {
                ListItem(
                    modifier = Modifier.clickable {
                        forYou = !forYou
                        context.save(PREFERENCE_FOR_YOU, forYou)
                    },
                    headlineContent = { Text(stringResource(R.string.pref_ui_no_for_you)) },
                    supportingContent = { Text(stringResource(R.string.pref_ui_no_for_you_desc)) },
                    trailingContent = {
                        Switch(
                            checked = forYou,
                            onCheckedChange = { checked ->
                                forYou = checked
                                context.save(PREFERENCE_FOR_YOU, checked)
                            }
                        )
                    }
                )
            }
            item {
                ListItem(
                    modifier = Modifier.clickable {
                        forceTv = !forceTv
                        context.save(PREFERENCE_FORCE_TV, forceTv)
                    },
                    headlineContent = { Text(stringResource(R.string.pref_ui_tv_mode)) },
                    supportingContent = {
                        Text(
                            stringResource(
                                if (currentStyle == AppStyle.JIO) {
                                    R.string.pref_ui_jio_mode_desc
                                } else {
                                    R.string.pref_ui_tv_mode_desc
                                }
                            )
                        )
                    },
                    trailingContent = {
                        Switch(
                            checked = forceTv,
                            onCheckedChange = { checked ->
                                forceTv = checked
                                context.save(PREFERENCE_FORCE_TV, checked)
                            }
                        )
                    }
                )
            }
        }
    }
}

@PreviewWrapper(ThemePreviewProvider::class)
@Preview
@Composable
private fun UIPreferenceScreenPreview() {
    ScreenContent()
}
