package com.example.pizzeriaapp

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import com.example.pizzeriaapp.persistencia.ArchivoPedidos
import com.example.pizzeriaapp.persistencia.PedidosRepositorio
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

class PizzeriaApplication : Application() {
    internal val repositorio by lazy { PedidosRepositorio(ArchivoPedidos(filesDir), contentResolver) }
    private val alimentacionInterna = MutableStateFlow<String?>(null)
    internal val alimentacion = alimentacionInterna.asStateFlow()

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(this, AlimentacionReceiver { mensaje ->
            alimentacionInterna.value = mensaje
        }, IntentFilter().apply {
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }, ContextCompat.RECEIVER_NOT_EXPORTED)
    }
}

internal class AlimentacionReceiver(private val informar: (String) -> Unit) : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_POWER_CONNECTED -> informar("Cargador conectado.")
            Intent.ACTION_POWER_DISCONNECTED -> informar("Cargador desconectado.")
        }
    }
}
