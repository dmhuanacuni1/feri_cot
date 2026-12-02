package com.umsa.cotizador.app.data;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;

import com.umsa.cotizador.app.BuildConfig;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

/**
 * Cliente único para PostgREST y Storage de Supabase.
 * - La publishable key va solo en `apikey`.
 * - El ID token de Auth0 va en `Authorization` únicamente si está vigente.
 * - Las lecturas reintentan como invitado ante PGRST301/303; las escrituras no
 *   se reintentan para no duplicar operaciones.
 * - Los callbacks se entregan en el hilo principal.
 */
public final class ClienteSupabase {
    private static final MediaType JSON = MediaType.parse("application/json; charset=utf-8");

    private final Context contexto;
    private final OkHttpClient cliente;
    private final OkHttpClient clienteSubida;
    private final Handler principal = new Handler(Looper.getMainLooper());

    public ClienteSupabase(Context context) {
        this.contexto = context.getApplicationContext();
        this.cliente = new OkHttpClient.Builder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(3, TimeUnit.SECONDS)
                .writeTimeout(3, TimeUnit.SECONDS)
                .callTimeout(3, TimeUnit.SECONDS)
                .build();
        // Las fotos pueden pesar más que una consulta normal.
        this.clienteSubida = new OkHttpClient.Builder()
                .connectTimeout(15, TimeUnit.SECONDS)
                .readTimeout(45, TimeUnit.SECONDS)
                .writeTimeout(45, TimeUnit.SECONDS)
                .callTimeout(60, TimeUnit.SECONDS)
                .build();
    }

    public static boolean disponible() {
        return Configuracion.hayBackend();
    }

    public boolean haySesion() {
        return SesionManager.hayJwt(contexto);
    }

    public HttpUrl restUrl(String tabla, Map<String, String> parametros) {
        return url("/rest/v1/" + tabla, parametros);
    }

    public HttpUrl rpcUrl(String funcion) {
        return url("/rest/v1/rpc/" + funcion, null);
    }

    public HttpUrl url(String ruta, Map<String, String> parametros) {
        HttpUrl.Builder builder = HttpUrl.parse(BuildConfig.SUPABASE_URL + ruta).newBuilder();
        if (parametros != null) {
            for (Map.Entry<String, String> e : parametros.entrySet()) {
                builder.addQueryParameter(e.getKey(), e.getValue());
            }
        }
        return builder.build();
    }

    public void get(HttpUrl url, Callback<String> callback) {
        ejecutar(cliente, base(url, true).get().build(), true, callback);
    }

    public void get(String tabla, Map<String, String> parametros, Callback<String> callback) {
        get(restUrl(tabla, parametros), callback);
    }

    public void post(String tabla, Map<String, String> parametros, String json,
                     String prefer, Callback<String> callback) {
        Request.Builder builder = base(restUrl(tabla, parametros), true)
                .post(RequestBody.create(json == null ? "{}" : json, JSON));
        if (prefer != null) builder.header("Prefer", prefer);
        ejecutar(cliente, builder.build(), false, callback);
    }

    public void patch(String tabla, String columna, String valor, String json,
                      Callback<String> callback) {
        Map<String, String> filtros = new HashMap<>();
        filtros.put(columna, "eq." + valor);
        Request.Builder builder = base(restUrl(tabla, filtros), true)
                .patch(RequestBody.create(json == null ? "{}" : json, JSON))
                .header("Prefer", "return=minimal");
        ejecutar(cliente, builder.build(), false, callback);
    }

    public void delete(String tabla, String columna, String valor, Callback<String> callback) {
        Map<String, String> filtros = new HashMap<>();
        filtros.put(columna, "eq." + valor);
        delete(tabla, filtros, callback);
    }

    public void delete(String tabla, Map<String, String> filtros, Callback<String> callback) {
        ejecutar(cliente, base(restUrl(tabla, filtros), true).delete().build(), false, callback);
    }

    public void rpc(String funcion, String json, Callback<String> callback) {
        Request.Builder builder = base(rpcUrl(funcion), true)
                .post(RequestBody.create(json == null ? "{}" : json, JSON))
                .header("Prefer", "return=representation");
        ejecutar(cliente, builder.build(), false, callback);
    }

    /** Sube una foto a Storage en la ruta indicada (por ejemplo &lt;id_usuario&gt;/foto.jpg). */
    public void subirImagen(String ruta, byte[] bytes, String mime, Callback<String> callback) {
        if (!haySesion()) {
            callback.onError("Inicia sesión para subir fotos.");
            return;
        }
        MediaType tipo = MediaType.parse(mime == null || mime.trim().isEmpty()
                ? "image/jpeg" : mime);
        Request peticion = new Request.Builder()
                .url(BuildConfig.SUPABASE_URL + "/storage/v1/object/productos/" + ruta)
                .header("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .header("Authorization", "Bearer " + SesionManager.getToken(contexto))
                .header("x-upsert", "true")
                .post(RequestBody.create(bytes, tipo))
                .build();
        ejecutar(clienteSubida, peticion, false, callback);
    }

    private Request.Builder base(HttpUrl url, boolean conJwt) {
        Request.Builder builder = new Request.Builder()
                .url(url)
                .header("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .header("Accept", "application/json");
        if (conJwt && SesionManager.hayJwt(contexto)) {
            builder.header("Authorization", "Bearer " + SesionManager.getToken(contexto));
        }
        return builder;
    }

    private void ejecutar(OkHttpClient http, Request peticion, boolean reintentar,
                          Callback<String> callback) {
        final boolean usabaJwt = peticion.header("Authorization") != null;
        http.newCall(peticion).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                aPrincipal(() -> callback.onError("Sin conexión con Supabase: " + e.getMessage()));
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (Response r = response) {
                    final String cuerpo = r.body() == null ? "" : r.body().string();
                    if (!r.isSuccessful()) {
                        if (usabaJwt && reintentar && esErrorDeToken(cuerpo)) {
                            // Token vencido o con iat adelantado: se descarta y se
                            // reintenta la lectura como invitado.
                            SesionManager.cerrarSesion(contexto);
                            Request sinToken = peticion.newBuilder().removeHeader("Authorization").build();
                            ejecutar(http, sinToken, false, callback);
                            return;
                        }
                        final int codigo = r.code();
                        aPrincipal(() -> callback.onError(mensajeError(codigo, cuerpo)));
                        return;
                    }
                    aPrincipal(() -> callback.onExito(cuerpo));
                } catch (IOException e) {
                    aPrincipal(() -> callback.onError("No se pudo leer la respuesta: " + e.getMessage()));
                }
            }
        });
    }

    private void aPrincipal(Runnable accion) {
        if (Looper.myLooper() == Looper.getMainLooper()) accion.run();
        else principal.post(accion);
    }

    public static boolean esErrorDeToken(String cuerpo) {
        if (cuerpo == null) return false;
        return cuerpo.contains("PGRST301") || cuerpo.contains("PGRST303")
                || cuerpo.contains("JWT expired") || cuerpo.contains("invalid JWT");
    }

    public static String mensajeError(int codigo, String cuerpo) {
        if ((codigo == 401 || codigo == 403) && esErrorDeToken(cuerpo)) {
            return "Tu sesión de Auth0 expiró o no es válida. Vuelve a iniciar sesión; "
                    + "mientras tanto puedes buscar como invitado.";
        }
        if (codigo == 403) {
            return "Permiso denegado (403): verifica tu rol en Supabase y las políticas RLS. "
                    + "Detalle: " + cuerpo;
        }
        if (codigo == 404) {
            return "Supabase respondió 404. Ejecuta supabase/schema.sql y "
                    + "supabase/migracion_fase2.sql en el SQL Editor.";
        }
        if (codigo == 409) {
            return "El registro ya existe o entra en conflicto con otro dato.";
        }
        return "Supabase respondió " + codigo + ": " + cuerpo;
    }
}
