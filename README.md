# Uyustus Cotizador — Android (Java + XML)

Sistema para cotizar y ubicar productos en mercados y multitiendas de la Feria Uyustus (La Paz).
Proyecto de **Sistemas Móviles II — UMSA**, desarrollado con metodología DevOps.

## Estado actual (v0.2.0)

### Ya implementado
- **DevOps:** repositorio GitHub, Git Flow (`main` / `develop` / `feature/*`), GitHub Actions con JDK 17 + Android SDK + Gradle 8.13 (`assembleDebug`, `lintDebug`, `testDebugUnitTest`), wrapper versionado.
- **Arquitectura:** MVVM con `LiveData` + `ViewModel`, capa `Repository`, modelos separados de la UI. Java 17, minSdk 26.
- **Comprador (sin login):** búsqueda por producto/categoría, filtro por rango de precio, orden menor↔mayor, comparación entre puestos con resaltado del más barato, mapa filtrado, lista de deseos con cantidades/subtotales/total y exportación a PDF.
- **Límite anónimo:** 3 cotizaciones contadas en `SharedPreferences`; en la 3ª se solicita acceso y se retoma la búsqueda. Recordatorio local con `WorkManager` a las 24 h de la primera cotización.
- **Vendedor y administrador:** se conserva el panel de demostración original (pendiente de migrar a MVVM/backend).

### Pendiente (siguientes incrementos)
- Auth0 real (Universal Login + JWT) y mapeo de roles desde el token.
- Supabase real: esquema SQL, RLS, Storage para fotos y consultas paginadas (<3 s).
- Integración de Google Maps con API key (el código ya está listo; sin key se muestran referencias).
- Calificaciones (1–5, una por usuario/producto) y comentarios sobre veracidad.
- Reports administrativos y verificación de publicaciones.

> La app funciona **sin secretos**: usa un catálogo local de demostración. Las clases de red se sustituyen en `ProveedorRepositorio`.

## Configuración

1. Copia `local.properties.example` como `local.properties` y completa `sdk.dir`.
2. Opcionalmente agrega Supabase, Auth0 y Google Maps. **Nunca versiones `local.properties`** (está en `.gitignore`).
3. Abre la carpeta que contiene `settings.gradle` en Android Studio (JDK 17, SDK 36).
4. Compila: `./gradlew assembleDebug` o `gradlew.bat assembleDebug` en Windows.

## Pruebas y CI

```bash
./gradlew testDebugUnitTest lintDebug assembleDebug
```

Cada push/PR a `main` o `develop` ejecuta el workflow `.github/workflows/android-ci.yml` y deja el APK como artefacto.

## Flujo de ramas

Ver [CONTRIBUTING.md](CONTRIBUTING.md). Resumen: `feature/*` → PR a `develop`; `release/*` → PR a `main` + tag.

## Cuentas de demostración (panel original)

- Vendedor: `vendedor@uyustus.bo` / `123456`
- Administrador: `admin@uyustus.bo` / `admin123`
- Comprador: entra sin sesión; el acceso en la 3ª cotización es demostrativo.
