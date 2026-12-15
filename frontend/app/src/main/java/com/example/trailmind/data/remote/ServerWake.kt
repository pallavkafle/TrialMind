package com.example.trailmind.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.SystemClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

// the free host sleeps when idle; this waits for it to answer before the app starts using it
object ServerWake {
    private const val SLOW_AFTER_MS = 2_500L
    private const val RETRY_MS = 3_000L

    private val client = OkHttpClient.Builder()
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    fun hasNetwork(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private suspend fun ping(): Boolean = suspendCancellableCoroutine { cont ->
        val call = client.newCall(Request.Builder().url(ApiClient.baseUrl + "api/health").build())
        cont.invokeOnCancellation { call.cancel() }
        call.enqueue(object : Callback {
            override fun onFailure(call: Call, e: IOException) = cont.resume(false)
            override fun onResponse(call: Call, response: Response) =
                cont.resume(response.use { it.isSuccessful })
        })
    }

    // true once the server answers; false if it still has not after maxWaitMs.
    // onSlow is called once, when the first answer takes longer than a normal request.
    suspend fun awaitReady(maxWaitMs: Long = 70_000L, onSlow: () -> Unit): Boolean {
        val start = SystemClock.elapsedRealtime()
        var announced = false
        while (SystemClock.elapsedRealtime() - start < maxWaitMs) {
            if (withTimeoutOrNull(SLOW_AFTER_MS) { ping() } == true) return true
            if (!announced) {
                announced = true
                onSlow()
            }
            delay(RETRY_MS)
        }
        return false
    }
}
