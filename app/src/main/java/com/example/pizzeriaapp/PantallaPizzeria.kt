package com.example.pizzeriaapp

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.pizzeriaapp.domain.Cliente
import com.example.pizzeriaapp.domain.ORDER_QUANTITY_RANGE
import com.example.pizzeriaapp.domain.OrderStatus
import com.example.pizzeriaapp.domain.OrderTotals
import com.example.pizzeriaapp.domain.Producto
import com.example.pizzeriaapp.domain.calculateTotals
import com.example.pizzeriaapp.domain.money
import com.example.pizzeriaapp.domain.promotion
import java.time.LocalDate

data class PedidoVisible(
    val id: Int,
    val cliente: String,
    val estado: OrderStatus,
    val repartidor: String?,
    val productos: Map<Producto, Int>,
    val totales: OrderTotals,
    val notas: String?
)

@Composable
fun PantallaPizzeria(pedidos: PedidosViewModel, modifier: Modifier = Modifier) {
    val catalogo = pedidos.catalogo
    var cantidades by rememberSaveable { mutableStateOf(IntArray(catalogo.size)) }
    var nombre by rememberSaveable { mutableStateOf("") }
    var telefono by rememberSaveable { mutableStateOf("") }
    var correo by rememberSaveable { mutableStateOf("") }
    var direccion by rememberSaveable { mutableStateOf("") }
    var distancia by rememberSaveable { mutableStateOf("") }
    var notas by rememberSaveable { mutableStateOf("") }
    var errorPedido by rememberSaveable { mutableStateOf<String?>(null) }
    var errorEstado by rememberSaveable { mutableStateOf<String?>(null) }
    var mostrarStock by rememberSaveable { mutableStateOf(false) }

    val seleccion = catalogo.flatMapIndexed { index, producto -> List(cantidades[index]) { producto } }

    LazyColumn(
        modifier = modifier.imePadding().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 16.dp)
    ) {
        item {
            Greeting()
        }
        items(catalogo.size) { index ->
            val producto = catalogo[index]
            val cantidad = cantidades[index]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(producto.nombre, style = MaterialTheme.typography.titleMedium)
                    Text(money(producto.precio))
                    producto.promotion()?.let { Text("${it.percentage} % de descuento") }
                }
                TextButton(
                    enabled = cantidad > 0,
                    onClick = { cantidades = cantidades.copyOf().also { it[index]-- } }
                ) { Text("−") }
                Text(cantidad.toString())
                TextButton(
                    enabled = cantidad < ORDER_QUANTITY_RANGE.last,
                    onClick = { cantidades = cantidades.copyOf().also { it[index]++ } }
                ) { Text("+") }
            }
        }
        item {
            if (seleccion.isNotEmpty()) Resumen(calculateTotals(seleccion, date = LocalDate.now()))
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Datos para el pedido", style = MaterialTheme.typography.titleLarge)
                Campo("Nombre", nombre, { nombre = it })
                Campo("Teléfono o contacto", telefono, { telefono = it }, KeyboardType.Phone)
                Campo("Correo", correo, { correo = it }, KeyboardType.Email)
                Campo("Dirección", direccion, { direccion = it })
                Campo("Ubicación en km (0 a 100)", distancia, { distancia = it }, KeyboardType.Number)
                Campo("Notas (opcional)", notas, { notas = it })
                errorPedido?.let { Text(it, color = MaterialTheme.colorScheme.error) }

                Button(
                    enabled = seleccion.isNotEmpty(),
                    onClick = {
                        try {
                            val km = requireNotNull(distancia.trim().toIntOrNull()) {
                                "Ingresa la ubicación como un número entero de kilómetros."
                            }
                            require(correo.isNotBlank()) { "Ingresa un correo de contacto." }
                            val cliente = Cliente(nombre.trim(), telefono.trim(), correo.trim(), direccion.trim(), km)
                            pedidos.confirmar(cliente, seleccion, notas.trim().ifEmpty { null })
                            cantidades = IntArray(catalogo.size)
                            notas = ""
                            errorPedido = null
                        } catch (error: IllegalArgumentException) {
                            errorPedido = error.message
                        }
                    }
                ) { Text("Confirmar pedido") }
            }
        }
        item {
            TextButton(onClick = { mostrarStock = !mostrarStock }) {
                Text(if (mostrarStock) "Ocultar inventario" else "Ver inventario")
            }
            if (mostrarStock) {
                pedidos.stock.forEach { (ingrediente, cantidad) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$ingrediente: $cantidad", Modifier.weight(1f))
                        TextButton(
                            enabled = cantidad < Int.MAX_VALUE,
                            onClick = { pedidos.reabastecer(ingrediente) }
                        ) { Text("Agregar 1") }
                    }
                }
            }
        }
        item {
            Text("Pedidos de la sesión", style = MaterialTheme.typography.titleLarge)
            if (pedidos.historial.isEmpty()) Text("Todavía no hay pedidos confirmados.")
            errorEstado?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        }
        items(pedidos.historial, key = { it.id }) { pedido ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Pedido #${pedido.id} · ${pedido.cliente}", style = MaterialTheme.typography.titleMedium)
                    Text(pedido.productos.entries.joinToString { (producto, cantidad) -> "${producto.nombre} × $cantidad" })
                    Text("${pedido.estado.label} · ${pedido.repartidor ?: "Por asignar"}")
                    pedido.notas?.let { Text(it) }
                    Resumen(pedido.totales)
                    if (pedido.estado != OrderStatus.DELIVERED) {
                        TextButton(onClick = {
                            try {
                                pedidos.avanzar(pedido.id)
                                errorEstado = null
                            } catch (error: IllegalStateException) {
                                errorEstado = "Pedido #${pedido.id}. ${error.message}"
                            }
                        }) { Text("Avanzar estado") }
                    }
                }
            }
        }
    }
}

@Composable
fun Greeting() {
    Text(stringResource(R.string.bienvenida), style = MaterialTheme.typography.headlineSmall)
}

@Composable
private fun Campo(etiqueta: String, valor: String, cambiar: (String) -> Unit, tipo: KeyboardType = KeyboardType.Text) {
    OutlinedTextField(
        value = valor,
        onValueChange = cambiar,
        label = { Text(etiqueta) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = tipo),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
private fun Resumen(totales: OrderTotals) {
    Column {
        Text("Subtotal: ${money(totales.subtotal)}")
        Text("Descuento: ${money(totales.discount)}")
        Text("Impuesto (19 %): ${money(totales.tax)}")
        Text("Total: ${money(totales.total)}", style = MaterialTheme.typography.titleMedium)
    }
}
