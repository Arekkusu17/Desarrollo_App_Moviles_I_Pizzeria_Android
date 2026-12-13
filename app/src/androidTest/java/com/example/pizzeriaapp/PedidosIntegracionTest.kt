package com.example.pizzeriaapp

import android.content.Intent
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.pizzeriaapp.domain.Cliente
import com.example.pizzeriaapp.domain.OrderStatus
import com.example.pizzeriaapp.domain.calculateTotals
import com.example.pizzeriaapp.persistencia.ArchivoPedidos
import com.example.pizzeriaapp.persistencia.ContratosPedidos
import com.example.pizzeriaapp.persistencia.PedidosRepositorio
import com.example.pizzeriaapp.persistencia.pedidosCsv
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.nio.file.Files
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class PedidosIntegracionTest {
    private val contexto = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun conservaPedidoPrecioInventarioYRepartidorAlReabrir() = conRepositorio { archivo, repositorio ->
        val producto = repositorio.catalogo.first()
        assertTrue(repositorio.confirmar(cliente, listOf(producto), "Sin cortar"))
        val confirmado = repositorio.estado.value.pedidos.single()
        assertEquals("Repartidor A", confirmado.repartidor)
        val total = calculateTotals(listOf(producto), date = LocalDate.now()).total
        assertEquals(total, confirmado.totales.total)
        assertEquals(9, repositorio.estado.value.stock["Masa"])
        assertFalse(repositorio.confirmar(cliente, List(100) { producto }, null))
        assertEquals(1, repositorio.estado.value.pedidos.size)
        assertEquals(9, repositorio.estado.value.stock["Masa"])
        assertNull(repositorio.avanzar(1, OrderStatus.READY))

        assertEquals(OrderStatus.READY, repositorio.avanzar(1, OrderStatus.PREPARING)?.estado)
        assertEquals(OrderStatus.ON_THE_WAY, repositorio.avanzar(1, OrderStatus.READY)?.estado)

        val reabierto = PedidosRepositorio(archivo, contexto.contentResolver)
        reabierto.cargar()
        assertEquals(OrderStatus.ON_THE_WAY, reabierto.estado.value.pedidos.single().estado)
        assertFalse(reabierto.estado.value.repartidores.first().disponible)
        assertEquals("Sin cortar", reabierto.estado.value.pedidos.single().notas)
        assertEquals(OrderStatus.DELIVERED, reabierto.avanzar(1, OrderStatus.ON_THE_WAY)?.estado)
        assertTrue(reabierto.estado.value.repartidores.first().disponible)
        assertEquals(total, reabierto.estado.value.pedidos.single().totales.total)
        assertEquals("_id,estado,total_clp\n1,DELIVERED,${total.toPlainString()}\n", pedidosCsv(reabierto.exportar()))
    }

    @Test
    fun proveedorAbreCsvDeSoloLectura() {
        val resolver = contexto.contentResolver
        val uri = ContratosPedidos.uri
        assertEquals("text/csv", resolver.getType(uri))
        val csv = resolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        assertNotNull(csv)
        assertTrue(checkNotNull(csv).startsWith("_id,estado,total_clp\n"))
        assertTrue(runCatching { resolver.openFileDescriptor(uri, "w")?.close() }.isFailure)
    }

    @Test
    fun validaEnlaceYReconoceEventoDeAlimentacion() {
        assertEquals(4, pedidoDelEnlace(Uri.parse("pizzeria://pedidos/confirmacion/4")))
        assertNull(pedidoDelEnlace(Uri.parse("pizzeria://otra/confirmacion/4")))
        assertNull(pedidoDelEnlace(Uri.parse("pizzeria://pedidos/confirmacion/0")))
        var mensaje: String? = null
        val receiver = AlimentacionReceiver { mensaje = it }
        receiver.onReceive(contexto, Intent(Intent.ACTION_POWER_CONNECTED))
        assertEquals("Cargador conectado.", mensaje)
        receiver.onReceive(contexto, Intent(Intent.ACTION_POWER_DISCONNECTED))
        assertEquals("Cargador desconectado.", mensaje)
    }

    private fun conRepositorio(prueba: suspend (ArchivoPedidos, PedidosRepositorio) -> Unit) = runBlocking {
        val directorio = Files.createTempDirectory(contexto.cacheDir.toPath(), "pedidos-prueba").toFile()
        try {
            val archivo = ArchivoPedidos(directorio)
            prueba(archivo, PedidosRepositorio(archivo, contexto.contentResolver))
        } finally {
            directorio.deleteRecursively()
        }
    }

    private val cliente = Cliente("Ana de prueba", "123456789", "ana@example.com", "Calle de prueba", 2)
}
