package com.glassblast.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.glassblast.app.ui.theme.GlassMotion
import com.glassblast.app.ui.theme.GlassRadii
import com.glassblast.app.ui.theme.GlassSpacing
import com.glassblast.app.ui.theme.GlassTheme
import com.glassblast.app.ui.theme.glassPanelFill
import com.glassblast.app.ui.theme.glassPanelRim
import com.glassblast.app.ui.theme.glassCtaBrush
import com.glassblast.app.ui.theme.glassModalFill
import com.glassblast.app.ui.theme.glassModalScrim
import com.glassblast.app.ui.theme.glassPillBrush

/**
 * The shared component inventory from the engineering handoff.
 *
 * Every control here is a real, working control — a press state that scales, a role for
 * TalkBack, a disabled state that says why. Nothing is a painted mock-up.
 */

@Composable
fun GlassPrimaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    /** Drawn art before the label, for the jewel glyphs the latest export uses. */
    leading: (@Composable () -> Unit)? = null,
) {
    val palette = GlassTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(GlassMotion.StateChangeMs),
        label = "primary-press",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .scale(scale)
            // The export's purple-cta: a lilac glow under the primary action.
            .shadow(
                elevation = if (enabled) 16.dp else 0.dp,
                shape = CircleShape,
                ambientColor = palette.secondary,
                spotColor = palette.primary,
            )
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        shape = CircleShape,
        color = Color.Transparent,
        border = null,
    ) {
        Box(
            modifier = Modifier.background(
                brush = if (enabled) glassCtaBrush(palette) else SolidColor(palette.surfaceHighest),
                shape = CircleShape,
            ),
        ) {
            // The export's top gloss: the upper 44% of the capsule catching the light.
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 10.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.28f),
                            Color.White.copy(alpha = 0.08f),
                            Color.Transparent,
                        ),
                        startY = 2.dp.toPx(),
                        endY = size.height * 0.44f,
                    ),
                    topLeft = Offset(inset, 2.dp.toPx()),
                    size = Size(
                        (size.width - inset * 2f).coerceAtLeast(1f),
                        size.height * 0.44f,
                    ),
                    cornerRadius = CornerRadius(size.height * 0.22f, size.height * 0.22f),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick,
                    )
                    .padding(horizontal = GlassSpacing.xl, vertical = GlassSpacing.md),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(GlassSpacing.sm))
                }
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (enabled) palette.onPrimary else palette.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(GlassSpacing.sm))
                }
                Text(
                    text = label,
                    style = GlassTheme.type.titleSmall,
                    color = if (enabled) Color.White else palette.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
fun GlassSecondaryButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    /** Drawn art before the label, for the jewel glyphs the export uses. */
    leading: (@Composable () -> Unit)? = null,
) {
    val palette = GlassTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.98f else 1f,
        animationSpec = tween(GlassMotion.StateChangeMs),
        label = "secondary-press",
    )

    Surface(
        modifier = modifier
            .scale(scale)
            .semantics {
                role = Role.Button
                contentDescription = label
            },
        shape = CircleShape,
        color = Color.Transparent,
        border = null,
    ) {
        Box(
            modifier = Modifier.background(brush = glassPillBrush(palette), shape = CircleShape),
        ) {
            // The export's pill gloss: the upper 38% catching the light.
            Canvas(modifier = Modifier.matchParentSize()) {
                val inset = 10.dp.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.18f),
                            Color.White.copy(alpha = 0.02f),
                        ),
                        startY = 2.dp.toPx(),
                        endY = size.height * 0.38f,
                    ),
                    topLeft = Offset(inset, 2.dp.toPx()),
                    size = Size(
                        (size.width - inset * 2f).coerceAtLeast(1f),
                        size.height * 0.38f,
                    ),
                    cornerRadius = CornerRadius(size.height * 0.2f, size.height * 0.2f),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        enabled = enabled,
                        role = Role.Button,
                        onClick = onClick,
                    )
                    .padding(horizontal = GlassSpacing.xl, vertical = GlassSpacing.sm),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (leading != null) {
                    leading()
                    Spacer(Modifier.width(GlassSpacing.sm))
                }
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = palette.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(GlassSpacing.sm))
                }
                Text(
                    text = label,
                    style = GlassTheme.type.label,
                    color = if (enabled) palette.onSurface else palette.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val palette = GlassTheme.palette
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = tween(GlassMotion.StateChangeMs),
        label = "icon-press",
    )
    // Bind the label to a differently named local first: inside `semantics { }` the receiver
    // also has a `contentDescription` property, and assigning one to the other by simple name
    // reads the receiver's getter, which throws.
    val label = contentDescription

    Surface(
        modifier = modifier
            .size(48.dp)
            .scale(scale)
            // A coloured glow of the button's own light, rather than a white drop shadow.
            .shadow(
                elevation = 6.dp,
                shape = CircleShape,
                ambientColor = palette.primary,
                spotColor = palette.secondary,
            )
            .semantics {
                role = Role.Button
                this.contentDescription = label
            },
        shape = CircleShape,
        color = if (active) palette.primaryContainer else glassPanelFill(palette),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = interaction,
                    indication = null,
                    enabled = enabled,
                    role = Role.Button,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = when {
                    !enabled -> palette.outline
                    active -> palette.onPrimaryContainer
                    else -> palette.onSurface
                },
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val palette = GlassTheme.palette
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(GlassRadii.lg),
                ambientColor = palette.primary,
                spotColor = palette.secondary,
            )
            .then(
                if (onClick != null) {
                    Modifier.clickable(role = Role.Button, onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(GlassRadii.lg),
        color = glassPanelFill(palette),
    ) {
        Box {
            // The export's panel gloss: a soft sheen across the card's upper 45%.
            Canvas(modifier = Modifier.matchParentSize()) {
                val corner = GlassRadii.lg.toPx()
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.10f),
                            Color.White.copy(alpha = 0.02f),
                            Color.Transparent,
                        ),
                        startY = 0f,
                        endY = size.height * 0.45f,
                    ),
                    cornerRadius = CornerRadius(corner, corner),
                )
            }
            Column(modifier = Modifier.padding(GlassSpacing.lg)) {
                content()
            }
        }
    }
}

enum class BadgeTone { NEUTRAL, NUMERIC, SUCCESS, DOT }

@Composable
fun GlassBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: BadgeTone = BadgeTone.NEUTRAL,
    icon: ImageVector? = null,
    /** Drawn jewel art before the label, where the export uses one. */
    leading: (@Composable () -> Unit)? = null,
) {
    val palette = GlassTheme.palette
    val background = when (tone) {
        BadgeTone.NEUTRAL -> palette.secondaryContainer
        BadgeTone.NUMERIC -> palette.tertiaryContainer
        BadgeTone.SUCCESS -> palette.surfaceLow
        BadgeTone.DOT -> palette.surfaceLow
    }
    val foreground = when (tone) {
        BadgeTone.NEUTRAL -> palette.onSecondaryContainer
        BadgeTone.NUMERIC -> palette.onTertiaryContainer
        BadgeTone.SUCCESS -> palette.success
        BadgeTone.DOT -> palette.onSurfaceVariant
    }

    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = background,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = GlassSpacing.md, vertical = GlassSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leading != null) {
                leading()
                Spacer(Modifier.width(GlassSpacing.xs))
            }
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = foreground,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(GlassSpacing.xs))
            }
            Text(text = text, style = GlassTheme.type.labelSmall, color = foreground)
        }
    }
}

/** Small status dot used by the daily-challenge card. */
@Composable
fun StatusDot(color: Color, contentDescription: String?) {
    Box(
        modifier = Modifier
            .size(10.dp)
            .background(color, CircleShape)
            .semantics { this.contentDescription = contentDescription.orEmpty() },
    )
}

@Composable
fun GlassToggleRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    val palette = GlassTheme.palette
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .semantics { role = Role.Switch }
            .clickable(enabled = enabled, role = Role.Switch) { onCheckedChange(!checked) }
            .padding(vertical = GlassSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(GlassSpacing.md))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = GlassTheme.type.titleSmall, color = palette.onSurface)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = GlassTheme.type.labelSmall,
                    color = palette.onSurfaceVariant,
                )
            }
        }
        Spacer(Modifier.width(GlassSpacing.md))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            enabled = enabled,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onPrimary,
                checkedTrackColor = palette.primary,
                uncheckedThumbColor = palette.outline,
                uncheckedTrackColor = palette.surfaceHigh,
                uncheckedBorderColor = palette.outlineVariant,
            ),
        )
    }
}

/** The scrim-backed sheet used for pause, game over, results and confirmations. */
@Composable
fun GlassModal(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    dismissible: Boolean = true,
    content: @Composable () -> Unit,
) {
    val palette = GlassTheme.palette
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(glassModalScrim(palette))
            .then(if (dismissible) Modifier.clickable(onClick = onDismiss) else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(modifier = modifier.padding(GlassSpacing.xl)) {
            // Nearly opaque and edged in its own violet, so a sheet's text stays readable.
            Surface(
                modifier = Modifier.shadow(
                    elevation = 24.dp,
                    shape = RoundedCornerShape(GlassRadii.xl),
                    ambientColor = palette.primary,
                    spotColor = palette.secondary,
                ),
                shape = RoundedCornerShape(GlassRadii.xl),
                color = glassModalFill(palette),
            ) {
                Column(modifier = Modifier.padding(GlassSpacing.xl)) {
                    content()
                }
            }
        }
    }
}

/** A labelled row of content inside a card, used across settings and results. */
@Composable
fun GlassStatRow(
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = GlassTheme.type.labelSmall,
        color = GlassTheme.palette.onSurfaceVariant,
        modifier = modifier,
    )
}

/** A section heading of the latest edition: 14sp semibold at full ink strength. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = GlassTheme.type.label,
        color = GlassTheme.palette.onSurface,
        modifier = modifier,
    )
}

/** The hairline that separates rows inside a card, as the latest edition divides them. */
@Composable
fun GlassDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(glassPanelRim(GlassTheme.palette)),
    )
}
