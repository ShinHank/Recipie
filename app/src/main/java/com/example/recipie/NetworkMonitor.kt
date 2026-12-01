package com.example.recipie

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

object NetworkMonitor {
    private val _online = MutableStateFlow(true)
    val online: StateFlow<Boolean> = _online

    private val usable = HashMap<Network, Boolean>()

    @Volatile
    var dropCount: Int = 0
        private set

    @Volatile
    private var started = false

    @Volatile
    private var manager: ConnectivityManager? = null

    // Checks the live system state too: the callbacks can arrive after a request has already failed.
    fun isOnline(): Boolean {
        val cm = manager ?: return _online.value
        return _online.value && initialOnline(cm)
    }

    fun start(context: Context) {
        if (started) return
        val cm = context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return
        started = true
        manager = cm
        _online.value = initialOnline(cm)
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) = update { putIfAbsent(network, false) }
            override fun onLost(network: Network) = update { remove(network) }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) =
                update { put(network, isUsable(caps)) }
        }
        try {
            cm.registerNetworkCallback(request, callback)
        } catch (e: Exception) {
            _online.value = true
        }
    }

    @Synchronized
    private fun update(change: HashMap<Network, Boolean>.() -> Unit) {
        usable.change()
        val now = usable.values.any { it }
        if (_online.value && !now) dropCount++
        _online.value = now
    }

    private fun isUsable(caps: NetworkCapabilities): Boolean =
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            (Build.VERSION.SDK_INT < Build.VERSION_CODES.M ||
                caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED))

    @Suppress("DEPRECATION")
    private fun initialOnline(cm: ConnectivityManager): Boolean = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            caps != null && isUsable(caps)
        } else {
            cm.activeNetworkInfo?.isConnected == true
        }
    } catch (e: Exception) {
        true
    }

    suspend fun awaitOnline(timeoutMs: Long): Boolean =
        withTimeoutOrNull(timeoutMs) { online.first { it } } != null
}
