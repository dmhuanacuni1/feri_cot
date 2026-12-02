# Uyustus Cotizador — Android (Java + XML)

Sistema para cotizar y ubicar productos en mercados y multitiendas de la Feria Uyustus (La Paz).
Proyecto de **Sistemas Móviles II — UMSA**, desarrollado con metodología DevOps.

## Estado actual (v0.3.0, rama `develop`)

### Ya implementado
- **DevOps:** repositorio GitHub, Git Flow (`main` / `develop` / `feature/*`), GitHub Actions con JDK 17 + Android SDK + Gradle 8.13 (`assembleDebug`, `lintDebug`, `testDebugUnitTest`), wrapper versionado.
- **Arquitectura:** MVVM con `LiveData` + `ViewModel`, capa `Repository`, modelos separados de la UI. Java 17, minSdk 26.
- **Comprador (sin login):** búsqueda por producto, filtro por rango de precio, orden menor↔mayor, comparación entre puestos con resaltado del más barato, mapa filtrado, lista de deseos con cantidades/subtotales/total y exportación a PDF.
- **Límite anónimo:** 3 cotizaciones contadas en `SharedPreferences`; en la 3ª se solicita acceso y se retoma la búsqueda. Recordatorio local con `WorkManager` a las 24 h de la primera cotización.
- **Comprador autenticado:** califica de 1 a 5 una sola vez por producto y deja comentarios por tipo (precio, existencia, veracidad); también puede reportar publicaciones. La lista de deseos se sincroniza con Supabase.
- **Vendedor:** inicia sesión con Auth0 (PKCE) y desde `SellerActivity` registra su negocio (nombre, descripción, ubicación con marcador en OpenStreetMap y referencia), publica, edita y elimina productos con precio, stock, características y hasta varias fotos comprimidas en Supabase Storage.
- **Administrador:** `AdminActivity` supervisa usuarios, negocios y publicaciones; aprueba/verifica negocios y publicaciones y gestiona los reportes de los compradores.
- **Roles reales:** el rol efectivo se lee de los claims del ID token (`app_role`, `https://uyustus.bo/role`) y de `public.usuarios.id_rol`; solo un administrador puede asignar el rol Administrador.
- **Backend integrado:** Universal Login de Auth0 con PKCE y **ID token** enviado como JWT a Supabase; PostgREST con RLS, paginación, índices y timeouts de 3 s; RPCs atómicas para lista de deseos y alta/edición de publicaciones; bucket público `productos` para las fotos.
- **Mapas:** OpenStreetMap con **osmdroid 6.1.20**, sin API key ni Google Play Services. El mapa solo muestra puestos aprobados que ofrecen el producto buscado.

### Pendiente (siguientes incrementos)
- Aplicar `supabase/schema.sql` y luego `supabase/migracion_fase2.sql` en el proyecto Supabase (los RPCs de fase 2 aún no están desplegados).
- Promover el primer administrador y rotar el client secret de Auth0 si fue compartido.
- Pruebas end-to-end en emulador/dispositivo de los flujos vendedor, administrador y calificaciones.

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

## Cuentas y roles

No hay usuarios de demostración con contraseña local: la autenticación es real con Auth0. Un usuario nuevo entra como **Comprador**; puede activarse como **Vendedor** desde su panel y un **Administrador** lo asigna un admin existente (desde el panel o con SQL). Ver [docs/BACKEND_SETUP.md](docs/BACKEND_SETUP.md#4-roles-y-primer-administrador).
