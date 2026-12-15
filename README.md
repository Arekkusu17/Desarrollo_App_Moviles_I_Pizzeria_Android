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

1. En **Pedidos → Nuevo pedido**, agrega un producto y completa un cliente ficticio. Escribe un correo inválido y verifica que aparezca el error mientras editas. Corrígelo y confirma. Detén y vuelve a ejecutar la app. Comprueba que el pedido sigue en **Pedidos** y que el stock se conserva en **Nuevo pedido → Ver inventario**.
2. En la tarjeta del pedido, pulsa **Marcar como listo** y luego **Enviar pedido**. Pulsa Inicio de Android y abre la bandeja para ver «Tu pedido va en camino». Toca la notificación para volver a ese pedido. Pulsa **Confirmar entrega** para generar «Tu pedido ha llegado». El servicio de primer plano es breve y continúa la operación si el usuario cambia de pantalla o vuelve a Inicio.
3. Usa **Compartir pedido** para enviar el número, estado y total como texto. Con **Exportar pedidos (CSV)**, el selector concede a la aplicación elegida acceso temporal de lectura al archivo. El CSV contiene ID, estado y total en CLP. Los datos de contacto y dirección permanecen en la aplicación.
4. Con el pedido #1 creado y un dispositivo conectado, ejecuta este comando en la terminal para abrir el pedido desde un enlace externo.

   ```sh
   adb shell am start -a android.intent.action.VIEW -d pizzeria://pedidos/confirmacion/1
   ```

5. Con la app abierta en **Inicio**, conecta o desconecta el cargador y observa el mensaje. El receptor escucha los eventos de alimentación mientras el proceso vive. En un emulador puedes simular el evento. Observa el aviso después de `set ac 1` y restaura luego el estado de la batería con `reset`.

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
| Navegación y tamaños | Se abrieron Inicio, Pedidos, Nuevo pedido, Clientes y Repartidores. Se revisaron el formulario y el listado en teléfono de 1080 × 2400 px, pantalla compacta de 720 × 1280 px y tablet emulada de 1600 × 2560 px en vertical y 2560 × 1600 px en horizontal. El borrador del pedido se conservó al girar la tablet. |
| Formulario y persistencia | El correo inválido mostró un error antes de confirmar. El pedido reapareció tras detener y reabrir la app por el enlace externo. |
| Servicio de avisos | En Android 37.0 se verificó por separado que la pantalla quedara en segundo plano y que el aviso final aún no estuviera publicado. Al completar cada actualización, la bandeja mostró «Tu pedido va en camino» y «Tu pedido ha llegado» para el mismo pedido. |
| Compartir y exportar | Una app lectora de prueba recibió el texto y pudo leer el CSV desde el selector. El intento de lectura directa sin la concesión fue rechazado. |
| Receptor | Android entregó el evento de conexión del cargador y la pantalla de Inicio mostró «Cargador conectado». |

### Capturas de la Semana 8

**Inicio y directorios.** La pantalla de Inicio muestra los tres accesos y el aviso «Cargador conectado». Las otras capturas muestran el cliente del pedido y la disponibilidad de los repartidores.

<img src="evidencias/01_inicio_evento_cargador.png" alt="Inicio con accesos a Pedidos, Clientes y Repartidores y el aviso Cargador conectado" width="220">
<img src="evidencias/10_clientes.png" alt="Pantalla de clientes con Ana Demo" width="220">
<img src="evidencias/02_repartidores.png" alt="Pantalla de repartidores con su disponibilidad y ubicación" width="220">

**Formulario y pedidos.** El formulario marca el correo inválido antes de confirmar. El pedido guardado aparece en el listado y se puede abrir directamente desde el enlace externo.

<img src="evidencias/03_validacion_en_tiempo_real.png" alt="Formulario con un correo inválido y el mensaje de validación" width="220">
<img src="evidencias/04_pedido_registrado.png" alt="Pedido número 1 en preparación, con su total y la acción Marcar como listo" width="220">
<img src="evidencias/06_enlace_pedido_persistido.png" alt="Pedido número 1 abierto desde el enlace externo, con la opción Ver todos los pedidos" width="220">

**Avisos en segundo plano.** La bandeja de Android muestra los dos avisos del pedido #1.

<img src="evidencias/05_servicio_en_camino.png" alt="Notificación de PizzeriaApp Tu pedido va en camino" width="220">
<img src="evidencias/08_servicio_entregado.png" alt="Notificación de PizzeriaApp Tu pedido ha llegado" width="220">

**Exportación CSV.** Una aplicación lectora abre el archivo con el permiso temporal que concede el selector de Android.

<img src="evidencias/07_csv_otro_aplicativo.png" alt="Aplicación externa mostrando el CSV de pedidos leído con permiso temporal" width="220">

**Pantalla compacta.** El listado y el formulario siguen disponibles mediante desplazamiento en una pantalla de 720 × 1280 px.

<img src="evidencias/09_pedido_pantalla_compacta.png" alt="Tarjeta de pedido con estado, total y acciones en pantalla compacta" width="220">
<img src="evidencias/11_formulario_pantalla_compacta.png" alt="Campos y botón Confirmar pedido en la vista compacta del formulario" width="220">

**Tablet en horizontal.** Desde 760 dp de ancho, las pantallas usan dos columnas. Inicio muestra un encabezado más grande junto a los accesos. En Pedidos y en el formulario se amplían los botones principales. Las capturas muestran dos pedidos de prueba en distintos estados y un formulario válido listo para confirmar. Se tomaron a 2560 × 1600 px con una densidad de 288 dpi en el emulador.

<img src="evidencias/12_tablet_inicio.png" alt="Inicio en tablet con el resumen a la izquierda y los tres accesos a la derecha" width="640">

<img src="evidencias/13_tablet_pedidos.png" alt="Pedidos en tablet con las acciones a la izquierda y dos pedidos completos a la derecha, uno entregado y otro en camino" width="640">

<img src="evidencias/14_tablet_formulario.png" alt="Formulario en tablet con catálogo y total a la izquierda y datos completos y Confirmar pedido habilitado a la derecha" width="640">

**Tablet en vertical.** El resumen y los accesos de Inicio se apilan. En el formulario, el catálogo y el total aparecen encima de los datos del cliente. Las capturas se tomaron a 1600 × 2560 px y 288 dpi, con los mismos datos de prueba de la vista horizontal.

| Inicio | Nuevo pedido |
| --- | --- |
| <img src="evidencias/15_tablet_vertical_inicio.png" alt="Inicio en tablet vertical con el resumen y los tres accesos apilados" width="320"> | <img src="evidencias/16_tablet_vertical_formulario.png" alt="Formulario en tablet vertical con el catálogo arriba y los datos completos y Confirmar pedido habilitado abajo" width="320"> |
