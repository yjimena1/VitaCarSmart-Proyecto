# VitaCar Smart – versión 1.1

Aplicación Android (Java + XML, paquete `com.vitacar.smart`) para choferes de flota. Esta versión **conserva todas las pantallas y la apariencia originales** y agrega respuesta háptica, un mapa de servicios con Google Maps/Places y una función experimental de sensores.

> **Estado de verificación:** el código se escribió y se revisó estáticamente (XML válido, recursos y referencias consistentes), pero **no se pudo compilar ni ejecutar en un dispositivo** en el entorno donde se preparó (no había Android SDK). Compila en Android Studio con los pasos de "Cómo ejecutar"; si apareciera algún error de compilación, es lo primero que debe revisarse. La lista de pruebas manuales está al final.

## 1. Qué se modificó

| Archivo | Cambio |
|---|---|
| `app/build.gradle` | Lee la API Key de `local.properties`; dependencias `play-services-maps 18.2.0` y `play-services-location 21.3.0`; `buildConfig` activado; versión 1.1 |
| `AndroidManifest.xml` | Permisos `VIBRATE`, `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_FINE/COARSE_LOCATION`; meta-data de la API Key; nueva `ServiciosMapActivity`; `uses-feature` opcionales (la app se instala aunque falte GPS o acelerómetro) |
| `BaseActivity` | Háptica en botones atrás, navegación inferior, Registrar/Volver, fechas, horas y listas; ciclo de vida del detector de sensores |
| `LoginActivity`, `DashboardActivity`, `PerfilActivity`, `HistorialActivity` | Háptica; Dashboard con nuevo acceso; Perfil con tarjeta de Preferencias |
| `bottom_nav_menu.xml` | Nuevo ítem **Mapa** (Inicio · Mapa · Historial · Perfil) |
| `local.properties` | Campo `MAPS_API_KEY=COLOCA_AQUI_TU_API_KEY` (se conserva tu `sdk.dir`) |

Archivos nuevos: `HapticManager`, `AppPrefs`, `MovimientoBruscoDetector`, `ServiciosMapActivity`, `PlacesService`, `CategoriaServicio`, `LugarServicio`, `activity_servicios_map.xml` y los iconos `ic_map`, `ic_my_location`, `ic_refresh`, `ic_directions`, `ic_place`, `ic_search`, `ic_tire`.

Los módulos Combustible, Kilometraje, Fallas, Mantenimiento, Partida, Llegada, Historial y Perfil **no cambiaron su funcionamiento ni sus accesos**.

## 2. Vibración (háptica)

Clase central: `HapticManager`. Usa `VibratorManager` en Android 12+ y `Vibrator` en versiones anteriores; `VibrationEffect` predefinido (TICK/CLICK) en Android 10+ y pulsos cortos en Android 8–9.

- `click()` → toque ligero (navegación, tarjetas, menús, filtros, listas, fechas/horas).
- `confirmar()` → pulso firme y breve en acciones importantes: **Ingresar, Registrar, Guardar/Enviar reporte, Registrar partida/llegada, Cómo llegar**.
- `alerta()` → dos pulsos cortos (≈130 ms): cerrar sesión y aviso de movimiento brusco.

Ninguna vibración supera ~150 ms. Si el equipo no tiene vibrador, o la desactivas en **Perfil → Preferencias → Vibración al tocar botones**, simplemente no vibra (sin errores). `VIBRATE` es un permiso normal: no se solicita al usuario.

## 3. Sensores

- **GPS / ubicación:** solo en el Mapa de servicios, con permiso del usuario.
- **Acelerómetro (EXPERIMENTAL):** *Perfil → Preferencias → Detección de movimientos bruscos.* Desactivada por defecto; al activarla se muestra un aviso de consentimiento. Usa `TYPE_LINEAR_ACCELERATION` (o el acelerómetro con filtro de gravedad si no existe). Detecta aceleración > 4 m/s² (≈0,4 g) en 2 lecturas seguidas, con 5 s de enfriamiento, y avisa con vibración + mensaje.
  - Solo está activo mientras una pantalla de la app está visible (se libera en `onPause`); nunca en segundo plano; no se usa en el login.
  - **No guarda ni envía lecturas.** Solo hay un contador en memoria de la sesión.
  - Es aproximado: depende de cómo esté colocado el teléfono. No hay umbrales calibrados.
- **Orientación:** no se implementó porque no aporta utilidad real al conductor en estas pantallas.

## 4. Mapa de servicios

Acceso: tarjeta **MAPA DE SERVICIOS** en el Dashboard y ítem **Mapa** de la navegación inferior (`ServiciosMapActivity`).

- Google Maps con zoom (botones y gestos), desplazamiento y brújula.
- Punto azul de **mi ubicación** (capa nativa) y botón flotante para centrar el mapa.
- Categorías (chips): **Gasolineras** (por defecto), **Talleres**, **Vulcanizadoras**, **Otros servicios** (lavado de autos y estacionamientos), cada una con icono y color propios.
- Botones **Buscar cercanos** y **Actualizar**; barra de progreso mientras carga.
- Al tocar un marcador aparece la ventana de Google (nombre, distancia, dirección) y una tarjeta con nombre, dirección, distancia, calificación y si está abierto (solo si Google informa esos datos).
- **Cómo llegar** abre Google Maps con la ruta (o el navegador si no está instalado).
- Mensajes claros para: falta de API Key, permiso denegado (con botón para pedirlo o abrir ajustes), GPS apagado, sin conexión, error de Google (muestra código y motivo) y sin resultados.

**Cómo buscar gasolineras:** abre el Mapa (busca solo al entrar) → elige la categoría → *Buscar cercanos* o *Actualizar*. Radio: 5 km (constante `RADIO_METROS` en `ServiciosMapActivity`). Máximo 20 resultados por búsqueda, ordenados por distancia.

**Origen de los datos:** únicamente Google Places API (New) vía REST (`PlacesService`). No hay lugares ni coordenadas inventadas; si Places no responde, no se dibuja ningún marcador. Las vulcanizadoras no tienen tipo propio en Places, por eso se buscan por texto ("vulcanizadora gomería") y puede haber menos resultados o resultados no exactos. Si Google no devuelve un dato (calificación, horario), simplemente no se muestra.

## 5. API Key (obligatorio para el mapa)

**Dónde colocarla:** archivo `local.properties` en la carpeta raíz del proyecto (junto a `settings.gradle`):

```
MAPS_API_KEY=COLOCA_AQUI_TU_API_KEY
```

Reemplaza el texto después del `=` por tu clave (sin comillas ni espacios) y usa **File → Sync Project with Gradle Files**. Gradle la inyecta en `AndroidManifest.xml` (Maps) y en `BuildConfig` (Places); no está escrita en ninguna clase Java. `local.properties` está en `.gitignore`, así que no se sube a Git. Mientras el valor sea `COLOCA_AQUI_TU_API_KEY`, la app no carga el mapa y muestra un mensaje explicativo.

Opcional: `PLACES_API_KEY=...` si quieres una clave distinta para Places (si se omite, se usa `MAPS_API_KEY`).

### Habilitar las APIs (Google Cloud Console)
1. Entra a <https://console.cloud.google.com>, crea o elige un proyecto y **activa la facturación** (Google exige una cuenta de facturación; hay crédito/uso gratuito mensual según su política vigente).
2. *APIs y servicios → Biblioteca*: habilita **Maps SDK for Android**.
3. En la misma biblioteca habilita **Places API (New)** (no basta la "Places API" antigua: el código usa `places.googleapis.com/v1`).
4. *APIs y servicios → Credenciales → Crear credenciales → Clave de API*.

### Restricciones recomendadas de la clave
- **Restricción de aplicaciones → Aplicaciones Android**: agrega el paquete `com.vitacar.smart` y la huella **SHA-1** de tu certificado. Para la de depuración, en la terminal de Android Studio: `./gradlew signingReport` (o `gradlew.bat signingReport` en Windows; si no existe, usa el panel Gradle → app → Tasks → android → signingReport).
- **Restricción de API**: limita la clave a *Maps SDK for Android* y *Places API (New)*.
- La app envía `X-Android-Package` y `X-Android-Cert` en las consultas a Places, por lo que funciona con la restricción de aplicaciones Android activada.
- Si usas dos claves, la de `PLACES_API_KEY` también necesita esa restricción de aplicación (o ninguna restricción de aplicación) y solo la API *Places API (New)*.

### Comprobar que funciona
1. Configura la clave, sincroniza y ejecuta en un teléfono o emulador **con Google Play Services** y ubicación activa (en el emulador: ⋮ → Location y fija un punto).
2. Dashboard → **MAPA DE SERVICIOS**. Acepta el permiso de ubicación.
3. Debe verse el mapa de Google (no gris con aviso), el punto azul y marcadores de gasolineras; toca uno y pulsa **Cómo llegar**.

### Si falla la autenticación
- **Mapa gris / con marca de agua o "Esta página no puede cargar Google Maps"**: revisa en Logcat (filtro `Google Android Maps SDK`) el mensaje exacto. Causas habituales: Maps SDK for Android no habilitado, facturación inactiva, o paquete/SHA-1 de la restricción distintos a los de tu build (el SHA-1 de debug cambia entre equipos).
- **Mapa bien, pero tarjeta roja con "código 403" o "400"**: Places API (New) no está habilitada, la clave no incluye esa API en su restricción de API, o falta la restricción de Android correcta. El mensaje de Google se muestra en pantalla.
- **Mensaje de falta de API Key**: el valor sigue siendo el de ejemplo o no sincronizaste Gradle después de editar `local.properties`.
- Tras cambiar la clave: *Build → Clean Project* y vuelve a ejecutar.

## 6. Cómo ejecutar
1. Descomprime el ZIP y abre la carpeta `VitaCarSmart` en Android Studio (JDK 17 incluido, AGP 8.5.2, Gradle 8.7 – se descarga solo).
2. Si Android Studio te pide otra ruta del SDK, acéptala (se corrige `sdk.dir` en `local.properties`).
3. Coloca tu API Key (sección 5) y sincroniza Gradle.
4. Ejecuta en un dispositivo/emulador con Android 8.0 (API 26) o superior.

## 7. Persistencia y limitaciones
- **Combustible, Kilometraje, Fallas, Mantenimiento, Partida y Llegada** siguen siendo demostrativos: el botón registrar muestra "la información no se guarda". No existe backend ni base de datos local; **no se guarda nada permanentemente**. Se dejó así a propósito para no cambiar su funcionamiento.
- **Historial y Perfil** muestran datos ficticios fijos.
- Lo único que se guarda (en el teléfono, `SharedPreferences`): los dos interruptores de Preferencias (vibración y detección experimental).
- Conectar los formularios a un servidor o a almacenamiento local (p. ej. Room) y alimentar el Historial con esos registros requiere definir los campos y el backend; queda como siguiente etapa.
- Sin internet el mapa base puede mostrarse parcialmente en caché, pero la búsqueda de lugares necesita conexión.
- El uso de Maps/Places puede generar costos según el uso: consulta la tarifa vigente de Google.

## 8. Pruebas manuales sugeridas (no ejecutadas en este entorno)
- Login → Dashboard → cada tarjeta y cada ítem de la barra inferior abren su pantalla; Volver regresa al Dashboard.
- Vibración al tocar Ingresar, Registrar, nav inferior; desactivar en Perfil y comprobar que ya no vibra.
- Mapa: sin permiso (aparece el aviso y el botón), con permiso, con GPS apagado, en modo avión (mensaje sin conexión), con clave inválida (mensaje de error de Google) y con clave correcta (marcadores y Cómo llegar).
- Perfil: activar detección experimental (aparece el aviso), mover el teléfono con un golpe seco y comprobar el aviso; desactivar.
