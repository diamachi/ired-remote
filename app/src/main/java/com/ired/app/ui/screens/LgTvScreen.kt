package com.ired.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Input
import androidx.compose.material.icons.automirrored.filled.VolumeMute
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ired.app.ir.protocols.LgTvIrProtocol
import com.ired.app.model.UserRemote
import com.ired.app.ui.components.CustomButtonsSection
import com.ired.app.ui.components.OptionChip
import com.ired.app.ui.components.PillButton
import com.ired.app.ui.components.PowerButton
import com.ired.app.ui.components.RockerSwitch
import com.ired.app.ui.components.RoundIconButton
import com.ired.app.ui.components.SectionLabel
import com.ired.app.ui.components.TileButton
import com.ired.app.ui.components.VirtualDpad
import com.ired.app.ui.theme.AccentBlue
import com.ired.app.ui.theme.AccentGreen
import com.ired.app.ui.theme.AccentOrange
import com.ired.app.ui.theme.AccentRed
import com.ired.app.ui.theme.AccentYellow
import com.ired.app.ui.theme.BorderColor
import com.ired.app.ui.theme.CardBackground
import com.ired.app.ui.theme.Shape18
import com.ired.app.ui.theme.TextMuted
import com.ired.app.ui.theme.TextPrimary
import com.ired.app.ui.viewmodel.MainViewModel
import com.ired.app.webos.DiscoveredLgTv
import com.ired.app.webos.WakeOnLan
import com.ired.app.webos.WebOsStatus
import com.ired.app.webos.WebOsState
import kotlinx.coroutines.launch

@Composable
fun LgTvScreen(
    remote: UserRemote,
    viewModel: MainViewModel,
    modifier: Modifier = Modifier
) {
    val id = remote.id
    val lg by viewModel.lgState(id).collectAsState()
    val online = lg.status == WebOsStatus.CONNECTED
    val scrollState = rememberScrollState()
    var showSettings by remember { mutableStateOf(false) }

    LaunchedEffect(id) {
        if (!viewModel.lgHost(id).isNullOrBlank() && viewModel.lgState(id).value.status == WebOsStatus.IDLE) {
            viewModel.connectLg(id)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ConnectionCard(
            host = viewModel.lgHost(id),
            hasMac = viewModel.lgMac(id) != null,
            state = lg,
            onConnect = { viewModel.connectLg(id) },
            onWake = { viewModel.lgPower(id) },
            onSettings = { showSettings = true }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Power, screen off and info
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            PowerButton(
                isOn = online,
                onClick = { viewModel.lgPower(id) }
            )

            RoundIconButton(
                icon = Icons.Default.VisibilityOff,
                contentDescription = "Screen Off",
                onClick = { viewModel.lgScreenOff(id) }
            )

            RoundIconButton(
                icon = Icons.Default.Info,
                contentDescription = "Info",
                onClick = { viewModel.sendNecCode(LgTvIrProtocol.CMD_INFO, "Info") }
            )
        }

        // Inputs: TV-reported list when connected, otherwise the IR input cycle
        Spacer(modifier = Modifier.height(18.dp))
        if (lg.inputs.isNotEmpty()) {
            SectionLabel(text = "INPUTS", modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                lg.inputs.forEach { input ->
                    OptionChip(
                        label = input.label,
                        selected = false,
                        onClick = { viewModel.lgInput(id, input.id) },
                        modifier = Modifier.width(96.dp)
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                TileButton(
                    label = "Input (IR)",
                    icon = Icons.AutoMirrored.Filled.Input,
                    onClick = { viewModel.sendNecCode(LgTvIrProtocol.CMD_INPUT, "Input") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        if (lg.apps.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            SectionLabel(text = "APPS", modifier = Modifier.fillMaxWidth())
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                lg.apps.forEach { app ->
                    OptionChip(
                        label = app.title,
                        selected = false,
                        onClick = { viewModel.lgLaunchApp(id, app.id) },
                        modifier = Modifier.width(110.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // Quick webOS toolbar
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TileButton(
                label = "Home",
                icon = Icons.Default.Home,
                onClick = { viewModel.lgKey(id, "HOME", LgTvIrProtocol.CMD_HOME, "webOS Home") },
                modifier = Modifier.weight(1f)
            )
            TileButton(
                label = "Settings",
                icon = Icons.Default.Settings,
                tint = AccentBlue,
                onClick = { viewModel.sendNecCode(LgTvIrProtocol.CMD_SETTINGS, "LG Settings") },
                modifier = Modifier.weight(1f)
            )
            TileButton(
                label = "Q.Menu",
                icon = Icons.Default.Tune,
                onClick = { viewModel.sendNecCode(LgTvIrProtocol.CMD_Q_MENU, "Q.Menu") },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        VirtualDpad(
            onUp = { viewModel.lgKey(id, "UP", LgTvIrProtocol.CMD_UP, "▲ Up") },
            onDown = { viewModel.lgKey(id, "DOWN", LgTvIrProtocol.CMD_DOWN, "▼ Down") },
            onLeft = { viewModel.lgKey(id, "LEFT", LgTvIrProtocol.CMD_LEFT, "◄ Left") },
            onRight = { viewModel.lgKey(id, "RIGHT", LgTvIrProtocol.CMD_RIGHT, "► Right") },
            onCenter = { viewModel.lgKey(id, "ENTER", LgTvIrProtocol.CMD_OK, "● OK") }
        )

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(0.85f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoundIconButton(
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                onClick = { viewModel.lgKey(id, "BACK", LgTvIrProtocol.CMD_BACK, "Back") }
            )

            RoundIconButton(
                icon = Icons.AutoMirrored.Filled.VolumeMute,
                contentDescription = "Mute",
                onClick = { viewModel.lgMute(id) }
            )

            RoundIconButton(
                icon = Icons.Default.Close,
                contentDescription = "Exit",
                onClick = { viewModel.sendNecCode(LgTvIrProtocol.CMD_EXIT, "Exit") }
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        Row(
            modifier = Modifier.fillMaxWidth(0.92f),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            RockerSwitch(
                title = "VOL",
                onPlusClick = { viewModel.lgVolume(id, up = true) },
                onMinusClick = { viewModel.lgVolume(id, up = false) }
            )

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                RoundIconButton(
                    icon = Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    size = 50.dp,
                    onClick = { viewModel.lgPlayPause(id, play = true) }
                )

                RoundIconButton(
                    icon = Icons.Default.Pause,
                    contentDescription = "Pause",
                    size = 50.dp,
                    onClick = { viewModel.lgPlayPause(id, play = false) }
                )
            }

            // Channel buttons send IR only
            RockerSwitch(
                title = "CH",
                plusIcon = Icons.Default.KeyboardArrowUp,
                minusIcon = Icons.Default.KeyboardArrowDown,
                onPlusClick = { viewModel.sendNecCode(LgTvIrProtocol.CMD_CH_UP, "CH +") },
                onMinusClick = { viewModel.sendNecCode(LgTvIrProtocol.CMD_CH_DOWN, "CH -") }
            )
        }

        CustomButtonsSection(
            remoteId = id,
            buttons = remote.customButtons,
            onPress = { viewModel.sendNecCode(it.hexCode, it.label) },
            onAdd = { viewModel.addCustomButton(id, it) }
        )

        Spacer(modifier = Modifier.height(40.dp))
    }

    if (showSettings) {
        LgSettingsDialog(
            remoteId = id,
            viewModel = viewModel,
            onDismiss = { showSettings = false }
        )
    }
}

@Composable
private fun ConnectionCard(
    host: String?,
    hasMac: Boolean,
    state: WebOsState,
    onConnect: () -> Unit,
    onWake: () -> Unit,
    onSettings: () -> Unit
) {
    val (statusText, statusColor) = when (state.status) {
        WebOsStatus.CONNECTED -> "Connected" to AccentGreen
        WebOsStatus.CONNECTING -> "Connecting" to AccentBlue
        WebOsStatus.WAITING_APPROVAL -> "Approve on TV" to AccentYellow
        WebOsStatus.OFFLINE -> "Offline" to AccentOrange
        WebOsStatus.IDLE -> if (host == null) "Not set up" to TextMuted else "Not connected" to TextMuted
    }
    val busy = state.status == WebOsStatus.CONNECTING || state.status == WebOsStatus.WAITING_APPROVAL
    val subtitle = state.message
        ?: host?.let { "Controlling over Wi-Fi at $it. IR is used when the TV is unreachable." }
        ?: "Add the TV's IP address to control it over Wi-Fi. IR works without setup."

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(Shape18)
            .background(CardBackground)
            .border(1.dp, BorderColor, Shape18)
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = "LG webOS TV", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextPrimary)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (busy) {
                    CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = statusColor)
                    Spacer(modifier = Modifier.size(6.dp))
                }
                Text(text = statusText, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = statusColor)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        Text(text = subtitle, fontSize = 12.sp, color = TextMuted)

        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            when {
                host == null -> PillButton(
                    label = "Set up TV",
                    color = AccentBlue,
                    onClick = onSettings,
                    modifier = Modifier.weight(1f),
                    height = 48.dp
                )
                state.status != WebOsStatus.CONNECTED && !busy -> {
                    PillButton(
                        label = "Connect",
                        color = AccentBlue,
                        onClick = onConnect,
                        modifier = Modifier.weight(1f),
                        height = 48.dp
                    )
                    if (hasMac) {
                        TileButton(
                            label = "Wake",
                            icon = Icons.Default.Wifi,
                            onClick = onWake,
                            modifier = Modifier.weight(1f),
                            height = 48.dp
                        )
                    }
                }
            }
            TileButton(
                label = "Settings",
                icon = Icons.Default.Settings,
                onClick = onSettings,
                modifier = Modifier.weight(1f),
                height = 48.dp
            )
        }
    }
}

@Composable
private fun LgSettingsDialog(
    remoteId: String,
    viewModel: MainViewModel,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var host by remember { mutableStateOf(viewModel.lgHost(remoteId).orEmpty()) }
    var mac by remember { mutableStateOf(viewModel.lgMac(remoteId).orEmpty()) }
    var searching by remember { mutableStateOf(false) }
    var found by remember { mutableStateOf<List<DiscoveredLgTv>>(emptyList()) }
    var searchedOnce by remember { mutableStateOf(false) }

    val macValid = mac.isBlank() || WakeOnLan.parseMac(mac) != null
    val canSave = host.isNotBlank() && macValid

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardBackground,
        title = { Text("LG webOS TV", color = TextPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = host,
                    onValueChange = { host = it.trim() },
                    label = { Text("TV IP address") },
                    placeholder = { Text("192.168.1.50") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = mac,
                    onValueChange = { mac = it.trim() },
                    label = { Text("Wi-Fi MAC (for Wake)") },
                    placeholder = { Text("AA:BB:CC:DD:EE:FF") },
                    singleLine = true,
                    isError = !macValid,
                    supportingText = {
                        Text(
                            if (macValid) "Optional. Read automatically after the first connection."
                            else "Use the form AA:BB:CC:DD:EE:FF"
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                TextButton(
                    onClick = {
                        searching = true
                        scope.launch {
                            found = viewModel.discoverLgTvs()
                            searching = false
                            searchedOnce = true
                        }
                    },
                    enabled = !searching
                ) {
                    Text(if (searching) "Searching..." else "Find TVs on this network", color = AccentBlue)
                }

                if (searchedOnce && found.isEmpty()) {
                    Text("No LG TVs answered. Enter the IP address instead.", fontSize = 12.sp, color = TextMuted)
                }
                found.forEach { tv ->
                    TextButton(onClick = { host = tv.ip }) {
                        Text("${tv.name} (${tv.ip})", color = TextPrimary)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    viewModel.saveLgSettings(remoteId, host, mac)
                    onDismiss()
                },
                enabled = canSave
            ) {
                Text("Save & connect", color = if (canSave) AccentBlue else TextMuted)
            }
        },
        dismissButton = {
            Row {
                TextButton(onClick = {
                    viewModel.forgetLg(remoteId)
                    onDismiss()
                }) {
                    Text("Unpair", color = AccentRed)
                }
                TextButton(onClick = onDismiss) {
                    Text("Cancel", color = TextMuted)
                }
            }
        }
    )
}
