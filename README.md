# Now Bar Live Pill — Prototipo estilo One UI 9.5 (Kotlin + Jetpack Compose)

> **Aviso importante:** esta aplicación es un **simulador y overlay flotante de prueba** desarrollado con fines de prototipado visual e interacción. **No modifica, reemplaza ni inyecta código en la Now Bar nativa del sistema de Samsung One UI.**

## Características del prototipo
1. **Píldora superior centrada (modo oscuro):**
   - Fondo negro sólido (`#000000`) con borde blanco sutil (`1dp`), envolviendo el recorte de cámara simulado y dejando espacio lateral para los íconos de la barra de estado.
2. **4 actividades en vivo precargadas:**
   - **Cronómetro** en tiempo real (iniciar / pausar / reiniciar).
   - **Reproductor de música** con 3 pistas de demostración, barra de progreso animada, ecualizador compacto y controles (anterior / reproducir-pausar / siguiente).
   - **Grabadora de voz** con contador y ondas animadas tanto en vista contraída como expandida.
   - **Linterna real vía `CameraManager.setTorchMode`** (con respaldo automático a modo simulado si el dispositivo no tiene flash físico o no permite el acceso).
3. **Notificaciones reales opcionales (`NotificationListenerService`):**
   - Captura en tiempo real notificaciones activas y de medios, filtrando resúmenes de grupo y duplicados.
   - Las muestra en la misma pila deslizable de la píldora (con prioridad para medios y notificaciones en curso).
   - **Auto-ocultar y despertar automáticamente:** cuando activas **"Auto-ocultar sin notificaciones"**, la píldora se reduce a un discreto punto/aro en el recorte de cámara (sin bloquear toques en la pantalla) y se vuelve a activar automáticamente al llegar una notificación real o al simular un gol/notificación.
   - **Abrir con un toque:** incluso oculta, basta **un toque** en el recorte de cámara superior o en la notificación del servicio (`Abrir` / `Ocultar` / `Detener`) para desplegarla al instante. También incluye el ícono ocultar (`ojo tachado`) en el encabezado expandido.
   - **Solo en memoria (RAM):** nunca guarda texto sensible en disco, `SharedPreferences` ni bases de datos.
   - Incluye interruptor **"Notificaciones reales"**, botón directo a **Acceso a notificaciones** e indicador visual **Activo / Inactivo**.
4. **Indicadores laterales y deslizamiento horizontal:**
   - Muestra indicadores laterales en los bordes de la píldora cuando hay más de una actividad activa.
   - Permite cambiar de actividad deslizando **izquierda / derecha** sin expandir la píldora.
5. **Expansión fluida y Moment Effect:**
   - Al tocar la píldora se expande con animación *spring* para mostrar controles completos y accesos rápidos.
   - Botón **"Simular gol (Moment effect)"** que activa un destello animado multicolor (esmeralda / dorado / cian) y un banner de marcador sobre la píldora.
   - Toggles individuales para activar/desactivar cada actividad (sincronizados en vivo entre la vista previa y el overlay).

## Permisos sensibles y sideloading (Android 13+ / One UI)
- **Sin Internet:** no declara `android.permission.INTERNET` (procesamiento 100% local).
- **`SYSTEM_ALERT_WINDOW`:** solo se solicita cuando el usuario activa el **Modo flotante (Overlay)**. Si se deniega, la pantalla principal dentro de la app sigue funcionando completamente.
- **`BIND_NOTIFICATION_LISTENER_SERVICE` (Acceso a notificaciones):** es un **permiso sensible** completamente opcional. Cuando instalas el APK manualmente fuera de Google Play (*sideloading*) en Android 13+ / Samsung One UI, el sistema puede bloquearlo por seguridad hasta que habilites **"Permitir ajustes restringidos"**:
  1. Ve a **Ajustes → Aplicaciones → Now Bar 9.5**.
  2. Toca el menú **`⋮`** (esquina superior derecha).
  3. Selecciona **Permitir ajustes restringidos**.
  4. Luego vuelve a la app y toca **Abrir Acceso a notificaciones** para activar **Now Bar 9.5**.

## Requisitos de compilación
- **Gradle Wrapper:** `8.8` (`./gradlew`)
- **AGP:** `8.5.2` · **Kotlin:** `1.9.24` · **Compose Compiler:** `1.5.14`
- **SDK:** `minSdk = 26` (Android 8.0+), `compileSdk = 35`, `targetSdk = 35`
- **JDK:** `17` o superior

## Compilación local
```bash
chmod +x ./gradlew
./gradlew assembleDebug
```
El APK compilado se genera en:
```
app/build/outputs/apk/debug/app-debug.apk
```

## Pipeline CI/CD (GitHub Actions)
El workflow `.github/workflows/android-apk.yml` ejecuta `./gradlew assembleDebug` en cada `push`/`pull_request` a `main` o `master` (o manualmente vía `workflow_dispatch`) y sube el artefacto descargable en:

**GitHub → pestaña `Actions` → ejecución de `Build Android Debug APK` → sección `Artifacts` → `NowBar-OneUI95-debug-apk`** (`app-debug.apk`).
