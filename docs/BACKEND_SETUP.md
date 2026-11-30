# Configuración de backend (Auth0 + Supabase + Maps)

Esta guía describe **qué debe configurarse en los dashboards**. El código Android ya está listo y no contiene secretos: `local.properties` está ignorado por Git.

> Seguridad: el `client secret` de Auth0 **no se usa** en una app nativa (PKCE) y no debe subirse al repo. Si lo compartiste, rota el secret en Auth0 Dashboard > Applications > Settings > Client Secrets.

Valores públicos del proyecto (seguros de documentar):

| Dato | Valor |
| --- | --- |
| Supabase URL | `https://bghqythqqiybalylcuos.supabase.co` |
| Supabase publishable key | `sb_publishable_-49hbrkWBbG9YgOzkEsPSQ_lIcQQmTn` |
| Auth0 domain | `dev-quhn1hldfndg1yp5.us.auth0.com` |
| Auth0 client ID (Android) | `lA6ezaRxpkATQsvSAeD6F1iVakjYlfwZ` |
| Package / applicationId | `com.umsa.cotizador.app` |

---

## 1. `local.properties` local

Copia `local.properties.example` como `local.properties` y completa:

```properties
sdk.dir=C\:\\Users\\TU_USUARIO\\AppData\\Local\\Android\\Sdk
supabase.url=https://bghqythqqiybalylcuos.supabase.co
supabase.anon.key=sb_publishable_-49hbrkWBbG9YgOzkEsPSQ_lIcQQmTn
auth0.domain=dev-quhn1hldfndg1yp5.us.auth0.com
auth0.clientId=lA6ezaRxpkATQsvSAeD6F1iVakjYlfwZ
```

Verifica que Git no lo rastree:

```bash
git check-ignore -v local.properties
```

---

## 2. Auth0

### 2.1 Aplicación nativa

En Auth0 Dashboard > **Applications > Applications > Feri_Cot**:

1. Application Type: **Native**.
2. Allowed Callback URLs:

   ```text
   https://dev-quhn1hldfndg1yp5.us.auth0.com/android/com.umsa.cotizador.app/callback
   ```

3. Allowed Logout URLs: la misma URL anterior.
4. Advanced Settings > OAuth > Json Web Token Signature Algorithm: **RS256**.
   Supabase no admite HS256 ni PS256 para Auth0.

### 2.2 Android App Links (recomendado)

El SDK usa `auth0Scheme=https`, por lo que Android debe verificar el dominio:

1. Obtén el SHA256 del certificado de depuración:

   ```powershell
   keytool -list -v -keystore "$env:USERPROFILE\.android\debug.keystore" -alias androiddebugkey -storepass android -keypass android
   ```

   O desde el APK:

   ```powershell
   keytool -printcert -jarfile app-debug.apk
   ```

2. Auth0 Dashboard > Application > Advanced Settings > Device Settings > Android:
   - App Package Name: `com.umsa.cotizador.app`
   - SHA256 Cert Fingerprints: el valor obtenido (agrega también el de release cuando exista).

3. Verifica:

   ```text
   https://dev-quhn1hldfndg1yp5.us.auth0.com/.well-known/assetlinks.json
   ```

   Debe contener el package y la huella. Sin esto puede aparecer el selector de navegador.

### 2.3 Action de claims

1. Auth0 Dashboard > **Actions > Library > Build Custom > Post Login**.
2. Pega el contenido de [`auth0/post-login-action.js`](../auth0/post-login-action.js).
3. Deploy y arrastra la Action al **Login flow**.
4. La Action agrega al **ID token**:
   - `role: "authenticated"` (obligatorio para Supabase RLS).
   - `app_role: "Comprador" | "Vendedor" | "Administrador"` (según `app_metadata.role`).

Estado real del tenant: la Action **`Agregar roles Supabase`** ya fue creada, desplegada (`node22`, versión 1) y enlazada al trigger `post-login` mediante la Management API. El callback temporal `http://localhost:8484` usado para probar tokens ya fue removido.

Para probar roles, edita el usuario en Auth0 > User Management > Users > (usuario) > Metadata > `app_metadata`:

```json
{ "role": "Vendedor" }
```

---

## 3. Supabase

### 3.1 Esquema y RLS

1. Supabase Dashboard > **SQL Editor > New query**.
2. Pega todo [`supabase/schema.sql`](../supabase/schema.sql) y ejecuta **Run**.
3. Debe terminar sin errores. Crea tablas, índices, políticas RLS y el bucket público `productos`.

Verificación rápida (REST):

```text
GET https://bghqythqqiybalylcuos.supabase.co/rest/v1/publicaciones?select=id_publicacion&limit=1
apikey: sb_publishable_-49hbrkWBbG9YgOzkEsPSQ_lIcQQmTn
```

Antes del SQL devuelve **404**; después debe devolver **200** con `[]` (o filas).

> La publishable key va **solo** en `apikey`. Nunca debe enviarse como `Authorization: Bearer`.

### 3.2 Migración fase 2 (roles, calificaciones, fotos y RPCs)

Después de `schema.sql`, ejecuta [`supabase/migracion_fase2.sql`](../supabase/migracion_fase2.sql) en el mismo **SQL Editor**. El script es idempotente.

Incluye:

- `es_admin()` / `es_vendedor()` con el rol efectivo del JWT y de `public.usuarios.id_rol`.
- Triggers para crear/actualizar `public.usuarios` al iniciar sesión y para mantener `actualizado_en`.
- Políticas RLS de vendedor y administrador para negocios, publicaciones, productos, fotos, calificaciones, comentarios y reportes.
- Políticas de Storage por carpeta (`<id_usuario>/<archivo>`).
- Índices de catálogo y RPCs atómicas:
  - `reemplazar_lista_deseos`
  - `crear_producto_publicacion`
  - `actualizar_producto_publicacion` (incluye `p_id_categoria`)

Verificación de que los RPCs quedaron desplegados (debe responder **200**, no 404 `PGRST202`):

```text
POST /rest/v1/rpc/reemplazar_lista_deseos
POST /rest/v1/rpc/crear_producto_publicacion
POST /rest/v1/rpc/actualizar_producto_publicacion
apikey: sb_publishable_-49hbrkWBbG9YgOzkEsPSQ_lIcQQmTn
```

Sin JWT pueden responder con un error de permisos o de parámetros; lo importante es que la función exista (no `PGRST202`).

### 3.3 Third-party Auth con Auth0

1. Supabase Dashboard > **Authentication > Sign In / Providers > Third-party Auth** (o *Authentication settings > Third-Party Auth*).
2. Add integration > **Auth0**.
3. Datos del tenant:
   - Tenant: `dev-quhn1hldfndg1yp5`
   - Tenant region: `us` (el dominio termina en `.us.auth0.com`; omítelo si el dashboard no lo pide).
   - En el formulario **Add new Auth0 connection**, el campo *Auth0 domain name* acepta el valor sin `https://` y sin el sufijo `.auth0.com`, que el dashboard agrega automáticamente. El valor correcto es:

     ```text
     dev-quhn1hldfndg1yp5.us
     ```

   > Si se escribe solo `dev-quhn1hldfndg1yp5`, Supabase intenta leer `https://dev-quhn1hldfndg1yp5.auth0.com/.well-known/jwks.json` y falla con `Fetching of the JWT signing keys (JWKS) ... failed`.

Equivalente en `supabase/config.toml` (si se usa CLI):

```toml
[auth.third_party.auth0]
tenant = "dev-quhn1hldfndg1yp5"
tenant_region = "us"
```

4. Guarda y espera a que el integration quede habilitado.

> La app envía el **ID token** de Auth0 como `Authorization: Bearer <id_token>` a PostgREST y Storage. Sin el claim `role=authenticated`, Supabase aplicaría el rol `anon` y las políticas de usuario no funcionarían.

### 3.4 Datos de prueba

El catálogo local de demostración ya funciona sin backend. Para ver datos reales, inserta negocios, productos y publicaciones desde el panel de vendedor (`SellerActivity`) o desde SQL Editor. Las políticas RLS solo muestran al comprador los negocios `APROBADO` y las publicaciones `ACTIVO`; un administrador debe aprobarlos desde `AdminActivity`.

`supabase/seed.sql` ya fue ejecutado. La verificación esperada por REST es:

```text
GET /rest/v1/publicaciones?select=precio,negocios(nombre),productos(nombre)&estado=eq.ACTIVO&order=precio.asc

[{"precio":299.00,"negocios":{"nombre":"Puesto 27 - Tools Uyustus"},"productos":{"nombre":"Taladro percutor 800W"}},
 {"precio":320.00,"negocios":{"nombre":"Puesto 12 - Ferreteria El Tio"},"productos":{"nombre":"Taladro percutor 800W"}}]
```

Con el ID token de Auth0 la consulta devuelve **200**; sin él, o con el integration deshabilitado, devuelve **401 `No suitable key was found to decode the JWT`**.

---

## 4. Roles y primer administrador

El rol efectivo de la app se obtiene, en este orden:

1. Claim `app_role` del ID token (`Comprador`, `Vendedor`, `Administrador`).
2. Claim `https://uyustus.bo/role`.
3. Columna `public.usuarios.id_rol`.

El rol de Auth0 no se deduce del correo: se configura en la Action `Agregar roles Supabase` (ver 2.3) a partir de `app_metadata.role`.

- Un **Comprador** puede activarse como **Vendedor** desde su panel; es una acción propia permitida por RLS.
- Solo un **Administrador** puede asignar el rol Administrador, desde `AdminActivity` o con SQL.
- Para promover al primer administrador, inicia sesión una vez con esa cuenta (para que exista su fila) y luego ejecuta en **SQL Editor**:

```sql
update public.usuarios
   set id_rol = 'Administrador'
 where correo = 'admin@tu-dominio.com';
```

Cierra y abre sesión (o vuelve a la pantalla principal) para que `MainActivity` resincronice el perfil y muestre el panel de administración.

---

## 5. Mapa (OpenStreetMap, sin API key)

El mapa usa la misma base que el proyecto *Sistema de Incendios* (Análisis II): **Leaflet + teselas de OpenStreetMap**. En Android se usa el equivalente nativo `org.osmdroid:osmdroid-android:6.1.20`, que consume `tile.openstreetmap.org`, así que **no hay que crear ni pegar ninguna key**.

- No hay `maps.apiKey` en `local.properties`, ni placeholder `${mapsApiKey}`, ni meta-data de Google Maps en el manifiesto.
- Funciona en cualquier emulador, incluso uno sin Google Play Services.
- `MapActivity` configura el `user-agent` y guarda las teselas en `getCacheDir()/osmdroid/tiles`, por lo que no pide permisos de almacenamiento externo.
- Requiere `INTERNET` (ya declarado en el manifiesto) para descargar las teselas.

> Una key de SerpApi (64 caracteres hexadecimales) no aplica: es para buscar en Google, no para teselas de mapas. Tampoco se necesita una key `AIza…` de Google Cloud.

---

## 6. Ejecutar y comprobar

```powershell
.\gradlew.bat --no-daemon assembleDebug lintDebug testDebugUnitTest
```

Flujo esperado en el dispositivo:

1. Pantalla principal con botón **Iniciar sesión con Auth0** (también aparece al agotar las 3 cotizaciones anónimas) y pantalla de login con el mismo botón.
2. Universal Login (Chrome Custom Tab) → retorno al callback `https://.../android/com.umsa.cotizador.app/callback`.
3. `AuthManager` guarda el ID token; `RepositorioSupabase` consulta PostgREST con ese JWT.
4. Búsqueda, comparación y mapa usan filas reales de Supabase.
5. **Vendedor:** desde su panel registra el negocio (marcador OSM + referencia), publica un producto con precio, stock, características y fotos, y puede editarlo o eliminarlo.
6. **Administrador:** aprueba negocios, verifica publicaciones, cambia roles y gestiona reportes.
7. **Comprador autenticado:** en el detalle de una publicación califica (1–5, una sola vez por producto), comenta precio/existencia/veracidad y puede reportar.

Si aparece `Supabase respondió 404 ... Ejecuta supabase/schema.sql`, significa que el SQL del paso 3.1 aún no se aplicó. Si un RPC responde 404 `PGRST202`, falta ejecutar `supabase/migracion_fase2.sql` (paso 3.2). Si aparece `401`, revisa el integration third-party y el claim `role`.

### `PGRST303: JWT claims validation or parsing failed`

El ID token de Auth0 caduca (claim `exp`). La app valida `exp`, `iat` y `nbf` antes de enviarlo y, si no es vigente, omite el header `Authorization` y consulta como invitado con la publishable key. Si aun así PostgREST responde `PGRST303`, descarta la sesión y reintenta una vez como invitado; vuelve a iniciar sesión para renovar el token. La publishable key (`sb_publishable_…`) va **solo** en `apikey`; nunca debe enviarse como `Authorization: Bearer`.
