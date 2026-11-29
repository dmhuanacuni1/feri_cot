# Uyustus Cotizador - Android Java

Proyecto nativo Android desarrollado en **Java + XML**. No utiliza Kotlin, Jetpack Compose ni APIs experimentales de Material.

## Requisitos
- Android Studio actualizado.
- JDK 17.
- Android SDK Platform 36 instalado desde SDK Manager.
- Gradle 8.13 (Android Studio puede descargar/configurar la versión requerida al sincronizar).

## Abrir el proyecto
1. Descomprime `UyustusCotizadorJava.zip`.
2. En Android Studio selecciona **Open** y elige la carpeta `UyustusCotizadorJava` (la que contiene `settings.gradle`).
3. Espera a que termine la sincronización de Gradle.
4. Si solicita instalar Android SDK 36, acepta la instalación.
5. Selecciona un emulador o conecta un teléfono con depuración USB y pulsa **Run**.

En Android Studio configura Gradle JDK en **17**: `File > Settings > Build, Execution, Deployment > Build Tools > Gradle > Gradle JDK`.

## Cuentas de demostración
- Vendedor: `vendedor@uyustus.bo` / `123456`
- Administrador: `admin@uyustus.bo` / `admin123`
- Cliente: entra directamente, sin iniciar sesión.

## Funciones incluidas
- Cliente: catálogo público, búsqueda, detalle de producto, comparación de precios mediante productos de distintos puestos y reporte de tiendas.
- Vendedor: registro de puesto, edición de datos, alta/edición/eliminación de productos y eliminación de su puesto.
- Administrador: aprobación, rechazo, suspensión y eliminación de puestos; revisión de reportes.
- Persistencia local con `SharedPreferences` y JSON: los datos permanecen en el dispositivo después de cerrar la app.

## Alcance de esta versión
Es una versión funcional de demostración con almacenamiento local en el dispositivo. No incluye todavía servidor/API, sincronización entre teléfonos, autenticación real, carga de fotografías ni mapa GPS integrado. La ubicación se registra como dirección o referencia escrita. Para uso real multiusuario se debe conectar un backend y un servicio de mapas.
