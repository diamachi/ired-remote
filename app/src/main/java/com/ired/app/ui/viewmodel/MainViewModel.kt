package com.ired.app.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ired.app.data.AppPreferences
import com.ired.app.data.RemoteRepository
import com.ired.app.data.StatusEvent
import com.ired.app.ir.protocols.LgTvIrProtocol
import com.ired.app.gtv.GtvDiscoveredDevice
import com.ired.app.gtv.GtvManager
import com.ired.app.gtv.GtvState
import com.ired.app.model.CustomButton
import com.ired.app.model.PanasonicAcState
import com.ired.app.model.PanasonicMode
import com.ired.app.model.PanasonicFan
import com.ired.app.model.PanasonicSwing
import com.ired.app.model.UserRemote
import com.ired.app.webos.DiscoveredLgTv
import com.ired.app.webos.WebOsDiscovery
import com.ired.app.webos.WebOsManager
import com.ired.app.webos.WebOsState
import com.ired.app.webos.WakeOnLan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val preferences = AppPreferences(application)
    private val repository = RemoteRepository(application, preferences)

    /** All IR output goes through this lane, so transmissions run one at a time and in order. */
    private val irLane = Dispatchers.IO.limitedParallelism(1)

    val remotes: StateFlow<List<UserRemote>> = repository.remotes

    val acState: StateFlow<PanasonicAcState> = repository.acState
    val statusEvents: SharedFlow<StatusEvent> = repository.statusEvents

    private val _darkTheme = MutableStateFlow(preferences.isDarkTheme)
    val darkTheme: StateFlow<Boolean> = _darkTheme.asStateFlow()

    // IR hardware info, cached once
    val isIrHardwareAvailable: Boolean = repository.irManager.isHardwareAvailable
    val irCarrierRanges: List<Pair<Int, Int>> = repository.irManager.getCarrierFrequencyRanges()

    // Each Google TV remote owns its own connection, discovery state, and saved profile.
    private val gtvManagers = java.util.concurrent.ConcurrentHashMap<String, GtvManager>()
    private fun gtvManager(remoteId: String): GtvManager = gtvManagers.computeIfAbsent(remoteId) {
        GtvManager(getApplication(), preferences, it)
    }
    fun gtvState(remoteId: String): StateFlow<GtvState> = gtvManager(remoteId).state
    fun gtvDiscoveredDevices(remoteId: String): StateFlow<List<GtvDiscoveredDevice>> = gtvManager(remoteId).discoveredDevices
    fun startGtvDiscovery(remoteId: String) = gtvManager(remoteId).startDiscovery()
    fun stopGtvDiscovery(remoteId: String) = gtvManagers[remoteId]?.stopDiscovery()
    fun pairGtv(remoteId: String, host: String, name: String) = gtvManager(remoteId).startPairing(host, name)
    fun submitGtvPin(remoteId: String, pin: String) = gtvManager(remoteId).submitPairingPin(pin)
    fun connectGtv(remoteId: String, host: String, name: String) = gtvManager(remoteId).connect(host, name)
    fun cancelGtvConnection(remoteId: String) = gtvManager(remoteId).cancelConnection()
    fun disconnectGtv(remoteId: String) = gtvManager(remoteId).disconnect()
    fun unpairGtv(remoteId: String) = gtvManager(remoteId).unpair()
    fun sendGtvKey(remoteId: String, keyCode: Int) = gtvManager(remoteId).sendKey(keyCode)
    fun usesLgIrVolume(remoteId: String) = preferences.getGoogleTvUsesLgIrVolume(remoteId)
    fun setUsesLgIrVolume(remoteId: String, enabled: Boolean) = preferences.setGoogleTvUsesLgIrVolume(remoteId, enabled)

    // LG webOS network control. Each LG remote owns one manager; IR is used when the TV is unreachable.
    private val lgManagers = java.util.concurrent.ConcurrentHashMap<String, WebOsManager>()
    private fun lgManager(remoteId: String): WebOsManager = lgManagers.computeIfAbsent(remoteId) {
        WebOsManager(it, preferences)
    }
    fun lgState(remoteId: String): StateFlow<WebOsState> = lgManager(remoteId).state
    fun lgHost(remoteId: String): String? = preferences.getWebOsHost(remoteId)
    fun lgMac(remoteId: String): String? = preferences.getWebOsMac(remoteId)
    fun connectLg(remoteId: String) = lgManager(remoteId).connect()
    fun disconnectLg(remoteId: String) = lgManager(remoteId).disconnect()
    fun forgetLg(remoteId: String) = lgManager(remoteId).forget()

    fun saveLgSettings(remoteId: String, host: String, mac: String) {
        val cleanHost = host.trim().takeIf { it.isNotEmpty() }
        val cleanMac = mac.trim().takeIf { it.isNotEmpty() && WakeOnLan.parseMac(it) != null }
        val hostChanged = cleanHost != preferences.getWebOsHost(remoteId)
        preferences.setWebOsHost(remoteId, cleanHost)
        preferences.setWebOsMac(remoteId, cleanMac)
        if (hostChanged) preferences.clearWebOsPairing(remoteId)
        lgManager(remoteId).connect()
    }

    suspend fun discoverLgTvs(): List<DiscoveredLgTv> = WebOsDiscovery.search()

    /** Sends a button over the network, or the IR code when the TV can't be reached. */
    fun lgKey(remoteId: String, button: String, irCode: Long, label: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!lgManager(remoteId).button(button)) sendIrOn(irCode, label)
        }
    }

    fun lgPower(remoteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val manager = lgManager(remoteId)
            when {
                manager.hasControl -> {
                    if (!manager.request("ssap://system/turnOff")) sendIrOn(LG_IR_POWER, "TV Power")
                }
                lgMac(remoteId) != null -> {
                    if (manager.wake()) {
                        repository.postStatus("Wake signal sent. Tap Connect once the TV has started.")
                    } else {
                        sendIrOn(LG_IR_POWER, "TV Power")
                    }
                }
                else -> sendIrOn(LG_IR_POWER, "TV Power")
            }
        }
    }

    fun lgVolume(remoteId: String, up: Boolean) {
        val irCode = if (up) LG_IR_VOL_UP else LG_IR_VOL_DOWN
        val uri = if (up) "ssap://audio/volumeUp" else "ssap://audio/volumeDown"
        viewModelScope.launch(Dispatchers.IO) {
            if (!lgManager(remoteId).request(uri)) sendIrOn(irCode, if (up) "Vol +" else "Vol -")
        }
    }

    fun lgMute(remoteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!lgManager(remoteId).toggleMute()) sendIrOn(LG_IR_MUTE, "Mute")
        }
    }

    fun lgPlayPause(remoteId: String, play: Boolean) {
        val uri = if (play) "ssap://media.controls/play" else "ssap://media.controls/pause"
        val irCode = if (play) LG_IR_PLAY else LG_IR_PAUSE
        viewModelScope.launch(Dispatchers.IO) {
            if (!lgManager(remoteId).request(uri)) sendIrOn(irCode, if (play) "Play" else "Pause")
        }
    }

    fun lgInput(remoteId: String, inputId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!lgManager(remoteId).switchInput(inputId)) sendIrOn(LG_IR_INPUT, "Input")
        }
    }

    fun lgLaunchApp(remoteId: String, appId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!lgManager(remoteId).launchApp(appId)) {
                repository.postStatus("Connect to the TV first to open apps.")
            }
        }
    }

    fun lgScreenOff(remoteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            if (!lgManager(remoteId).request("ssap://com.webos.service.tvpower/power/turnOffScreen")) {
                repository.postStatus("Connect to the TV first to turn the screen off.")
            }
        }
    }

    private suspend fun sendIrOn(hexCode: Long, label: String) {
        withContext(irLane) { repository.sendNec(hexCode, label) }
    }

    fun setDarkTheme(enabled: Boolean) {
        preferences.isDarkTheme = enabled
        _darkTheme.value = enabled
    }

    override fun onCleared() {
        gtvManagers.values.forEach { it.close() }
        gtvManagers.clear()
        lgManagers.values.forEach { it.close() }
        lgManagers.clear()
        super.onCleared()
    }

    private val _selectedRemoteId = MutableStateFlow<String>(
        remotes.value.firstOrNull()?.id ?: "settings"
    )
    val selectedRemoteId: StateFlow<String> = _selectedRemoteId.asStateFlow()

    fun selectRemote(remoteId: String) {
        _selectedRemoteId.value = remoteId
    }

    fun addRemote(remote: UserRemote) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addRemote(remote)
        }
        _selectedRemoteId.value = remote.id
    }

    fun renameRemote(remoteId: String, name: String) {
        viewModelScope.launch(Dispatchers.IO) { repository.renameRemote(remoteId, name) }
    }

    fun removeRemote(remoteId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.removeRemote(remoteId)
        }
        gtvManagers.remove(remoteId)?.close()
        lgManagers.remove(remoteId)?.close()
        preferences.clearGoogleTvProfile(remoteId)
        val remaining = remotes.value.filterNot { it.id == remoteId }
        _selectedRemoteId.value = remaining.firstOrNull()?.id ?: "settings"
    }

    fun addCustomButton(remoteId: String, button: CustomButton) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.addCustomButtonToRemote(remoteId, button)
        }
    }

    fun removeCustomButton(remoteId: String, buttonId: String) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.removeCustomButtonFromRemote(remoteId, buttonId)
        }
    }

    // IR commands run on the ordered IR lane
    fun sendNecCode(hexCode: Long, label: String) {
        viewModelScope.launch(irLane) {
            repository.sendNec(hexCode, label)
        }
    }

    fun adjustAcTemp(delta: Int) {
        viewModelScope.launch(irLane) { repository.adjustAcTemp(delta) }
    }

    fun updateAcMode(mode: PanasonicMode) = viewModelScope.launch(irLane) { repository.updateAcMode(mode) }
    fun updateAcFan(fan: PanasonicFan) = viewModelScope.launch(irLane) { repository.updateAcFan(fan) }
    fun updateAcSwing(swing: PanasonicSwing) = viewModelScope.launch(irLane) { repository.updateAcSwing(swing) }

    fun setAcDirect(temp: Int, powerOn: Boolean) {
        viewModelScope.launch(irLane) { repository.setAcDirect(temp, powerOn) }
    }

    fun testIrHardware() {
        sendNecCode(0x20DF10EFL, "Test 38kHz Pulse")
    }

    private companion object {
        const val LG_IR_POWER = LgTvIrProtocol.CMD_POWER
        const val LG_IR_INPUT = LgTvIrProtocol.CMD_INPUT
        const val LG_IR_VOL_UP = LgTvIrProtocol.CMD_VOL_UP
        const val LG_IR_VOL_DOWN = LgTvIrProtocol.CMD_VOL_DOWN
        const val LG_IR_MUTE = LgTvIrProtocol.CMD_MUTE
        const val LG_IR_PLAY = LgTvIrProtocol.CMD_PLAY
        const val LG_IR_PAUSE = LgTvIrProtocol.CMD_PAUSE
    }
}
