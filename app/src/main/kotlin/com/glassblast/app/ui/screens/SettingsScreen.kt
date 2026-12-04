package com.glassblast.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ExitToApp
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.glassblast.app.audio.HapticStrength
import com.glassblast.app.audio.LocalGlassHaptics
import com.glassblast.app.game.GameViewModel
import com.glassblast.app.game.UiState
import com.glassblast.app.ui.components.GlassCard
import com.glassblast.app.ui.components.GlassDivider
import com.glassblast.app.ui.components.GlassModal
import com.glassblast.app.ui.components.GlassPrimaryButton
import com.glassblast.app.ui.components.GlassSecondaryButton
import com.glassblast.app.ui.components.GlassToggleRow
import com.glassblast.app.ui.components.SectionTitle
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.auroraBackground
import com.glassblast.app.ui.theme.glassPanelFill

/**
 * Settings, laid out as the latest edition lays it out: a "Preferences" eyebrow over the
 * "Settings" title, then one card per group of switches, then the offline promise.
 *
 * Every switch here does something real and immediately visible, which is the only reason
 * to show a switch at all. Sound effects and music are separate because they are separate
 * players; motion reduction actually replaces the animations; the facet-symbol switch
 * actually adds a shape cue to every colour. The theme choice at the end is the one group
 * the export does not draw — a settings screen without it would lose the light palette.
 */
@Composable
fun SettingsScreen(ui: UiState, viewModel: GameViewModel, onExit: () -> Unit = {}) {
    val palette = GlassTheme.palette
    val stored = ui.stored
    // The selector below demonstrates the strength it selects, on the same engine as gameplay.
    val haptics = LocalGlassHaptics.current
    var confirmExit by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .auroraBackground(palette)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = GlassSpacing.pageMargin, vertical = GlassSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(GlassSpacing.lg),
        ) {
        ScreenHeader(
            label = "Preferences",
            title = "Settings",
            onBack = { viewModel.goHome() },
        )

        SettingsGroup(title = "Audio & Tactile") {
            GlassToggleRow(
                title = "Crystal SFX",
                subtitle = "Glass chimes & shatter resonance",
                checked = stored.soundEnabled,
                onCheckedChange = viewModel::setSound,
            )
            GlassDivider()
            GlassToggleRow(
                title = "Ambient Music",
                subtitle = "Heavenly Loop · calm night track",
                checked = stored.musicEnabled,
                onCheckedChange = viewModel::setMusic,
            )
            GlassDivider()
            GlassToggleRow(
                title = "Haptic Feedback",
                subtitle = "Ticks, impacts & celebrations",
                checked = stored.hapticsEnabled,
                onCheckedChange = {
                    viewModel.setHaptics(it)
                    // Answer the press at once, before the stored value comes back.
                    haptics?.enabled = it
                    if (it) haptics?.tap()
                },
            )
            GlassDivider()
            // The four strengths, the same four the gameplay quick switch obeys.
            Column(modifier = Modifier.padding(top = GlassSpacing.xs, bottom = GlassSpacing.sm)) {
                Text(
                    text = "Haptic strength",
                    style = GlassTheme.type.titleSmall,
                    color = palette.onSurface,
                )
                Text(
                    text = if (stored.hapticsEnabled) {
                        "How firm every tick feels"
                    } else {
                        "Haptics are off — the level is kept for when you switch them back"
                    },
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                Row(horizontalArrangement = Arrangement.spacedBy(GlassSpacing.xs)) {
                    for (level in HapticStrength.entries) {
                        StrengthChoice(
                            level = level,
                            selected = stored.hapticStrength == level.ordinal,
                            enabled = stored.hapticsEnabled,
                            onSelect = {
                                viewModel.setHapticStrength(level.ordinal)
                                // Demonstrate the level just chosen, rather than the stored
                                // one that has not come back yet: a firmer level is felt as
                                // a firmer press, which is what makes the four readable.
                                haptics?.strength = level
                                haptics?.place()
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }

        SettingsGroup(title = "Accessibility") {
            GlassToggleRow(
                title = "Block Facet Symbols",
                subtitle = "Colorblind-safe geometric marks",
                checked = stored.facetSymbols,
                onCheckedChange = viewModel::setFacetSymbols,
            )
            GlassDivider()
            GlassToggleRow(
                title = "Reduce Motion",
                subtitle = "Soften shatter & particle glow",
                checked = stored.reducedMotion,
                onCheckedChange = viewModel::setReducedMotion,
            )
            GlassDivider()
            GlassToggleRow(
                title = "Left-handed layout",
                subtitle = "Mirrors the dock controls",
                checked = stored.leftHanded,
                onCheckedChange = viewModel::setLeftHanded,
            )
        }

        SettingsGroup(title = "Appearance") {
            Column(modifier = Modifier.padding(top = GlassSpacing.sm)) {
                Row(horizontalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
                    ThemeChoice("Follow system", -1, stored.themeChoice, viewModel::setTheme)
                    ThemeChoice("Light", 0, stored.themeChoice, viewModel::setTheme)
                    ThemeChoice("Dark", 1, stored.themeChoice, viewModel::setTheme)
                }
            }
        }

        SettingsGroup(title = "Learn to play") {
            Column(modifier = Modifier.padding(top = GlassSpacing.sm)) {
                GlassSecondaryButton(
                    label = "Replay tutorial",
                    onClick = { viewModel.openTutorial() },
                )
            }
        }

        SettingsGroup(title = "Session") {
            Column(modifier = Modifier.padding(top = GlassSpacing.sm)) {
                // The way out of the game, where a player looks for it rather than on the
                // board. It asks first, and the sheet says that nothing is lost.
                GlassSecondaryButton(
                    label = "Exit Glass Blast",
                    icon = Icons.Rounded.ExitToApp,
                    onClick = { confirmExit = true },
                )
            }
        }

        SettingsGroup(title = "About") {
            Text(
                text = "Glass Blast runs entirely on this device. No account, no connection, " +
                    "no advertising, and no generated sequence designed to make you lose.",
                style = GlassTheme.type.bodySmall,
                color = palette.onSurfaceVariant,
                modifier = Modifier.padding(top = GlassSpacing.xs),
            )
        }

        Text(
            text = "Glass Blast v2.0 · 100% Offline · Zero Ads",
            style = GlassTheme.type.labelSmall,
            color = palette.onSurface,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = GlassSpacing.sm, bottom = GlassSpacing.xl),
        )
        }

        if (confirmExit) {
            GlassModal(onDismiss = { confirmExit = false }) {
                Text(
                    text = "Exit Glass Blast?",
                    style = GlassTheme.type.title,
                    color = palette.onSurface,
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                Text(
                    text = "Every move is saved as you play, so the game picks up exactly " +
                        "where you leave it next time.",
                    style = GlassTheme.type.bodySmall,
                    color = palette.onSurfaceVariant,
                )
                Spacer(Modifier.height(GlassSpacing.lg))
                GlassPrimaryButton(
                    label = "Exit game",
                    icon = Icons.Rounded.ExitToApp,
                    onClick = {
                        confirmExit = false
                        onExit()
                    },
                )
                Spacer(Modifier.height(GlassSpacing.sm))
                GlassSecondaryButton(
                    label = "Keep playing",
                    onClick = { confirmExit = false },
                )
            }
        }
    }
}

/** One headed card: section title above, hairline-separated rows inside. */
@Composable
private fun SettingsGroup(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(GlassSpacing.sm)) {
        SectionTitle(title)
        GlassCard(content = content)
    }
}

@Composable
private fun ThemeChoice(
    label: String,
    value: Int,
    current: Int,
    onSelect: (Int) -> Unit,
) {
    val palette = GlassTheme.palette
    val selected = current == value
    Column(
        // One fill of the theme's own colour, with no border and no second shape on top.
        modifier = Modifier
            .background(
                if (selected) palette.primaryContainer else glassPanelFill(palette),
                CircleShape,
            )
            .clickable { onSelect(value) }
            .padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = label,
            style = GlassTheme.type.labelSmall,
            color = if (selected) palette.onPrimaryContainer else palette.onSurfaceVariant,
        )
    }
}


/**
 * One of the four haptic strengths.
 *
 * The same capsule as the theme choice above it: one fill, no rim, the selected level in the
 * accent. It is drawn dimmer while haptics are off, because the level has no effect until they
 * are switched back on — and it is still selectable, so the preference can be set first.
 */
@Composable
private fun StrengthChoice(
    level: HapticStrength,
    selected: Boolean,
    enabled: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = GlassTheme.palette
    Column(
        modifier = modifier
            .background(
                if (selected) palette.primaryContainer else glassPanelFill(palette),
                CircleShape,
            )
            .clickable { onSelect() }
            .padding(horizontal = GlassSpacing.xs, vertical = GlassSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = level.label,
            style = GlassTheme.type.labelSmall.copy(fontSize = 10.sp),
            color = when {
                selected -> palette.onPrimaryContainer
                !enabled -> palette.outline
                else -> palette.onSurfaceVariant
            },
            maxLines = 1,
        )
    }
}
