package com.example.pizzeriaapp

import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.annotation.DrawableRes
import com.example.pizzeriaapp.domain.ORDER_QUANTITY_RANGE
import com.example.pizzeriaapp.domain.OrderStatus
import com.example.pizzeriaapp.domain.OrderTotals
import com.example.pizzeriaapp.domain.calculateTotals
import com.example.pizzeriaapp.domain.money
import com.example.pizzeriaapp.domain.promotion
import com.example.pizzeriaapp.persistencia.EstadoPedidos
import com.example.pizzeriaapp.persistencia.PedidoVisible
import com.example.pizzeriaapp.ui.theme.TomateOscuro
import java.time.LocalDate

@Composable
internal fun InicioPizzeria(
    estado: EstadoPedidos,
    alimentacion: String?,
    recargar: () -> Unit,
    modifier: Modifier,
    pedidos: () -> Unit,
    clientes: () -> Unit,
    repartidores: () -> Unit
) {
    val esquema = MaterialTheme.colorScheme
    val accesos: LazyListScope.(Boolean) -> Unit = { amplio ->
        item { Text("Operación", style = MaterialTheme.typography.titleLarge) }
        item { Acceso("Pedidos", "Crear y seguir pedidos", R.drawable.ic_pedidos, pedidos, amplio) }
        item { Acceso("Clientes", "Consultar clientes con pedidos", R.drawable.ic_clientes, clientes, amplio) }
        item { Acceso("Repartidores", "Ver disponibilidad y ubicación", R.drawable.ic_repartidores, repartidores, amplio) }
    }
    val estadoInicio: LazyListScope.() -> Unit = {
        alimentacion?.let { mensaje ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = esquema.secondaryContainer,
                    contentColor = esquema.onSecondaryContainer
                ) {
                    Text(mensaje, Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
        }
        if (estado.cargado) item {
            TextButton(recargar, enabled = estado.proceso == null) { Text("Actualizar datos") }
        }
    }
    ColumnasPizzeria(
        modifier = modifier,
        pesoIzquierdo = 1f,
        compacto = {
            item { ResumenInicio(estado) }
            mensajes(estado, recargar)
            accesos(false)
            estadoInicio()
        },
        izquierda = {
            item { ResumenInicio(estado, amplio = true) }
            mensajes(estado, recargar)
            estadoInicio()
        },
        derecha = { accesos(true) }
    )
}

@Composable
private fun ResumenInicio(estado: EstadoPedidos, amplio: Boolean = false) {
    Surface(
        modifier = Modifier.fillMaxWidth().heightIn(min = if (amplio) 360.dp else 0.dp),
        shape = RoundedCornerShape(24.dp),
        color = TomateOscuro,
        contentColor = Color(0xFFFFF3E8)
    ) {
        Column(
            modifier = Modifier.padding(if (amplio) 32.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (amplio) 24.dp else 14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                val titulo = MaterialTheme.typography.headlineLarge
                Text(
                    "Pizzería", Modifier.weight(1f),
                    style = if (amplio) titulo.copy(fontSize = 48.sp, lineHeight = 54.sp) else titulo
                )
                Surface(shape = RoundedCornerShape(18.dp), color = Color(0xFF994D34)) {
                    Image(
                        painterResource(R.drawable.ic_pizza), contentDescription = "Logo de la pizzería",
                        modifier = Modifier.padding(12.dp).size(if (amplio) 46.dp else 34.dp),
                        colorFilter = ColorFilter.tint(Color(0xFFFFE4AB))
                    )
                }
            }
            Text(
                "Gestiona la preparación y la entrega de tus pedidos.",
                style = if (amplio) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyLarge
            )
            if (estado.cargado) {
                HorizontalDivider(color = Color(0xFFAD6D55))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Pedidos registrados: ${estado.pedidos.size}",
                        style = if (amplio) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium
                    )
                    if (amplio) {
                        val entregados = estado.pedidos.count { it.estado == OrderStatus.DELIVERED }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                            Text("En curso: ${estado.pedidos.size - entregados}")
                            Text("Entregados: $entregados")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Acceso(
    titulo: String,
    descripcion: String,
    @DrawableRes icono: Int,
    abrir: () -> Unit,
    amplio: Boolean
) {
    val esquema = MaterialTheme.colorScheme
    Surface(
        onClick = abrir,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = esquema.surface,
        border = BorderStroke(1.dp, esquema.outlineVariant)
    ) {
        Row(
            modifier = Modifier.heightIn(min = if (amplio) 104.dp else 0.dp)
                .padding(if (amplio) 20.dp else 14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(shape = RoundedCornerShape(12.dp), color = esquema.primaryContainer,
                contentColor = esquema.onPrimaryContainer) {
                Box(Modifier.size(if (amplio) 56.dp else 44.dp), contentAlignment = Alignment.Center) {
                    Icon(painterResource(icono), contentDescription = null)
                }
            }
            Column(Modifier.weight(1f)) {
                Text(titulo, style = if (amplio) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium)
                Text(descripcion, style = MaterialTheme.typography.bodyMedium, color = esquema.onSurfaceVariant)
            }
            Icon(painterResource(R.drawable.ic_siguiente), contentDescription = null, tint = esquema.primary)
        }
    }
}

@Composable
internal fun FormularioPedido(
    modelo: PedidosViewModel,
    estado: EstadoPedidos,
    modifier: Modifier,
    finalizado: () -> Unit
) {
    val borrador = modelo.borrador
    val seleccion = modelo.seleccion()
    val habilitado = estado.cargado && estado.proceso == null && !modelo.guardando && !modelo.guardado
    BackHandler(enabled = modelo.guardando) {}
    LaunchedEffect(modelo.guardado) {
        if (modelo.guardado) finalizado()
    }

    var mostrarStock by rememberSaveable { mutableStateOf(false) }
    val progreso: LazyListScope.() -> Unit = {
        if (!modelo.guardando) {
            mensajes(estado.copy(error = estado.error.takeUnless { estado.cargado }), modelo::recargar)
        }
    }
    val catalogo: LazyListScope.() -> Unit = {
        item { Text("Catálogo", style = MaterialTheme.typography.titleLarge) }
        items(modelo.catalogo.size) { indice ->
            val producto = modelo.catalogo[indice]
            val cantidad = borrador.cantidades[indice] ?: 0
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(producto.nombre, style = MaterialTheme.typography.titleMedium)
                        Text(money(producto.precio), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        producto.promotion()?.let {
                            Text("${it.percentage} % de descuento", color = MaterialTheme.colorScheme.secondary,
                                style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    TextButton(
                        enabled = habilitado && cantidad > 0,
                        onClick = { modelo.cantidad(indice, cantidad - 1) },
                        modifier = Modifier.semantics { contentDescription = "Quitar ${producto.nombre}" },
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) { Text("−") }
                    Text(cantidad.toString(), style = MaterialTheme.typography.titleMedium)
                    TextButton(
                        enabled = habilitado && cantidad < ORDER_QUANTITY_RANGE.last,
                        onClick = { modelo.cantidad(indice, cantidad + 1) },
                        modifier = Modifier.semantics { contentDescription = "Agregar ${producto.nombre}" },
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) { Text("+") }
                }
            }
        }
        if (seleccion.isNotEmpty()) item {
            Panel { Resumen(calculateTotals(seleccion, date = LocalDate.now())) }
        }
    }
    val datos: LazyListScope.(Boolean) -> Unit = { amplio ->
        item { Text("Datos del cliente", style = MaterialTheme.typography.titleLarge) }
        items(DatoPedido.entries) { dato ->
            val error = borrador.error(dato).takeIf { dato in borrador.datos }
            OutlinedTextField(
                value = borrador.valor(dato),
                onValueChange = { modelo.editar(dato, it) },
                label = { Text(dato.etiqueta) },
                enabled = habilitado,
                singleLine = dato != DatoPedido.NOTAS,
                isError = error != null,
                supportingText = error?.let { { Text(it) } },
                keyboardOptions = KeyboardOptions(keyboardType = when (dato) {
                    DatoPedido.CONTACTO -> KeyboardType.Phone
                    DatoPedido.CORREO -> KeyboardType.Email
                    DatoPedido.DISTANCIA -> KeyboardType.Number
                    else -> KeyboardType.Text
                }),
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (seleccion.isEmpty()) Text("Selecciona al menos un producto.")
                if (estado.error != null) MensajeError(estado.error)
                Button(
                    onClick = modelo::confirmar,
                    modifier = Modifier.fillMaxWidth().heightIn(min = if (amplio) 64.dp else 0.dp),
                    enabled = habilitado && seleccion.isNotEmpty() && DatoPedido.entries.none { borrador.error(it) != null }
                ) { Text("Confirmar pedido") }
                if (modelo.guardando) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                    Text("Guardando el pedido…", modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
            }
        }
    }
    val inventario: LazyListScope.() -> Unit = {
        item {
            TextButton(onClick = { mostrarStock = !mostrarStock }) {
                Text(if (mostrarStock) "Ocultar inventario" else "Ver inventario")
            }
            if (mostrarStock) {
                estado.stock.forEach { (ingrediente, cantidad) ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("$ingrediente: $cantidad", Modifier.weight(1f))
                        TextButton(
                            enabled = habilitado && cantidad < Int.MAX_VALUE,
                            onClick = { modelo.reabastecer(ingrediente) }
                        ) { Text("Agregar 1") }
                    }
                }
            }
        }
    }
    ColumnasPizzeria(
        modifier = modifier.imePadding(),
        pesoIzquierdo = 1f,
        compacto = {
            progreso()
            if (estado.cargado) {
                catalogo()
                datos(false)
                inventario()
            }
        },
        izquierda = {
            progreso()
            if (estado.cargado) {
                catalogo()
                inventario()
            }
        },
        derecha = { if (estado.cargado) datos(true) }
    )
}

@Composable
internal fun ListaPedidos(
    estado: EstadoPedidos,
    pedidoInicial: Int,
    modifier: Modifier,
    errorAviso: String?,
    permisoRechazado: Boolean,
    solicitarAvisos: (() -> Unit)?,
    recargar: () -> Unit,
    nuevo: () -> Unit,
    avanzar: (PedidoVisible) -> Unit,
    compartir: (PedidoVisible) -> Unit,
    exportar: () -> Unit
) {
    var pedidoActivo by rememberSaveable(pedidoInicial) { mutableStateOf(pedidoInicial) }
    val habilitado = estado.cargado && estado.proceso == null
    val pedidos = estado.pedidos.filter { pedidoActivo == 0 || pedidoActivo == it.id }

    val acciones: LazyListScope.(Boolean) -> Unit = { amplio ->
        mensajes(estado, recargar)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    nuevo,
                    modifier = Modifier.fillMaxWidth().heightIn(min = if (amplio) 64.dp else 0.dp),
                    enabled = habilitado
                ) { Text("Nuevo pedido") }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (estado.pedidos.isNotEmpty()) {
                        if (amplio) {
                            OutlinedButton(exportar, Modifier.fillMaxWidth().heightIn(min = 56.dp), enabled = habilitado) {
                                Text("Exportar pedidos (CSV)")
                            }
                        } else {
                            TextButton(exportar, enabled = habilitado) { Text("Exportar pedidos (CSV)") }
                        }
                    }
                    if (solicitarAvisos != null) {
                        TextButton(solicitarAvisos) { Text("Habilitar avisos de pedidos") }
                    }
                }
                if (permisoRechazado) Text("Activa las notificaciones en los ajustes de Android para recibir avisos.")
                if (pedidoActivo != 0) TextButton(onClick = { pedidoActivo = 0 }) { Text("Ver todos los pedidos") }
            }
        }
    }
    val listado: LazyListScope.(Boolean) -> Unit = { amplio ->
        if (errorAviso != null) item { MensajeError(errorAviso) }
        if (estado.cargado && pedidos.isEmpty()) {
            item {
                Panel {
                    Text(
                        if (pedidoActivo == 0) "Todavía no hay pedidos confirmados."
                        else "El pedido #$pedidoActivo no está registrado en este dispositivo.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        items(pedidos, key = { it.id }) { pedido ->
            TarjetaPedido(pedido, habilitado, avanzar, compartir, amplio)
        }
    }
    ColumnasPizzeria(
        modifier = modifier,
        pesoIzquierdo = 0.58f,
        compacto = {
            acciones(false)
            listado(false)
        },
        izquierda = {
            item { Text("Acciones", style = MaterialTheme.typography.titleLarge) }
            acciones(true)
        },
        derecha = {
            if (estado.cargado) item {
                Text(
                    if (pedidoActivo == 0) "Pedidos registrados: ${pedidos.size}" else "Detalle del pedido",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            listado(true)
        }
    )
}

@Composable
private fun TarjetaPedido(
    pedido: PedidoVisible,
    habilitado: Boolean,
    avanzar: (PedidoVisible) -> Unit,
    compartir: (PedidoVisible) -> Unit,
    amplio: Boolean
) {
    var mostrarDesglose by rememberSaveable { mutableStateOf(false) }
    val esquema = MaterialTheme.colorScheme
    Panel {
        Text("Pedido #${pedido.id}", style = MaterialTheme.typography.labelLarge, color = esquema.onSurfaceVariant)
        Text(pedido.cliente, style = MaterialTheme.typography.titleLarge)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            EstadoPedido(pedido.estado)
            Text(pedido.repartidor ?: "Por asignar", Modifier.padding(vertical = 5.dp),
                color = esquema.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
        }
        Text(pedido.productos.entries.joinToString { (producto, cantidad) -> "${producto.nombre} × $cantidad" })
        pedido.notas?.let { Text(it, color = esquema.onSurfaceVariant) }
        HorizontalDivider(color = esquema.outlineVariant)
        if (mostrarDesglose) {
            Resumen(pedido.totales)
        } else {
            Importe("Total", money(pedido.totales.total), destacado = true)
        }
        TextButton(onClick = { mostrarDesglose = !mostrarDesglose }) {
            Text(if (mostrarDesglose) "Ocultar desglose" else "Ver desglose")
        }
        if (pedido.estado != OrderStatus.DELIVERED) {
            Button(
                onClick = { avanzar(pedido) },
                modifier = Modifier.fillMaxWidth().heightIn(min = if (amplio) 64.dp else 0.dp),
                enabled = habilitado
            ) {
                Text(when (pedido.estado) {
                    OrderStatus.PREPARING -> "Marcar como listo"
                    OrderStatus.READY -> "Enviar pedido"
                    else -> "Confirmar entrega"
                })
            }
        }
        OutlinedButton(
            onClick = { compartir(pedido) },
            modifier = Modifier.fillMaxWidth().heightIn(min = if (amplio) 56.dp else 0.dp)
        ) {
            Text("Compartir pedido")
        }
    }
}

@Composable
private fun EstadoPedido(estado: OrderStatus) {
    val esquema = MaterialTheme.colorScheme
    val (fondo, tinta) = when (estado) {
        OrderStatus.PREPARING -> esquema.tertiaryContainer to esquema.onTertiaryContainer
        OrderStatus.READY -> esquema.primaryContainer to esquema.onPrimaryContainer
        OrderStatus.ON_THE_WAY -> esquema.primary to esquema.onPrimary
        OrderStatus.DELIVERED -> esquema.secondaryContainer to esquema.onSecondaryContainer
    }
    Surface(shape = RoundedCornerShape(14.dp), color = fondo, contentColor = tinta) {
        Text(estado.label, Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun Panel(contenido: @Composable () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            contenido()
        }
    }
}

@Composable
internal fun DirectorioPizzeria(
    estado: EstadoPedidos,
    recargar: () -> Unit,
    filas: List<String>,
    vacio: String,
    modifier: Modifier
) {
    ListaPizzeria(modifier) {
        mensajes(estado, recargar)
        if (estado.cargado && filas.isEmpty()) item {
            Panel { Text(vacio, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(filas) { fila ->
            Panel { Text(fila, style = MaterialTheme.typography.titleMedium) }
        }
    }
}

@Composable
private fun ColumnasPizzeria(
    modifier: Modifier,
    pesoIzquierdo: Float,
    compacto: LazyListScope.() -> Unit,
    izquierda: LazyListScope.() -> Unit,
    derecha: LazyListScope.() -> Unit
) {
    val horizontal = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    BoxWithConstraints(modifier, contentAlignment = Alignment.TopCenter) {
        if (!horizontal || maxWidth < 760.dp) {
            ListaPizzeria(Modifier.fillMaxSize(), compacto)
        } else {
            Row(
                modifier = Modifier.widthIn(max = 1360.dp).fillMaxSize().padding(horizontal = 28.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                val relleno = PaddingValues(top = 20.dp, bottom = 24.dp)
                LazyColumn(
                    modifier = Modifier.weight(pesoIzquierdo),
                    contentPadding = relleno,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = izquierda
                )
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = relleno,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    content = derecha
                )
            }
        }
    }
}

@Composable
private fun ListaPizzeria(modifier: Modifier, contenido: LazyListScope.() -> Unit) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        LazyColumn(
            Modifier.widthIn(max = 680.dp).fillMaxWidth(),
            contentPadding = PaddingValues(start = 20.dp, top = 16.dp, end = 20.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            content = contenido
        )
    }
}

private fun LazyListScope.mensajes(estado: EstadoPedidos, recargar: () -> Unit) {
    val proceso = estado.proceso
    if (proceso != null) item {
        Column(
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            Text(proceso)
        }
    }
    val error = estado.error
    if (error != null) item {
        MensajeError(error)
        if (!estado.cargado) TextButton(recargar) { Text("Reintentar") }
    }
}

@Composable
private fun MensajeError(mensaje: String) {
    Text(mensaje, color = MaterialTheme.colorScheme.error,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
}

@Composable
private fun Resumen(totales: OrderTotals) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Importe("Subtotal", money(totales.subtotal))
        Importe("Descuento", money(totales.discount))
        Importe("Impuesto (19 %)", money(totales.tax))
        HorizontalDivider(Modifier.padding(vertical = 4.dp), color = MaterialTheme.colorScheme.outlineVariant)
        Importe("Total", money(totales.total), destacado = true)
    }
}

@Composable
private fun Importe(etiqueta: String, monto: String, destacado: Boolean = false) {
    val estilo = if (destacado) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(etiqueta, Modifier.weight(1f), style = estilo)
        Text(monto, style = estilo, color = if (destacado) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
