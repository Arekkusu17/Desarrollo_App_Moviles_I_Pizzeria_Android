package com.example.pizzeriaapp.persistencia

import android.util.AtomicFile
import com.example.pizzeriaapp.domain.Cliente
import com.example.pizzeriaapp.domain.OrderStatus
import com.example.pizzeriaapp.domain.Pedido
import com.example.pizzeriaapp.domain.Pizzeria
import com.example.pizzeriaapp.domain.ProductCategory
import com.example.pizzeriaapp.domain.Producto
import com.example.pizzeriaapp.domain.PromotionalCombo
import com.example.pizzeriaapp.domain.PromotionalPizza
import com.example.pizzeriaapp.domain.Repartidor
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileNotFoundException
import java.time.LocalDate

internal data class RegistroPedidos(
    val pizzeria: Pizzeria = Pizzeria(),
    val pedidos: List<Pedido> = emptyList()
)

internal class ArchivoPedidos(directorio: File) {
    private val archivo = AtomicFile(File(directorio, "pedidos.json"))

    fun leer(): RegistroPedidos {
        val contenido = try {
            archivo.readFully().decodeToString()
        } catch (error: FileNotFoundException) {
            if (archivo.baseFile.exists()) throw error
            return RegistroPedidos()
        }
        val raiz = JSONObject(contenido)
        val repartidores = raiz.getJSONArray("repartidores").map {
            Repartidor(getString("nombre"), getString("contacto"), getInt("km"), getBoolean("disponible"))
        }
        val pizzeria = Pizzeria(raiz.getJSONObject("stock").cantidades(), repartidores)
        val pedidos = raiz.getJSONArray("pedidos").map {
            val cliente = getJSONObject("cliente").run {
                Cliente(getString("nombre"), getString("contacto"), getString("correo"), getString("direccion"), getInt("km"))
            }
            val productos = getJSONArray("productos").map {
                val nombre = getString("nombre")
                val precio = getString("precio").toBigDecimal()
                val ingredientes = getJSONObject("ingredientes").cantidades()
                val producto = when (getString("tipo")) {
                    "pizza_promocional" -> PromotionalPizza(nombre, precio, ingredientes)
                    "combo_promocional" -> PromotionalCombo(nombre, precio, ingredientes)
                    else -> Producto(nombre, precio, ingredientes, ProductCategory.valueOf(getString("categoria")))
                }
                List(getInt("cantidad")) { producto }
            }.flatten()
            Pedido(
                getInt("id"), cliente, productos, optString("notas").takeIf(String::isNotEmpty),
                LocalDate.parse(getString("fecha")), OrderStatus.valueOf(getString("estado")),
                optInt("repartidor", -1).takeIf { it >= 0 }?.let(repartidores::get)
            )
        }
        return RegistroPedidos(pizzeria, pedidos)
    }

    fun guardar(registro: RegistroPedidos) {
        val repartidores = registro.pizzeria.repartidores()
        val raiz = JSONObject()
            .put("stock", JSONObject(registro.pizzeria.stock()))
            .put("repartidores", JSONArray(repartidores.map {
                JSONObject().put("nombre", it.nombre).put("contacto", it.contacto)
                    .put("km", it.locationKm).put("disponible", it.available)
            }))
            .put("pedidos", JSONArray(registro.pedidos.map { pedido ->
                val cliente = pedido.cliente
                JSONObject()
                    .put("id", pedido.id).put("fecha", pedido.date.toString()).put("estado", pedido.estado.name)
                    .put("repartidor", repartidores.indexOf(pedido.repartidor))
                    .put("notas", pedido.notas.orEmpty())
                    .put("cliente", JSONObject().put("nombre", cliente.nombre).put("contacto", cliente.contacto)
                        .put("correo", cliente.correo).put("direccion", cliente.direccion).put("km", cliente.locationKm))
                    .put("productos", JSONArray(pedido.productos.groupingBy { it }.eachCount().map { (producto, cantidad) ->
                        val tipo = when (producto) {
                            is PromotionalPizza -> "pizza_promocional"
                            is PromotionalCombo -> "combo_promocional"
                            else -> "normal"
                        }
                        JSONObject().put("nombre", producto.nombre).put("precio", producto.precio.toPlainString())
                            .put("ingredientes", JSONObject(producto.ingredientes)).put("categoria", producto.category.name)
                            .put("tipo", tipo).put("cantidad", cantidad)
                    }))
            }))

        val salida = archivo.startWrite()
        try {
            salida.write(raiz.toString().encodeToByteArray())
            archivo.finishWrite(salida)
        } catch (error: Exception) {
            archivo.failWrite(salida)
            throw error
        }
    }

    private fun JSONObject.cantidades() = keys().asSequence().associateWith(::getInt)

    private fun <T> JSONArray.map(leer: JSONObject.() -> T): List<T> =
        List(length()) { getJSONObject(it).leer() }
}
