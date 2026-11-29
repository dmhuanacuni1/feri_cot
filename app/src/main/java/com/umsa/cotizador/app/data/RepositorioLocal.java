package com.umsa.cotizador.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import com.umsa.cotizador.app.model.ItemDeseo;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.util.OrdenadorPublicaciones;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Repositorio de demostración sobre SharedPreferences + JSON.
 * Mantiene la misma forma de datos que Supabase (negocios, productos, publicaciones),
 * para que el cambio a red no obligue a reescribir ViewModels ni pantallas.
 */
public final class RepositorioLocal implements RepositorioCatalogo {
    private static final String PREFS = "uyustus_demo";
    private static final String CATALOGO = "catalogo_json";
    private static final String DESEOS = "lista_deseos_json";

    private final Context contexto;

    public RepositorioLocal(Context context) {
        this.contexto = context.getApplicationContext();
    }

    private SharedPreferences prefs() {
        return contexto.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    private JSONObject catalogo() {
        String raw = prefs().getString(CATALOGO, "");
        if (!raw.isEmpty()) {
            try {
                return new JSONObject(raw);
            } catch (JSONException ignorado) {
                // Se regenera el catálogo de demostración.
            }
        }
        JSONObject semilla = sembrar();
        prefs().edit().putString(CATALOGO, semilla.toString()).apply();
        return semilla;
    }

    private JSONObject sembrar() {
        JSONObject root = new JSONObject();
        try {
            JSONArray negocios = new JSONArray();
            negocios.put(negocio("n1", "Puesto Central Uyustus", "Electrónica en general",
                    -16.4990, -68.1310, "Calle Uyustus, puesto 12"));
            negocios.put(negocio("n2", "Puesto 24 - Pasillo A", "Accesorios y cargadores",
                    -16.4998, -68.1302, "Pasillo A, puesto 24"));
            negocios.put(negocio("n3", "Multitienda El Alto", "Variedades al por menor",
                    -16.5010, -68.1320, "Puesto 41, cerca de la esquina"));

            JSONArray productos = new JSONArray();
            productos.put(producto("p1", "Audífonos Bluetooth", "Electrónica",
                    "Audífonos inalámbricos con estuche", ""));
            productos.put(producto("p2", "Cargador USB-C", "Electrónica",
                    "Cargador rápido de 20 W", ""));
            productos.put(producto("p3", "Funda para celular", "Accesorios",
                    "Funda protectora de silicona", ""));

            JSONArray publicaciones = new JSONArray();
            publicaciones.put(publicacion("pub1", "p1", "n1", 65.0, 8));
            publicaciones.put(publicacion("pub2", "p1", "n2", 58.5, 4));
            publicaciones.put(publicacion("pub3", "p1", "n3", 72.0, 6));
            publicaciones.put(publicacion("pub4", "p2", "n1", 35.0, 12));
            publicaciones.put(publicacion("pub5", "p2", "n2", 32.0, 3));
            publicaciones.put(publicacion("pub6", "p3", "n3", 18.0, 10));

            root.put("negocios", negocios);
            root.put("productos", productos);
            root.put("publicaciones", publicaciones);
        } catch (JSONException ignorado) {
            return new JSONObject();
        }
        return root;
    }

    private JSONObject negocio(String id, String nombre, String descripcion,
                               double lat, double lng, String referencia) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("nombre", nombre);
        o.put("descripcion", descripcion);
        o.put("latitud", lat);
        o.put("longitud", lng);
        o.put("referencia", referencia);
        o.put("estado", "APROBADO");
        return o;
    }

    private JSONObject producto(String id, String nombre, String categoria,
                                String descripcion, String imagenUrl) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("nombre", nombre);
        o.put("categoria", categoria);
        o.put("descripcion", descripcion);
        o.put("imagen_url", imagenUrl);
        return o;
    }

    private JSONObject publicacion(String id, String idProducto, String idNegocio,
                                   double precio, int stock) throws JSONException {
        JSONObject o = new JSONObject();
        o.put("id", id);
        o.put("id_producto", idProducto);
        o.put("id_negocio", idNegocio);
        o.put("precio", precio);
        o.put("stock", stock);
        o.put("estado", "ACTIVO");
        return o;
    }

    private Map<String, JSONObject> indice(JSONArray array, String clave) {
        Map<String, JSONObject> mapa = new HashMap<>();
        for (int i = 0; i < array.length(); i++) {
            JSONObject o = array.optJSONObject(i);
            if (o != null) mapa.put(o.optString(clave), o);
        }
        return mapa;
    }

    @Override
    public void buscar(String texto, double minimo, double maximo, String orden,
                       Callback<List<Publicacion>> callback) {
        try {
            JSONObject root = catalogo();
            JSONArray publicaciones = root.optJSONArray("publicaciones");
            JSONArray negociosArray = root.optJSONArray("negocios");
            JSONArray productosArray = root.optJSONArray("productos");
            if (publicaciones == null || negociosArray == null || productosArray == null) {
                callback.onError("Catálogo no disponible");
                return;
            }
            Map<String, JSONObject> negocios = indice(negociosArray, "id");
            Map<String, JSONObject> productos = indice(productosArray, "id");
            String filtro = texto == null ? "" : texto.trim().toLowerCase(Locale.ROOT);
            List<Publicacion> resultado = new ArrayList<>();

            for (int i = 0; i < publicaciones.length(); i++) {
                JSONObject pub = publicaciones.optJSONObject(i);
                if (pub == null || !"ACTIVO".equals(pub.optString("estado"))) continue;
                if (pub.optInt("stock", 0) <= 0) continue;
                JSONObject neg = negocios.get(pub.optString("id_negocio"));
                JSONObject prod = productos.get(pub.optString("id_producto"));
                if (neg == null || prod == null) continue;
                if (!"APROBADO".equals(neg.optString("estado"))) continue;
                double precio = pub.optDouble("precio", 0);
                if (precio < minimo || precio > maximo) continue;
                String nombre = prod.optString("nombre").toLowerCase(Locale.ROOT);
                String categoria = prod.optString("categoria").toLowerCase(Locale.ROOT);
                if (!filtro.isEmpty() && !nombre.contains(filtro) && !categoria.contains(filtro)) continue;
                resultado.add(new Publicacion(
                        pub.optString("id"), prod.optString("id"), prod.optString("nombre"),
                        prod.optString("categoria"), prod.optString("descripcion"),
                        neg.optString("id"), neg.optString("nombre"), neg.optString("descripcion"),
                        neg.optDouble("latitud"), neg.optDouble("longitud"), neg.optString("referencia"),
                        precio, pub.optInt("stock")));
            }
            callback.onExito(OrdenadorPublicaciones.ordenar(resultado, orden));
        } catch (Exception e) {
            callback.onError("No se pudo leer el catálogo: " + e.getMessage());
        }
    }

    @Override
    public void publicacionesDeProducto(String idProducto, Callback<List<Publicacion>> callback) {
        buscar("", 0, Double.MAX_VALUE, OrdenadorPublicaciones.MENOR_A_MAYOR,
                new Callback<List<Publicacion>>() {
                    @Override
                    public void onExito(List<Publicacion> todas) {
                        List<Publicacion> filtradas = new ArrayList<>();
                        for (Publicacion p : todas) {
                            if (p.getIdProducto().equals(idProducto)) filtradas.add(p);
                        }
                        callback.onExito(OrdenadorPublicaciones.ordenar(
                                filtradas, OrdenadorPublicaciones.MENOR_A_MAYOR));
                    }

                    @Override
                    public void onError(String mensaje) {
                        callback.onError(mensaje);
                    }
                });
    }

    @Override
    public List<ItemDeseo> leerListaDeseos() {
        List<ItemDeseo> items = new ArrayList<>();
        String raw = prefs().getString(DESEOS, "");
        if (raw.isEmpty()) return items;
        try {
            JSONArray array = new JSONArray(raw);
            for (int i = 0; i < array.length(); i++) {
                JSONObject o = array.optJSONObject(i);
                if (o == null) continue;
                items.add(new ItemDeseo(
                        o.optString("id_publicacion"), o.optString("nombre_producto"),
                        o.optString("nombre_negocio"), o.optDouble("precio"), o.optInt("cantidad", 1)));
            }
        } catch (JSONException ignorado) {
            return new ArrayList<>();
        }
        return items;
    }

    @Override
    public void guardarListaDeseos(List<ItemDeseo> items) {
        JSONArray array = new JSONArray();
        for (ItemDeseo item : items) {
            JSONObject o = new JSONObject();
            try {
                o.put("id_publicacion", item.getIdPublicacion());
                o.put("nombre_producto", item.getNombreProducto());
                o.put("nombre_negocio", item.getNombreNegocio());
                o.put("precio", item.getPrecio());
                o.put("cantidad", item.getCantidad());
                array.put(o);
            } catch (JSONException ignorado) {
                // Ítem inválido: se omite.
            }
        }
        prefs().edit().putString(DESEOS, array.toString()).apply();
    }
}
