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
maps.apiKey=TU_API_KEY_DE_GOOGLE_MAPS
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
Authorization: Bearer sb_publishable_-49hbrkWBbG9YgOzkEsPSQ_lIcQQmTn
```

Antes del SQL devuelve **404**; después debe devolver **200** con `[]` (o filas).

### 3.2 Third-party Auth con Auth0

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

### 3.3 Datos de prueba

El catálogo local de demostración ya funciona sin backend. Para ver datos reales, inserta negocio aprobado, producto con categoría y publicación activa desde SQL Editor (o desde el panel de vendedor cuando se migre). Las políticas RLS solo muestran al comprador los negocios `APROBADO` y las publicaciones `ACTIVO`.

`supabase/seed.sql` ya fue ejecutado. La verificación esperada por REST es:

```text
GET /rest/v1/publicaciones?select=precio,negocios(nombre),productos(nombre)&estado=eq.ACTIVO&order=precio.asc

[{"precio":299.00,"negocios":{"nombre":"Puesto 27 - Tools Uyustus"},"productos":{"nombre":"Taladro percutor 800W"}},
 {"precio":320.00,"negocios":{"nombre":"Puesto 12 - Ferreteria El Tio"},"productos":{"nombre":"Taladro percutor 800W"}}]
```

Con el ID token de Auth0 la consulta devuelve **200**; sin él, o con el integration deshabilitado, devuelve **401 `No suitable key was found to decode the JWT`**.

---

## 4. Google Maps

Fuente: [SDK de Maps para Android — Configura tu proyecto](https://developers.google.com/maps/documentation/android-sdk/config?hl=es-419) y [Usa claves de API](https://developers.google.com/maps/documentation/android-sdk/get-api-key?hl=es-419).

1. Verifica que el proyecto de Google Cloud tenga **facturación habilitada**.
2. Habilita la API:
   ```text
   https://console.cloud.google.com/apis/library/maps-android-backend.googleapis.com
   ```
   El botón debe decir **Manage** (si dice **Enable**, haz clic). Equivalente con CLI:
   ```bash
   gcloud services enable --project "PROJECT" "maps-android-backend.googleapis.com"
   ```
3. Crea la key en:
   ```text
   https://console.cloud.google.com/google/maps-apis/credentials
   ```
   **Create credentials → API key**. En *Select API restrictions* deja solamente **Maps SDK for Android**.
4. Restringe también por aplicación (**Application restrictions → Android apps**):
   - Package: `com.umsa.cotizador.app`
   - SHA256: `EB:AE:09:B4:DD:70:14:D5:E1:28:76:A1:15:58:17:15:F4:DD:C3:7D:04:3A:6D:84:60:DC:E1:C2:FD:25:1D:D4`
5. Copia la key (empieza con `AIza…`) a `local.properties`:
   ```properties
   maps.apiKey=AIza...
   ```
   El proyecto usa directamente `local.properties` como fuente del placeholder `${mapsApiKey}` y de `BuildConfig.MAPS_API_KEY`; no necesita el plugin `secrets-gradle-plugin`. `local.properties` está en `.gitignore`.
6. El emulador debe tener **Google APIs / Google Play** (no un system image genérico), porque Maps SDK requiere Google Play services.

> Una key de SerpApi (64 caracteres hexadecimales) no sirve aquí. Sin `maps.apiKey`, `Configuracion.hayMapa()` es `false` y la app muestra las referencias de texto.

---

## 5. Ejecutar y comprobar

```powershell
.\gradlew.bat --no-daemon assembleDebug lintDebug testDebugUnitTest
```

Flujo esperado en el dispositivo:

1. Pantalla principal con botón **Iniciar sesión con Auth0** (también aparece al agotar las 3 cotizaciones anónimas) y pantalla de login con el mismo botón.
2. Universal Login (Chrome Custom Tab) → retorno al callback `https://.../android/com.umsa.cotizador.app/callback`.
3. `AuthManager` guarda el ID token; `RepositorioSupabase` consulta PostgREST con ese JWT.
4. Búsqueda, comparación y mapa usan filas reales de Supabase.

Si aparece `Supabase respondió 404 ... Ejecuta supabase/schema.sql`, significa que el SQL del paso 3.1 aún no se aplicó. Si aparece `401`, revisa el integration third-party y el claim `role`.
