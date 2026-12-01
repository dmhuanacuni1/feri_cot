package com.umsa.cotizador.app.data.remote;

import android.content.Context;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.model.ItemListaDeseos;
import com.umsa.cotizador.app.data.model.ListaDeseos;
import com.umsa.cotizador.app.utils.CalculadoraListaDeseos;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Implementación PostgREST de ListaDeseosDataSource (HTTPS + RLS por usuario). */
public final class SupabaseListaDeseosDataSource implements ListaDeseosDataSource {
    private static final String SIN_BACKEND = "Supabase no está configurado en local.properties.";

    private final ClienteSupabase cliente;

    /** Crea el data source con el contexto de la aplicación. */
    public SupabaseListaDeseosDataSource(Context context) {
        this.cliente = new ClienteSupabase(context.getApplicationContext());
    }

    /** Constructor para inyectar el cliente HTTP en pruebas de integración. */
    public SupabaseListaDeseosDataSource(ClienteSupabase cliente) {
        this.cliente = cliente;
    }

    @Override
    public void cargarAbierta(String idUsuario, Callback<ListaDeseos> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        Map<String, String> params = new HashMap<>();
        params.put("select", "id_lista,id_usuario,id_sesion,estado,"
                + "lista_deseo_items(cantidad,precio_unitario,"
                + "publicaciones(id_publicacion,precio,productos(nombre),negocios(nombre)))");
        params.put("id_usuario", "eq." + idUsuario);
        params.put("estado", "eq." + ListaDeseos.ESTADO_ABIERTA);
        params.put("order", "creado_en.desc");
        params.put("limit", "1");

        cliente.get("lista_deseos", params, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(parsearLista(dato, idUsuario));
                } catch (JSONException e) {
                    callback.onError("Respuesta de lista de deseos inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void guardar(String idUsuario, String idSesion, String estado,
                        List<ItemListaDeseos> items, Callback<ListaDeseos> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONArray arreglo = new JSONArray();
            for (ItemListaDeseos item : items) {
                JSONObject o = new JSONObject();
                o.put("id_publicacion", item.getIdPublicacion());
                o.put("cantidad", item.getCantidad());
                arreglo.put(o);
            }
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("p_items", arreglo);
            cuerpo.put("p_id_sesion", idSesion == null ? JSONObject.NULL : idSesion);
            cuerpo.put("p_estado", estado == null ? ListaDeseos.ESTADO_ABIERTA : estado);

            cliente.rpc("guardar_lista_deseos_mod06", cuerpo.toString(), new Callback<String>() {
                @Override
                public void onExito(String dato) {
                    String idLista = dato == null ? "" : dato.replace("\"", "").trim();
                    callback.onExito(new ListaDeseos(
                            idLista,
                            idUsuario,
                            idSesion,
                            estado == null ? ListaDeseos.ESTADO_ABIERTA : estado,
                            items,
                            CalculadoraListaDeseos.calcularTotal(items)));
                }

                @Override
                public void onError(String mensaje) {
                    callback.onError(mensaje);
                }
            });
        } catch (JSONException e) {
            callback.onError("No se pudo preparar la lista de deseos: " + e.getMessage());
        }
    }

    private ListaDeseos parsearLista(String dato, String idUsuario) throws JSONException {
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        if (filas.length() == 0) {
            return new ListaDeseos("", idUsuario, null, ListaDeseos.ESTADO_ABIERTA,
                    Collections.emptyList(), BigDecimal.ZERO);
        }
        JSONObject fila = filas.optJSONObject(0);
        if (fila == null) {
            return new ListaDeseos("", idUsuario, null, ListaDeseos.ESTADO_ABIERTA,
                    Collections.emptyList(), BigDecimal.ZERO);
        }
        List<ItemListaDeseos> items = new ArrayList<>();
        JSONArray itemsJson = fila.optJSONArray("lista_deseo_items");
        if (itemsJson != null) {
            for (int i = 0; i < itemsJson.length(); i++) {
                ItemListaDeseos item = parsearItem(itemsJson.optJSONObject(i));
                if (item != null) {
                    items.add(item);
                }
            }
        }
        return new ListaDeseos(
                fila.optString("id_lista", ""),
                fila.isNull("id_usuario") ? idUsuario : fila.optString("id_usuario", idUsuario),
                fila.isNull("id_sesion") ? null : fila.optString("id_sesion", ""),
                fila.optString("estado", ListaDeseos.ESTADO_ABIERTA),
                items,
                CalculadoraListaDeseos.calcularTotal(items));
    }

    private ItemListaDeseos parsearItem(JSONObject fila) {
        if (fila == null) {
            return null;
        }
        JSONObject pub = fila.optJSONObject("publicaciones");
        if (pub == null) {
            return null;
        }
        JSONObject prod = pub.optJSONObject("productos");
        JSONObject neg = pub.optJSONObject("negocios");
        BigDecimal precio = decimal(pub.optString("precio", ""));
        if (precio.compareTo(BigDecimal.ZERO) == 0 && fila.has("precio_unitario")) {
            precio = decimal(fila.optString("precio_unitario", "0"));
        }
        return new ItemListaDeseos(
                pub.optString("id_publicacion", ""),
                prod == null ? "" : prod.optString("nombre", ""),
                neg == null ? "" : neg.optString("nombre", ""),
                precio,
                fila.optInt("cantidad", 1));
    }

    private BigDecimal decimal(String valor) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
