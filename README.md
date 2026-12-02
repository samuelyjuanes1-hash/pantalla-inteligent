# Pantalla inteligente

App Android que convierte un celular que ya no usas (probado para Samsung Galaxy A32, Android 13) en una pantalla horizontal con widgets de vidrio y, más adelante, control por voz. Tiene dos modos: **Trabajo** y **Carro**.

## Instalar en el celular

1. En el celular, abre <https://github.com/samuelyjuanes1-hash/pantalla-inteligent/releases/latest/download/pantalla-inteligente.apk> para descargar el APK más reciente.
2. Ábrelo. Si Android lo pide, permite **Instalar apps desconocidas** para el navegador o para Mis archivos.
3. Al abrir la app, acepta los permisos de calendario, ubicación y notificaciones.
4. En el widget de Notificaciones o Música toca **Activar acceso** y activa *Pantalla* en la lista. Esto permite ver notificaciones y controlar Spotify.
5. Opcional: para que se abra sola, ve a *Ajustes > Aplicaciones > Elegir aplicaciones predeterminadas > Pantalla de inicio* y elige **Pantalla**.

Si Google Play Protect muestra "Se bloqueó la app para proteger tu dispositivo": abre Play Store > tu foto > Play Protect > engranaje, apaga **Analizar apps con Play Protect**, instala y vuelve a encenderlo. Pasa porque la app pide leer notificaciones (para música, avisos y correo), algo que Google bloquea en apps instaladas fuera de la tienda.

Cada APK nuevo se instala encima del anterior sin perder tu configuración.

Recomendado en el A32: *Ajustes > Batería > Más ajustes > Proteger batería* (carga hasta 85%) porque estará conectado mucho tiempo.

## Qué incluye (paso 1)

- Selector Trabajo / Carro al abrir; siempre en horizontal y con la pantalla encendida.
- Modo Trabajo con páginas de 4×2, widgets que se mueven, cambian de tamaño y se quitan (botón de ajustes o mantener presionado), y plantillas: Completo, Enfoque y Reuniones.
- Widgets: Reloj, Fecha, Clima (Open-Meteo, según tu ubicación), Agenda, Notificaciones, Correo, Música en tocadiscos, Batería, Notas y Recordatorios.

## Cómo se compila

Cada cambio en `main` (o en ramas `paso-*`) lo compila GitHub Actions (`.github/workflows/build-apk.yml`) y publica el APK en la versión *ultima*.

Proyecto: Kotlin + Jetpack Compose, minSdk 29, sin dependencias de Google Play Services.

La llave `app/pantalla-debug.keystore` es una llave de depuración solo para que las actualizaciones se instalen encima; no protege nada.

La fuente Outfit se distribuye bajo la licencia SIL Open Font License 1.1.
