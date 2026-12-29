package com.soccertips.predictx.util

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import timber.log.Timber

@Singleton
class NetworkUtils @Inject constructor(private val context: Context) {

    fun isNetworkAvailable(): Boolean {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        val network = connectivityManager.activeNetwork ?: return false
        val capabilities = connectivityManager.getNetworkCapabilities(network) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    /**
     * Emits real-time network connectivity changes backed by [ConnectivityManager].
     * Emits the current connectivity state immediately on collection and avoids false
     * offline flickers during Wi-Fi / cellular handoffs.
     */
    fun observeConnectivity(): Flow<Boolean> = callbackFlow {
        val connectivityManager =
            context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

        trySend(isNetworkAvailable())

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(true)
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities
            ) {
                val hasInternet =
                    networkCapabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                trySend(hasInternet)
            }

            override fun onLost(network: Network) {
                val active = connectivityManager.activeNetwork
                val stillOnline = active != null && active != network &&
                    connectivityManager.getNetworkCapabilities(active)
                        ?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
                trySend(stillOnline)
            }

            override fun onUnavailable() {
                trySend(isNetworkAvailable())
            }
        }

        val registered = try {
            connectivityManager.registerDefaultNetworkCallback(callback)
            true
        } catch (e: Exception) {
            Timber.w(e, "Failed to register default network callback")
            false
        }

        awaitClose {
            if (registered) {
                try {
                    connectivityManager.unregisterNetworkCallback(callback)
                } catch (e: Exception) {
                    Timber.w(e, "Failed to unregister default network callback")
                }
            }
        }
    }.distinctUntilChanged()
}