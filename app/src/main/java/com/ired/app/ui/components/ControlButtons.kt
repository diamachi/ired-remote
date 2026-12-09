package com.ired.app.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ired.app.model.CustomButton
import com.ired.app.ui.theme.AccentBlue
import com.ired.app.ui.theme.BorderColor
import com.ired.app.ui.theme.CardBackground
import com.ired.app.ui.theme.Shape10
import com.ired.app.ui.theme.Shape12
import com.ired.app.ui.theme.SurfaceVariant
import com.ired.app.ui.theme.TextMuted
import com.ired.app.ui.theme.TextPrimary

/** Shared press behaviour: a short spring scale and a ripple clipped to the shape. */
@Composable
fun PressableSurface(
    modifier: Modifier,
    shape: androidx.compose.ui.graphics.Shape,
    color: Color,
    onClick: () -> Unit,
    borderColor: Color? = null,
    rippleColor: Color = Color.White.copy(alpha = 0.3f),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 800f),
        label = "press_scale"
    )
    Box(
        modifier = modifier
            .scale(scale)
            .clip(shape)
            .background(color)
            .then(if (borderColor != null) Modifier.border(1.dp, borderColor, shape) else Modifier)
            .clickable(
                interactionSource = interaction,
                indication = ripple(bounded = true, color = rippleColor),
                onClick = onClick
            ),
        contentAlignment = contentAlignment,
        content = content
    )
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        fontSize = 12.sp,
        fontWeight = FontWeight.Bold,
        color = TextMuted,
        modifier = modifier
    )
}

/** Solid coloured action such as AC ON, AC OFF or Timer. */
@Composable
fun PillButton(
    label: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 52.dp
) {
    PressableSurface(
        modifier = modifier.height(height),
        shape = Shape12,
        color = color,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
            }
            Text(text = label, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
        }
    }
}

/** Neutral tile for secondary actions. */
@Composable
fun TileButton(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color = TextPrimary,
    height: Dp = 52.dp
) {
    PressableSurface(
        modifier = modifier.height(height),
        shape = Shape12,
        color = SurfaceVariant,
        borderColor = BorderColor,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
            }
            Text(text = label, color = tint, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

/** Selectable option, used for mode, fan and swing choices and for input picks. */
@Composable
fun OptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp
) {
    PressableSurface(
        modifier = modifier.height(height),
        shape = Shape10,
        color = if (selected) AccentBlue else SurfaceVariant,
        borderColor = if (selected) AccentBlue else BorderColor,
        onClick = onClick
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else TextPrimary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold
        )
    }
}

/** Custom buttons the user added to a remote, followed by the add button and its dialog. */
@Composable
fun CustomButtonsSection(
    remoteId: String,
    buttons: List<CustomButton>,
    onPress: (CustomButton) -> Unit,
    onAdd: (CustomButton) -> Unit
) {
    var showAddDialog by remember { mutableStateOf(false) }

    if (buttons.isNotEmpty()) {
        Spacer(modifier = Modifier.height(24.dp))
        SectionLabel(text = "CUSTOM BUTTONS", modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(10.dp))
        buttons.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                row.forEach { btn ->
                    TileButton(
                        label = btn.label,
                        onClick = { onPress(btn) },
                        modifier = Modifier.weight(1f),
                        height = 48.dp
                    )
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(24.dp))
    PressableSurface(
        modifier = Modifier.fillMaxWidth().height(48.dp),
        shape = Shape12,
        color = CardBackground,
        borderColor = BorderColor,
        onClick = { showAddDialog = true }
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(imageVector = Icons.Default.Add, contentDescription = null, tint = AccentBlue, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text(text = "Add Custom Button", color = AccentBlue, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }

    if (showAddDialog) {
        AddCustomButtonDialog(
            remoteId = remoteId,
            onDismiss = { showAddDialog = false },
            onAdd = { btn ->
                onAdd(btn)
                showAddDialog = false
            }
        )
    }
}
