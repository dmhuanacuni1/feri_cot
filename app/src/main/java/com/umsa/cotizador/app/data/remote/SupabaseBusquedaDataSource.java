package com.umsa.cotizador.app.data.remote;

import android.content.Context;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.HttpUrl;

/** Implementación PostgREST de BusquedaDataSource (HTTPS, lectura pública con RLS). */
public final class SupabaseBusquedaDataSource implements BusquedaDataSource {
    private static final String SIN_BACKEND = "Supabase no está configurado en local.properties.";

    private final ClienteSupabase cliente;

    /** Crea el data source con el contexto de la aplicación. */
    public SupabaseBusquedaDataSource(Context context) {
        this.cliente = new ClienteSupabase(context.getApplicationContext());
    }

    /** Constructor para inyectar el cliente HTTP en pruebas de integración. */
    public SupabaseBusquedaDataSource(ClienteSupabase cliente) {
        this.cliente = cliente;
    }

    @Override
    public void buscar(FiltroBusqueda filtro, Callback<List<ResultadoBusqueda>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        HttpUrl.Builder url = cliente.restUrl("publicaciones", null).newBuilder()
                .addQueryParameter("select", ResultadoBusquedaJsonParser.SELECT_PUBLICACION)
                .addQueryParameter("estado", "in.(Activa,ACTIVO)")
                .addQueryParameter("negocios.estado", "in.(Activo,APROBADO,En revisión)")
                .addQueryParameter("productos.estado", "in.(Activo,ACTIVO)")
                .addQueryParameter("stock", "gte.0")
                .addQueryParameter("order", "precio." + filtro.getOrden())
                .addQueryParameter("limit", String.valueOf(filtro.getLimite()))
                .addQueryParameter("offset", String.valueOf(filtro.getDesplazamiento()));

        String textoLimpio = ResultadoBusquedaJsonParser.limpiarFiltro(filtro.getTexto());
        if (!textoLimpio.isEmpty()) {
            url.addQueryParameter("productos.nombre", "ilike.*" + textoLimpio + "*");
        }
        if (filtro.getIdCategoria() != null) {
            url.addQueryParameter("productos.id_categoria", "eq." + filtro.getIdCategoria());
        }
        if (filtro.getPrecioMinimo() != null) {
            url.addQueryParameter("precio", "gte." + filtro.getPrecioMinimo().toPlainString());
        }
        if (filtro.getPrecioMaximo() != null) {
            url.addQueryParameter("precio", "lte." + filtro.getPrecioMaximo().toPlainString());
        }

        cliente.get(url.build(), new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(ResultadoBusquedaJsonParser.parsearLista(dato));
                } catch (JSONException e) {
                    callback.onError("Respuesta de búsqueda inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void listarCategorias(Callback<List<Categoria>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        Map<String, String> parametros = new HashMap<>();
        parametros.put("select", "id_categoria,nombre,descripcion");
        parametros.put("order", "nombre.asc");
        parametros.put("limit", "100");
        cliente.get("categorias", parametros, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(parsearCategorias(dato));
                } catch (JSONException e) {
                    callback.onError("Respuesta de categorías inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    /** Convierte la respuesta JSON de categorías en POJOs. */
    private List<Categoria> parsearCategorias(String dato) throws JSONException {
        List<Categoria> lista = new ArrayList<>();
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.optJSONObject(i);
            if (fila == null) {
                continue;
            }
            lista.add(new Categoria(
                    fila.optString("id_categoria", ""),
                    fila.optString("nombre", ""),
                    fila.optString("descripcion", "")));
        }
        return lista;
    }
}
