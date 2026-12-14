# PizzeriaApp

Aplicación Android para registrar pedidos, consultar clientes y repartidores, y controlar el inventario. El flujo de pedidos conserva las promociones, el cálculo en pesos chilenos y la asignación de repartidor.

## Ejecutar en Android Studio

1. Abre esta carpeta con **File → Open** y sincroniza Gradle. El proyecto usa el SDK Android 37.0 y el JDK 25. Puedes usar el JDK integrado de Android Studio si cumple esa versión.
2. Selecciona **app** y ejecútala en un emulador o dispositivo con Android 7.0 (API 24) o posterior.
3. En **Pedidos**, pulsa **Habilitar avisos de pedidos** si Android pide autorización. Los avisos de esta app son notificaciones locales en el dispositivo que gestiona los pedidos.

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
./gradlew :app:connectedDebugAndroidTest
```

## Arquitectura MVVM

| Parte | Responsabilidad |
| --- | --- |
| Dominio | `Pizzeria`, `Pedido` e `Inventory` aplican las reglas de precios, disponibilidad y transición de estados. |
| Repositorio | `PizzeriaApplication` comparte un `PedidosRepositorio` entre pantallas, servicio y proveedor. El repositorio publica los cambios con `StateFlow` y serializa las operaciones. `ArchivoPedidos` guarda el registro en un JSON privado con escritura atómica. |
| ViewModel | `PedidosViewModel` presenta el estado, valida el formulario y conserva su borrador con `SavedStateHandle`. Las pantallas observan los datos según su ciclo de vida. |
| Vista | Actividades con Jetpack Compose y Material 3 para Inicio, Pedidos, Nuevo pedido, Clientes y Repartidores. Los cambios de actividad tienen fundidos de entrada y salida. La interfaz indica carga, guardado, actualización, confirmación y errores. |

## Cómo verificar la entrega

1. En **Pedidos → Nuevo pedido**, agrega un producto y completa un cliente ficticio. Escribe un correo inválido y verifica que aparezca el error mientras editas. Corrígelo y confirma. Cierra y reabre la app para confirmar que persisten el pedido y el estado del inventario.
2. En la tarjeta del pedido, pulsa **Marcar como listo** y luego **Enviar pedido**. Pulsa Inicio de Android y abre la bandeja para ver «Tu pedido va en camino». Toca la notificación para volver a ese pedido. Pulsa **Confirmar entrega** para generar «Tu pedido ha llegado». El servicio de primer plano es breve y continúa la operación si el usuario cambia de pantalla o vuelve a Inicio.
3. Usa **Compartir pedido** para enviar el número, estado y total como texto. Con **Exportar pedidos (CSV)**, el selector concede a la aplicación elegida acceso temporal de lectura al archivo. El CSV contiene ID, estado y total en CLP. Los datos de contacto y dirección permanecen en la aplicación.
4. Abre un enlace de confirmación desde Android. En este ejemplo el pedido 1 debe existir en el dispositivo:

   ```sh
   adb shell am start -a android.intent.action.VIEW -d pizzeria://pedidos/confirmacion/1
   ```

5. Con la app abierta en **Inicio**, conecta o desconecta el cargador y observa el mensaje. El receptor escucha los eventos de alimentación mientras el proceso vive. En un emulador puedes simular el evento y restaurar después el estado de la batería:

   ```sh
   adb shell dumpsys battery unplug
   adb shell dumpsys battery set ac 1
   adb shell dumpsys battery reset
   ```

El proveedor exporta mediante `content://com.example.pizzeriaapp.pedidos/pedidos.csv`. El acceso directo desde una aplicación externa queda protegido. Android concede el permiso de lectura para la URI al compartir el archivo, y el proveedor rechaza las escrituras.

## Evidencias y resultados

Las evidencias usan datos ficticios. Los casos instrumentados cubren persistencia al reabrir el repositorio, rechazo por inventario insuficiente, transición de estados, liberación del repartidor, lectura del CSV, rechazo de escritura, validación del enlace y respuesta del receptor.

| Comprobación | Resultado |
| --- | --- |
| Compilación, pruebas locales y lint | `assembleDebug`, `assembleDebugAndroidTest`, `testDebugUnitTest` y `lintDebug` finalizaron correctamente. Lint informó 0 errores, 14 advertencias y 1 sugerencia. |
| Pruebas instrumentadas | 4 pruebas aprobadas en Android 37.0. |
| Navegación y tamaños | Se abrieron Inicio, Pedidos, Nuevo pedido, Clientes y Repartidores. Se revisaron el formulario y el listado en 1080 × 2400 px y 720 × 1280 px. |
| Formulario y persistencia | El correo inválido mostró un error antes de confirmar. El pedido reapareció tras detener y reabrir la app por el enlace externo. |
| Servicio de avisos | En Android 37.0 se verificó por separado que la pantalla quedara en segundo plano y que el aviso final aún no estuviera publicado. Al completar cada actualización, la bandeja mostró «Tu pedido va en camino» y «Tu pedido ha llegado» para el mismo pedido. |
| Compartir y exportar | Una app lectora de prueba recibió el texto y pudo leer el CSV desde el selector. El intento de lectura directa sin la concesión fue rechazado. |
| Receptor | Android entregó el evento de conexión del cargador y la pantalla de Inicio mostró «Cargador conectado». |

- [Inicio y evento del cargador](evidencias/01_inicio_evento_cargador.png)
- [Repartidores](evidencias/02_repartidores.png) y [clientes](evidencias/10_clientes.png)
- [Validación del correo durante la edición](evidencias/03_validacion_en_tiempo_real.png)
- [Listado de pedidos](evidencias/04_pedido_registrado.png) y [pedido abierto desde un enlace externo](evidencias/06_enlace_pedido_persistido.png)
- [Notificación en camino](evidencias/05_servicio_en_camino.png) y [notificación de entrega](evidencias/08_servicio_entregado.png)
- [Exportación leída desde otra app](evidencias/07_csv_otro_aplicativo.png)
- [Pedido en pantalla compacta](evidencias/09_pedido_pantalla_compacta.png) y [formulario en pantalla compacta](evidencias/11_formulario_pantalla_compacta.png)

### Diseño visual actualizado

Inicio reúne el resumen de pedidos y los accesos a Pedidos, Clientes y Repartidores. Las tarjetas de pedido dan prioridad al estado, el total y la siguiente acción. **Ver desglose** muestra subtotal, descuento e impuesto.

- [Inicio](evidencias/diseno/inicio.png) y [formulario](evidencias/diseno/formulario.png)
- [Detalle de un pedido](evidencias/diseno/pedido.png), [pantalla compacta](evidencias/diseno/pedido_compacto.png) y [modo oscuro](evidencias/diseno/pedido_oscuro.png)
