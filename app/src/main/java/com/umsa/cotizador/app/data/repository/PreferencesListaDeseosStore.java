package com.umsa.cotizador.app.data.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import com.umsa.cotizador.app.data.model.ItemListaDeseos;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Implementación de ListaDeseosLocalStore sobre SharedPreferences. */
public final class PreferencesListaDeseosStore implements ListaDeseosLocalStore {
    private static final String PREFS = "uyustus_lista_deseos_mod06";
    private static final String KEY_ID_SESION = "id_sesion";
    private static final String KEY_ITEMS = "items_json";
    private static final String KEY_CONTEO = "cotizaciones_anonimas";
    private static final String KEY_PRIMERA_MS = "primera_cotizacion_ms";

    private final SharedPreferences prefs;

    /** Crea el almacén local usando el contexto de la aplicación. */
    public PreferencesListaDeseosStore(Context context) {
        this.prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    @Override
    public String obtenerOGenerarIdSesion() {
        String id = prefs.getString(KEY_ID_SESION, "");
        if (id.isEmpty()) {
            id = UUID.randomUUID().toString();
            prefs.edit().putString(KEY_ID_SESION, id).apply();
        }
        return id;
    }

    @Override
    public List<ItemListaDeseos> leerItems() {
        List<ItemListaDeseos> lista = new ArrayList<>();
        String crudo = prefs.getString(KEY_ITEMS, "[]");
        try {
            JSONArray arreglo = new JSONArray(crudo);
            for (int i = 0; i < arreglo.length(); i++) {
                JSONObject o = arreglo.optJSONObject(i);
                if (o == null) {
                    continue;
                }
                lista.add(new ItemListaDeseos(
                        o.optString("id_publicacion", ""),
                        o.optString("nombre_producto", ""),
                        o.optString("nombre_negocio", ""),
                        decimal(o.optString("precio_unitario", "0")),
                        o.optInt("cantidad", 1)));
            }
        } catch (JSONException ignorado) {
            return lista;
        }
        return lista;
    }

    @Override
    public void guardarItems(List<ItemListaDeseos> items) {
        JSONArray arreglo = new JSONArray();
        if (items != null) {
            for (ItemListaDeseos item : items) {
                try {
                    JSONObject o = new JSONObject();
                    o.put("id_publicacion", item.getIdPublicacion());
                    o.put("nombre_producto", item.getNombreProducto());
                    o.put("nombre_negocio", item.getNombreNegocio());
                    o.put("precio_unitario", item.getPrecioUnitario().toPlainString());
                    o.put("cantidad", item.getCantidad());
                    arreglo.put(o);
                } catch (JSONException e) {
                    Log.w(PREFS, "No se pudo serializar un ítem de la lista", e);
                }
            }
        }
        prefs.edit().putString(KEY_ITEMS, arreglo.toString()).apply();
    }

    @Override
    public int getConteoCotizaciones() {
        return prefs.getInt(KEY_CONTEO, 0);
    }

    @Override
    public int registrarCotizacionAnonima() {
        int actual = Math.min(LIMITE_COTIZACIONES_ANONIMAS, getConteoCotizaciones() + 1);
        SharedPreferences.Editor editor = prefs.edit().putInt(KEY_CONTEO, actual);
        if (!tienePrimeraCotizacion()) {
            editor.putLong(KEY_PRIMERA_MS, System.currentTimeMillis());
        }
        editor.apply();
        return actual;
    }

    @Override
    public boolean tienePrimeraCotizacion() {
        return prefs.getLong(KEY_PRIMERA_MS, 0L) > 0L;
    }

    private BigDecimal decimal(String valor) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
