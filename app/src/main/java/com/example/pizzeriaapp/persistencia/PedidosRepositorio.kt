package com.example.pizzeriaapp.persistencia

import android.content.ContentResolver
import android.util.Log
import com.example.pizzeriaapp.domain.Cliente
import com.example.pizzeriaapp.domain.OrderStatus
import com.example.pizzeriaapp.domain.OrderTotals
import com.example.pizzeriaapp.domain.Pedido
import com.example.pizzeriaapp.domain.Pizzeria
import com.example.pizzeriaapp.domain.Producto
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal data class PedidoVisible(
    val id: Int,
    val cliente: String,
    val estado: OrderStatus,
    val repartidor: String?,
    val productos: Map<Producto, Int>,
    val totales: OrderTotals,
    val notas: String?
)

internal data class RepartidorVisible(val nombre: String, val km: Int, val disponible: Boolean)

internal data class EstadoPedidos(
    val cargado: Boolean = false,
    val proceso: String? = "Cargando pedidos…",
    val error: String? = null,
    val pedidos: List<PedidoVisible> = emptyList(),
    val stock: Map<String, Int> = emptyMap(),
    val repartidores: List<RepartidorVisible> = emptyList()
)

internal class PedidosRepositorio(
    private val archivo: ArchivoPedidos,
    private val resolver: ContentResolver
) {
    val catalogo = Pizzeria().catalogo
    private val operaciones = Mutex()
    private val estadoInterno = MutableStateFlow(EstadoPedidos())
    val estado = estadoInterno.asStateFlow()

    suspend fun cargar(forzar: Boolean = false) = operaciones.withLock {
        if (!forzar && estado.value.cargado) return@withLock
        ejecutar(if (estado.value.cargado) "Actualizando pedidos…" else "Cargando pedidos…") {
            publicar(archivo.leer())
        }
    }

    suspend fun confirmar(cliente: Cliente, productos: List<Producto>, notas: String?): Boolean =
        guardar("Guardando el pedido…") { registro ->
            val id = (registro.pedidos.maxOfOrNull { it.id } ?: 0) + 1
            registro.copy(pedidos = registro.pedidos + registro.pizzeria.confirmar(id, cliente, productos, notas))
        }

    suspend fun avanzar(id: Int, esperado: OrderStatus): PedidoVisible? = operaciones.withLock {
        var cambiado: PedidoVisible? = null
        guardarConBloqueo("Actualizando el estado del pedido…") { registro ->
            val pedido = registro.pedidos.firstOrNull { it.id == id }
            check(pedido?.estado == esperado) { "El pedido cambió. Revisa su estado e inténtalo de nuevo." }
            registro.pizzeria.avanzar(checkNotNull(pedido))
            cambiado = pedido.visible()
            registro
        }.let { if (it) cambiado else null }
    }

    suspend fun reabastecer(ingrediente: String) = guardar("Actualizando el inventario…") {
        it.pizzeria.reabastecer(ingrediente, 1)
        it
    }

    suspend fun exportar(): List<PedidoVisible> = operaciones.withLock {
        withContext(Dispatchers.IO) { archivo.leer().pedidos.map { it.visible() } }
    }

    private suspend fun guardar(mensaje: String, cambio: (RegistroPedidos) -> RegistroPedidos) =
        operaciones.withLock { guardarConBloqueo(mensaje, cambio) }

    private suspend fun guardarConBloqueo(mensaje: String, cambio: (RegistroPedidos) -> RegistroPedidos): Boolean =
        ejecutar(mensaje) {
            // Trabaja sobre una copia leída del disco. Un error conserva el último estado confirmado.
            val actualizado = cambio(archivo.leer())
            archivo.guardar(actualizado)
            publicar(actualizado)
            resolver.notifyChange(ContratosPedidos.uri, null)
        }

    private suspend fun ejecutar(mensaje: String, accion: () -> Unit): Boolean {
        estadoInterno.value = estado.value.copy(proceso = mensaje, error = null)
        return try {
            withContext(Dispatchers.IO) { accion() }
            true
        } catch (error: CancellationException) {
            throw error
        } catch (error: IllegalArgumentException) {
            estadoInterno.value = estado.value.copy(error = error.message)
            false
        } catch (error: IllegalStateException) {
            estadoInterno.value = estado.value.copy(error = error.message)
            false
        } catch (error: Exception) {
            Log.e("Pizzeria", "Operación de pedidos fallida", error)
            estadoInterno.value = estado.value.copy(error = if (estado.value.cargado) {
                "No pudimos completar el cambio. Inténtalo de nuevo."
            } else {
                "No pudimos cargar los pedidos. Inténtalo de nuevo."
            })
            false
        } finally {
            estadoInterno.value = estado.value.copy(proceso = null)
        }
    }

    private fun publicar(registro: RegistroPedidos) {
        estadoInterno.value = EstadoPedidos(
            cargado = true,
            proceso = estado.value.proceso,
            pedidos = registro.pedidos.asReversed().map { it.visible() },
            stock = registro.pizzeria.stock(),
            repartidores = registro.pizzeria.repartidores().map { RepartidorVisible(it.nombre, it.locationKm, it.available) }
        )
    }

    private fun Pedido.visible() = PedidoVisible(
        id, cliente.nombre, estado, repartidor?.nombre, productos.groupingBy { it }.eachCount(),
        calcularTotal(), notas
    )
}
