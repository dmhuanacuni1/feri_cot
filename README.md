# Uyustus Cotizador — Android (Java + XML)

Sistema para cotizar y ubicar productos en mercados y multitiendas de la Feria Uyustus (La Paz).
Proyecto de **Sistemas Móviles II — UMSA**, desarrollado con metodología DevOps.

## Estado actual (v0.3.0 en preparación, rama `develop`)

### Ya implementado
- **DevOps:** repositorio GitHub, Git Flow (`main` / `develop` / `feature/*`), GitHub Actions con JDK 17 + Android SDK + Gradle 8.13 (`assembleDebug`, `lintDebug`, `testDebugUnitTest`), wrapper versionado.
- **Arquitectura:** MVVM con `LiveData` + `ViewModel`, capa `Repository`, modelos separados de la UI. Java 17, minSdk 26.
- **Comprador (sin login):** búsqueda por producto/categoría, filtro por rango de precio, orden menor↔mayor, comparación entre puestos con resaltado del más barato, mapa filtrado, lista de deseos con cantidades/subtotales/total y exportación a PDF.
- **Límite anónimo:** 3 cotizaciones contadas en `SharedPreferences`; en la 3ª se solicita acceso y se retoma la búsqueda. Recordatorio local con `WorkManager` a las 24 h de la primera cotización.
- **Vendedor y administrador:** se conserva el panel de demostración original (pendiente de migrar a MVVM/backend).
- **Backend integrado y verificado:** Universal Login de Auth0 con PKCE y **ID token** enviado como JWT a Supabase; consultas PostgREST con RLS y timeouts de 3 s; esquema SQL y bucket de Storage versionados. El botón **Iniciar sesión con Auth0** está en la pantalla principal y también aparece al agotar las 3 cotizaciones anónimas.

### Pendiente (siguientes incrementos)
- Nada de maps: el mapa usa **OpenStreetMap** (osmdroid), igual que el proyecto de Incendios, sin API key ni Google Play Services.
- Migrar la lista de deseos y el panel vendedor/admin a Supabase.
- Calificaciones (1–5, una por usuario/producto), comentarios y reportes administrativos.

> La app compila **sin secretos**: si `local.properties` está vacío usa el catálogo local. Nunca se versiona `local.properties` ni el `client secret` de Auth0.

## Configuración

1. Copia `local.properties.example` como `local.properties` y completa `sdk.dir`.
2. Opcionalmente agrega Supabase y Auth0. El mapa no requiere configuración. **Nunca versiones `local.properties`** (está en `.gitignore`). La configuración de los dashboards está en [docs/BACKEND_SETUP.md](docs/BACKEND_SETUP.md).
3. Abre la carpeta que contiene `settings.gradle` en Android Studio (JDK 17, SDK 36).
4. Compila: `./gradlew assembleDebug` o `gradlew.bat assembleDebug` en Windows.

### ¿Archivos "duplicados"?

No hay actividades ni layouts repetidos. Los nombres parecidos corresponden a capas distintas:

| Ruta | Contenido |
| --- | --- |
| `app/src/main/java/.../auth/` | `AuthManager` (PKCE con Auth0) |
| `app/src/main/java/.../data/` | `SesionManager`, `ContadorCotizaciones`, repositorios local/Supabase y proveedor |
| `app/src/main/java/.../ui/` | Activities y adaptadores (`LoginActivity`, `SearchActivity`, etc.) |
| `app/src/main/java/.../viewmodel/`, `model/`, `util/`, `worker/` | MVVM, modelos, PDF/formato y notificación |
| `build/`, `.gradle/` | Carpetas generadas por Gradle; se regeneran, no se editan |
| `local.properties` / `local.properties.example` | Configuración local real / plantilla versionada |

> Trabaja siempre en `C:\Users\mish1\AndroidStudioProjects\UyustusCotizador`. La carpeta bajo OneDrive quedó como una copia antigua (commit `d11af96`) y **no** tiene estos últimos cambios.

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
