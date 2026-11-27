package com.example.pizzeriaapp

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.pizzeriaapp.domain.Cliente
import com.example.pizzeriaapp.domain.Pedido
import com.example.pizzeriaapp.domain.Pizzeria
import com.example.pizzeriaapp.domain.Producto

class PedidosViewModel : ViewModel() {
    private val pizzeria = Pizzeria()
    private val pedidos = mutableListOf<Pedido>()

    val catalogo = pizzeria.catalogo

    var stock by mutableStateOf(pizzeria.stock())
        private set

    var historial by mutableStateOf(emptyList<PedidoVisible>())
        private set

    fun confirmar(cliente: Cliente, productos: List<Producto>, notas: String?) {
        val pedido = pizzeria.confirmar(pedidos.size + 1, cliente, productos, notas)
        pedidos.add(pedido)
        stock = pizzeria.stock()
        actualizarHistorial()
    }

    fun avanzar(id: Int) {
        pizzeria.avanzar(pedidos.first { it.id == id })
        actualizarHistorial()
    }

    fun reabastecer(ingrediente: String) {
        pizzeria.reabastecer(ingrediente, 1)
        stock = pizzeria.stock()
    }

    private fun actualizarHistorial() {
        historial = pedidos.asReversed().map { pedido ->
            PedidoVisible(
                id = pedido.id,
                cliente = pedido.cliente.nombre,
                estado = pedido.estado,
                repartidor = pedido.repartidor?.nombre,
                productos = pedido.productos.groupingBy { it }.eachCount(),
                totales = pedido.calcularTotal(),
                notas = pedido.notas
            )
        }
    }
}
