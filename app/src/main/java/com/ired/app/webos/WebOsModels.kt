package com.ired.app.webos

import androidx.compose.runtime.Immutable

enum class WebOsStatus { IDLE, CONNECTING, WAITING_APPROVAL, CONNECTED, OFFLINE }

@Immutable
data class WebOsInput(val id: String, val label: String)

@Immutable
data class WebOsApp(val id: String, val title: String)

@Immutable
data class WebOsState(
    val status: WebOsStatus = WebOsStatus.IDLE,
    val message: String? = null,
    val inputs: List<WebOsInput> = emptyList(),
    val apps: List<WebOsApp> = emptyList()
)

data class DiscoveredLgTv(val ip: String, val name: String)
