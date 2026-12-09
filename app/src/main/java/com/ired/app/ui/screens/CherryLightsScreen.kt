package com.ired.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.BrightnessLow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ired.app.ir.protocols.CherryLightsProtocol
import com.ired.app.model.UserRemote
import com.ired.app.ui.components.CustomButtonsSection
import com.ired.app.ui.components.PillButton
import com.ired.app.ui.components.PressableSurface
import com.ired.app.ui.components.SectionLabel
import com.ired.app.ui.theme.AccentYellow
import com.ired.app.ui.theme.BorderColor
import com.ired.app.ui.theme.CherryCardBg
import com.ired.app.ui.theme.CherryCardBorder
import com.ired.app.ui.theme.CherryHeader
import com.ired.app.ui.theme.CherryPatternBg
import com.ired.app.ui.theme.CherryPatternBorder
import com.ired.app.ui.theme.CherryPatternText
import com.ired.app.ui.theme.Shape12
import com.ired.app.ui.theme.Shape18
import com.ired.app.ui.theme.SurfaceVariant
import com.ired.app.ui.theme.TextPrimary
import com.ired.app.ui.viewmodel.MainViewModel

private data class LightMode(val label: String, val code: Long, val name: String)

private val CHERRY_MODES = listOf(
    LightMode("1: Comb", CherryLightsProtocol.CMD_MODE_1_COMB, "Combination"),
    LightMode("2: Wave", CherryLightsProtocol.CMD_MODE_2_WAVE, "In Wave"),
    LightMode("3: Seq", CherryLightsProtocol.CMD_MODE_3_SEQ, "Sequential"),
    LightMode("4: SloGlo", CherryLightsProtocol.CMD_MODE_4_SLOGLO, "Slo-Glo"),
    LightMode("5: Chase", CherryLightsProtocol.CMD_MODE_5_CHASE, "Chasing/Flash"),
    LightMode("6: Fade", CherryLightsProtocol.CMD_MODE_6_FADE, "Slow Fade"),
    LightMode("7: Twinkle", CherryLightsProtocol.CMD_MODE_7_TWINKLE, "Twinkle/Flash"),
    LightMode("8: Steady", CherryLightsProtocol.CMD_MODE_8_STEADY, "Steady On"),
    LightMode("8 (Alt)", CherryLightsProtocol.CMD_MODE_8_STEADY_ALT, "Steady Alt")
)

private val CHERRY_MODE_ROWS = CHERRY_MODES.chunked(3)

@Composable
fun CherryLightsScreen(
    remote: UserRemote,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()
    var status by remember { mutableStateOf("Ready") }
    var selectedMode by remember { mutableStateOf<Long?>(null) }

    fun send(code: Long, label: String) {
        status = label
        viewModel.sendNecCode(code, label)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(Shape18)
                .background(CherryCardBg)
                .border(1.dp, CherryCardBorder, Shape18)
                .padding(18.dp)
        ) {
            Column {
                Text(
                    text = "CHERRY BLOSSOM LIGHTS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = CherryHeader
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = status,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = "Point at the USB power plug or control box",
                    fontSize = 12.sp,
                    color = CherryPatternText.copy(alpha = 0.7f)
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PillButton(
                label = "ON",
                color = Color(0xFF2E7D32),
                icon = Icons.Default.PowerSettingsNew,
                onClick = { send(CherryLightsProtocol.CMD_ON, "Power ON") },
                modifier = Modifier.weight(1f)
            )
            PillButton(
                label = "TIMER",
                color = Color(0xFF1565C0),
                icon = Icons.Default.Schedule,
                onClick = { send(CherryLightsProtocol.CMD_TIMER_6H, "Timer (6h)") },
                modifier = Modifier.weight(1f)
            )
            PillButton(
                label = "OFF",
                color = Color(0xFFC62828),
                icon = Icons.Default.PowerSettingsNew,
                onClick = { send(CherryLightsProtocol.CMD_OFF, "Power OFF") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        SectionLabel(text = "LIGHTING PATTERNS (1 TO 8)", modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(10.dp))

        CHERRY_MODE_ROWS.forEach { rowModes ->
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowModes.forEach { mode ->
                    ModeTile(
                        label = mode.label,
                        selected = selectedMode == mode.code,
                        onClick = {
                            selectedMode = mode.code
                            send(mode.code, mode.name)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        SectionLabel(text = "DIMMING", modifier = Modifier.fillMaxWidth())
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DimTile(
                label = "DIM -",
                icon = Icons.Default.BrightnessLow,
                onClick = { send(CherryLightsProtocol.CMD_DIM_MINUS, "Dim -") },
                modifier = Modifier.weight(1f)
            )
            DimTile(
                label = "DIM +",
                icon = Icons.Default.BrightnessHigh,
                onClick = { send(CherryLightsProtocol.CMD_DIM_PLUS_A, "Dim +") },
                modifier = Modifier.weight(1f)
            )
            DimTile(
                label = "DIM + (B)",
                icon = null,
                onClick = { send(CherryLightsProtocol.CMD_DIM_PLUS_B, "Dim + (B)") },
                modifier = Modifier.weight(1f)
            )
        }

        CustomButtonsSection(
            remoteId = remote.id,
            buttons = remote.customButtons,
            onPress = { viewModel.sendNecCode(it.hexCode, it.label) },
            onAdd = { viewModel.addCustomButton(remote.id, it) }
        )

        Spacer(modifier = Modifier.height(40.dp))
    }
}

@Composable
private fun ModeTile(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PressableSurface(
        modifier = modifier.height(52.dp),
        shape = Shape12,
        color = if (selected) CherryHeader.copy(alpha = 0.25f) else CherryPatternBg,
        borderColor = if (selected) CherryHeader else CherryPatternBorder,
        rippleColor = CherryPatternText.copy(alpha = 0.3f),
        onClick = onClick
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else CherryPatternText,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.Bold
        )
    }
}

@Composable
private fun DimTile(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    PressableSurface(
        modifier = modifier.height(52.dp),
        shape = Shape12,
        color = SurfaceVariant,
        borderColor = BorderColor,
        onClick = onClick
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(imageVector = icon, contentDescription = null, tint = AccentYellow, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.size(6.dp))
            }
            Text(text = label, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}
