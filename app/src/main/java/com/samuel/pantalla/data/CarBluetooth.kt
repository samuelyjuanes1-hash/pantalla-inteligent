package com.samuel.pantalla.data

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.samuel.pantalla.MainActivity
import com.samuel.pantalla.PantallaApp
import com.samuel.pantalla.R
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Detecta el Bluetooth del carro ("My Radio") para abrir el modo Carro solo. */
object CarBluetooth {
    const val CAR_NAME = "My Radio"

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected
    private var registered = false

    fun markConnected() { _connected.value = true }

    fun canRead(ctx: Context) = Build.VERSION.SDK_INT < 31 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission")
    fun isCar(ctx: Context, device: BluetoothDevice?): Boolean {
        if (device == null || !canRead(ctx)) return false
        val name = runCatching { device.name }.getOrNull() ?: return false
        return name.contains(CAR_NAME, ignoreCase = true)
    }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            @Suppress("DEPRECATION")
            val dev: BluetoothDevice? = i.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
            if (!isCar(c, dev)) return
            when (i.action) {
                BluetoothDevice.ACTION_ACL_CONNECTED -> _connected.value = true
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> _connected.value = false
            }
        }
    }

    /** Mientras la app está abierta escucha conexiones y revisa si ya está conectado. */
    @SuppressLint("MissingPermission")
    fun register(ctx: Context) {
        val app = ctx.applicationContext
        if (!registered) {
            registered = true
            val f = IntentFilter().apply {
                addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
                addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            }
            ContextCompat.registerReceiver(app, receiver, f, ContextCompat.RECEIVER_EXPORTED)
        }
        if (!canRead(app)) return
        val adapter = app.getSystemService(BluetoothManager::class.java)?.adapter ?: return
        runCatching {
            adapter.getProfileProxy(app, object : BluetoothProfile.ServiceListener {
                override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                    if (proxy.connectedDevices.any { isCar(app, it) }) _connected.value = true
                    adapter.closeProfileProxy(profile, proxy)
                }
                override fun onServiceDisconnected(profile: Int) {}
            }, BluetoothProfile.A2DP)
        }
    }
}

/** Con la app cerrada: al conectar My Radio intenta abrir el modo Carro o deja un aviso para abrirlo. */
class CarBluetoothReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
        @Suppress("DEPRECATION")
        val dev: BluetoothDevice? = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        if (!CarBluetooth.isCar(context, dev)) return
        CarBluetooth.markConnected()
        val open = Intent(context, MainActivity::class.java)
            .putExtra(MainActivity.EXTRA_CAR, true)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        runCatching { context.startActivity(open) }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
            val pi = PendingIntent.getActivity(context, 7, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            val n = NotificationCompat.Builder(context, PantallaApp.CHANNEL_REMINDERS)
                .setSmallIcon(R.drawable.ic_launcher_foreground)
                .setContentTitle("Conectado a My Radio")
                .setContentText("Toca para abrir el modo Carro")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            NotificationManagerCompat.from(context).notify(7007, n)
        }
    }
}
