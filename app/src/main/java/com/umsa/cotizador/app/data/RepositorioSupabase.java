package com.umsa.cotizador.app.data;

import android.content.Context;

import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.model.ItemDeseo;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.util.OrdenadorPublicaciones;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

import okhttp3.Call;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Repositorio real: PostgREST de Supabase con RLS.
 * Usa solo URL + publishable key; el JWT de Auth0 viaja como Bearer cuando hay sesión.
 */
public final class RepositorioSupabase implements RepositorioCatalogo {
    private static final String SELECT = "id_publicacion,id_producto,precio,stock,estado,"
            + "negocios!inner(id_negocio,nombre,descripcion,latitud,longitud,referencia,estado),"
            + "productos!inner(id_producto,nombre,descripcion,categorias!inner(nombre))";

    private final Context contexto;
    private final RepositorioLocal listaLocal;
    private final OkHttpClient cliente;

    public RepositorioSupabase(Context context) {
        this.contexto = context.getApplicationContext();
        this.listaLocal = new RepositorioLocal(contexto);
        this.cliente = new OkHttpClient.Builder()
                .connectTimeout(3, TimeUnit.SECONDS)
                .readTimeout(3, TimeUnit.SECONDS)
                .writeTimeout(3, TimeUnit.SECONDS)
                .callTimeout(3, TimeUnit.SECONDS)
                .build();
    }

    @Override
    public void buscar(String texto, double minimo, double maximo, String orden,
                       Callback<List<Publicacion>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError("Supabase no configurado");
            return;
        }
        HttpUrl url = baseQuery()
                .addQueryParameter("estado", "eq.ACTIVO")
                .addQueryParameter("negocios.estado", "eq.APROBADO")
                .addQueryParameter("precio", "gte." + minimo)
                .addQueryParameter("order", "precio." + (OrdenadorPublicaciones.MAYOR_A_MENOR.equals(orden) ? "desc" : "asc"))
                .addQueryParameter("limit", "50")
                .build();
        if (maximo > 0) {
            url = url.newBuilder().addQueryParameter("precio", "lte." + maximo).build();
        }
        ejecutar(url, orden, texto == null ? "" : texto.trim(), callback);
    }

    @Override
    public void publicacionesDeProducto(String idProducto, Callback<List<Publicacion>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError("Supabase no configurado");
            return;
        }
        HttpUrl url = baseQuery()
                .addQueryParameter("id_producto", "eq." + idProducto)
                .addQueryParameter("estado", "eq.ACTIVO")
                .addQueryParameter("negocios.estado", "eq.APROBADO")
                .addQueryParameter("order", "precio.asc")
                .addQueryParameter("limit", "50")
                .build();
        ejecutar(url, OrdenadorPublicaciones.MENOR_A_MAYOR, "", callback);
    }

    private HttpUrl.Builder baseQuery() {
        return HttpUrl.parse(BuildConfig.SUPABASE_URL + "/rest/v1/publicaciones").newBuilder()
                .addQueryParameter("select", SELECT);
    }

    private void ejecutar(HttpUrl url, String orden, String texto,
                          Callback<List<Publicacion>> callback) {
        ejecutar(url, orden, texto, callback, true);
    }

    private void ejecutar(HttpUrl url, String orden, String texto,
                          Callback<List<Publicacion>> callback, boolean permitirReintento) {
        boolean usarJwt = SesionManager.hayJwt(contexto);
        Request.Builder constructor = new Request.Builder()
                .url(url)
                .header("apikey", BuildConfig.SUPABASE_ANON_KEY)
                .header("Accept", "application/json");
        // Solo se envía Authorization cuando hay un ID token vigente. La publishable key
        // va únicamente en `apikey`; mandarla como Bearer puede provocar PGRST303.
        if (usarJwt) {
            constructor.header("Authorization", "Bearer " + SesionManager.getToken(contexto));
        }
        Request peticion = constructor.build();

        cliente.newCall(peticion).enqueue(new okhttp3.Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                callback.onError("Sin conexión con Supabase: " + e.getMessage());
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (Response r = response) {
                    String cuerpo = r.body() == null ? "" : r.body().string();
                    if (!r.isSuccessful()) {
                        if (usarJwt && permitirReintento && esErrorDeToken(cuerpo)) {
                            // Token vencido o con iat adelantado: se descarta y se reintenta como invitado.
                            SesionManager.cerrarSesion(contexto);
                            ejecutar(url, orden, texto, callback, false);
                            return;
                        }
                        String pista = r.code() == 404
                                ? " Ejecuta supabase/schema.sql en el SQL Editor."
                                : "";
                        callback.onError(mensajeError(r.code(), cuerpo) + pista);
                        return;
                    }
                    callback.onExito(parsear(cuerpo, orden, texto));
                } catch (IOException | JSONException e) {
                    callback.onError("No se pudo leer la respuesta: " + e.getMessage());
                }
            }
        });
    }

    private static boolean esErrorDeToken(String cuerpo) {
        return cuerpo.contains("PGRST301") || cuerpo.contains("PGRST303");
    }

    private static String mensajeError(int codigo, String cuerpo) {
        if ((codigo == 401 || codigo == 403) && esErrorDeToken(cuerpo)) {
            return "Tu sesión de Auth0 expiró o no es válida. Vuelve a iniciar sesión; "
                    + "mientras tanto puedes buscar como invitado.";
        }
        return "Supabase respondió " + codigo + ": " + cuerpo;
    }

    private List<Publicacion> parsear(String cuerpo, String orden, String texto) throws JSONException {
        JSONArray filas = new JSONArray(cuerpo);
        List<Publicacion> resultado = new ArrayList<>();
        String filtro = texto.toLowerCase(Locale.ROOT);
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.optJSONObject(i);
            if (fila == null) continue;
            if (!"ACTIVO".equals(fila.optString("estado"))) continue;
            JSONObject negocio = fila.optJSONObject("negocios");
            JSONObject producto = fila.optJSONObject("productos");
            if (negocio == null || producto == null) continue;
            if (!"APROBADO".equals(negocio.optString("estado"))) continue;

            String nombre = producto.optString("nombre");
            JSONObject categoria = producto.optJSONObject("categorias");
            String nombreCategoria = categoria == null ? "" : categoria.optString("nombre");
            if (!filtro.isEmpty() && !nombre.toLowerCase(Locale.ROOT).contains(filtro)
                    && !nombreCategoria.toLowerCase(Locale.ROOT).contains(filtro)) continue;

            resultado.add(new Publicacion(
                    fila.optString("id_publicacion"), producto.optString("id_producto"),
                    nombre, nombreCategoria, producto.optString("descripcion"),
                    negocio.optString("id_negocio"), negocio.optString("nombre"),
                    negocio.optString("descripcion"),
                    negocio.optDouble("latitud"), negocio.optDouble("longitud"),
                    negocio.optString("referencia"), fila.optDouble("precio"), fila.optInt("stock")));
        }
        return OrdenadorPublicaciones.ordenar(resultado, orden);
    }

    // La lista de deseos sigue local mientras se migran sus tablas a RLS.
    @Override
    public List<ItemDeseo> leerListaDeseos() {
        return listaLocal.leerListaDeseos();
    }

    @Override
    public void guardarListaDeseos(List<ItemDeseo> items) {
        listaLocal.guardarListaDeseos(items);
    }
}
