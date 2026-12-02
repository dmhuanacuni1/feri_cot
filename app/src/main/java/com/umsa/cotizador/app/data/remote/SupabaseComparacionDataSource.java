package com.umsa.cotizador.app.data.remote;

import android.content.Context;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;

import org.json.JSONException;

import java.util.List;

import okhttp3.HttpUrl;

/** Implementación PostgREST de ComparacionDataSource (HTTPS, lectura pública con RLS). */
public final class SupabaseComparacionDataSource implements ComparacionDataSource {
    private static final String SIN_BACKEND = "Supabase no está configurado en local.properties.";

    private final ClienteSupabase cliente;

    /** Crea el data source con el contexto de la aplicación. */
    public SupabaseComparacionDataSource(Context context) {
        this.cliente = new ClienteSupabase(context.getApplicationContext());
    }

    /** Constructor para inyectar el cliente HTTP en pruebas de integración. */
    public SupabaseComparacionDataSource(ClienteSupabase cliente) {
        this.cliente = cliente;
    }

    @Override
    public void compararProducto(String idProducto, String nombreProducto,
                                 Callback<List<ResultadoBusqueda>> callback) {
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
                .addQueryParameter("order", "precio.asc")
                .addQueryParameter("limit", "100");

        String nombreLimpio = ResultadoBusquedaJsonParser.limpiarFiltro(nombreProducto);
        if (!nombreLimpio.isEmpty()) {
            url.addQueryParameter("productos.nombre", "ilike.*" + nombreLimpio + "*");
        } else if (idProducto != null && !idProducto.trim().isEmpty()) {
            url.addQueryParameter("id_producto", "eq." + idProducto.trim());
        }

        cliente.get(url.build(), new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(ResultadoBusquedaJsonParser.parsearLista(dato));
                } catch (JSONException e) {
                    callback.onError("Respuesta de comparación inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }
}
