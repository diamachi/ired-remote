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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ired.app.model.PanasonicFan
import com.ired.app.model.PanasonicMode
import com.ired.app.model.PanasonicSwing
import com.ired.app.model.UserRemote
import com.ired.app.ui.components.CustomButtonsSection
import com.ired.app.ui.components.OptionChip
import com.ired.app.ui.components.PillButton
import com.ired.app.ui.components.RoundIconButton
import com.ired.app.ui.components.SectionLabel
import com.ired.app.ui.components.TileButton
import com.ired.app.ui.theme.AccentGreen
import com.ired.app.ui.theme.AcLcdBackground
import com.ired.app.ui.theme.AcLcdBorder
import com.ired.app.ui.theme.AcLcdText
import com.ired.app.ui.theme.AcPowerOff
import com.ired.app.ui.theme.AcPowerOn
import com.ired.app.ui.theme.Shape20
import com.ired.app.ui.theme.Shape6
import com.ired.app.ui.viewmodel.MainViewModel

private val AcLcdDigits = androidx.compose.ui.graphics.Color(0xFFE6F4F1)

@Composable
fun PanasonicAcScreen(
    remote: UserRemote,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val acState by viewModel.acState.collectAsState()
    val scrollState = rememberScrollState()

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
                .clip(Shape20)
                .background(AcLcdBackground)
                .border(1.5.dp, AcLcdBorder, Shape20)
                .padding(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "PANASONIC INVERTER",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = AcLcdText
                    )

                    Box(
                        modifier = Modifier
                            .clip(Shape6)
                            .background(if (acState.powerOn) AccentGreen.copy(alpha = 0.2f) else AcLcdBorder.copy(alpha = 0.4f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (acState.powerOn) "ON" else "OFF",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (acState.powerOn) AccentGreen else AcLcdText.copy(alpha = 0.6f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RoundIconButton(
                        icon = Icons.Default.Remove,
                        contentDescription = "Decrease Temp",
                        onClick = { viewModel.adjustAcTemp(-1) },
                        size = 52.dp
                    )

                    Spacer(modifier = Modifier.size(20.dp))

                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "${acState.temperature}",
                            fontSize = 64.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (acState.powerOn) AcLcdDigits else AcLcdText.copy(alpha = 0.6f)
                        )
                        Text(
                            text = "°C",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = AcLcdText,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }

                    Spacer(modifier = Modifier.size(20.dp))

                    RoundIconButton(
                        icon = Icons.Default.Add,
                        contentDescription = "Increase Temp",
                        onClick = { viewModel.adjustAcTemp(1) },
                        size = 52.dp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "${acState.mode.label.uppercase()} | ${if (acState.mode == PanasonicMode.FAN) "—" else "${acState.temperature}°C"} | ${acState.fan.label} Fan | ${acState.swing.label} Swing",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = AcLcdText
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        ChoiceRow(
            title = "MODE",
            options = PanasonicMode.entries,
            selected = acState.mode,
            labelOf = { it.label },
            onSelect = { viewModel.updateAcMode(it) }
        )
        Spacer(modifier = Modifier.height(12.dp))
        ChoiceRow(
            title = "FAN",
            options = PanasonicFan.entries,
            selected = acState.fan,
            labelOf = { it.label },
            onSelect = { viewModel.updateAcFan(it) }
        )
        Spacer(modifier = Modifier.height(12.dp))
        ChoiceRow(
            title = "SWING",
            options = PanasonicSwing.entries,
            selected = acState.swing,
            labelOf = { it.label },
            onSelect = { viewModel.updateAcSwing(it) }
        )

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            PillButton(
                label = "AC ON",
                color = AcPowerOn,
                icon = Icons.Default.PowerSettingsNew,
                onClick = { viewModel.setAcDirect(acState.temperature, powerOn = true) },
                modifier = Modifier.weight(1f)
            )
            PillButton(
                label = "AC OFF",
                color = AcPowerOff,
                icon = Icons.Default.PowerSettingsNew,
                onClick = { viewModel.setAcDirect(acState.temperature, powerOn = false) },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TileButton(
                label = "24°C Eco",
                onClick = { viewModel.setAcDirect(24, powerOn = true) },
                modifier = Modifier.weight(1f)
            )
            TileButton(
                label = "18°C Jet",
                onClick = { viewModel.setAcDirect(18, powerOn = true) },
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
private fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    labelOf: (T) -> String,
    onSelect: (T) -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        SectionLabel(text = title)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            options.forEach { option ->
                OptionChip(
                    label = labelOf(option),
                    selected = option == selected,
                    onClick = { onSelect(option) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
