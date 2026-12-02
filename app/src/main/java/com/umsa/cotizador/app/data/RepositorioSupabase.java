package com.umsa.cotizador.app.data;

import android.content.Context;

import com.umsa.cotizador.app.model.ItemDeseo;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.util.OrdenadorPublicaciones;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.HttpUrl;

/**
 * Repositorio real: PostgREST de Supabase con RLS.
 * Usa solo URL + publishable key; el JWT de Auth0 viaja como Bearer cuando hay sesión.
 */
public final class RepositorioSupabase implements RepositorioCatalogo {
    public static final int LIMITE_PAGINA = 20;

    public static final String SELECT = "id_publicacion,id_producto,precio,stock,estado,verificado,"
            + "negocios!inner(id_negocio,id_usuario,nombre,descripcion,latitud,longitud,referencia,estado),"
            + "productos!inner(id_producto,nombre,descripcion,caracteristicas,"
            + "categorias(nombre),imagenes_producto(ruta_storage,orden),calificaciones(puntaje))";

    private final Context contexto;
    private final RepositorioLocal listaLocal;
    private final ClienteSupabase cliente;

    public RepositorioSupabase(Context context) {
        this.contexto = context.getApplicationContext();
        this.listaLocal = new RepositorioLocal(contexto);
        this.cliente = new ClienteSupabase(contexto);
    }

    @Override
    public void buscar(String texto, double minimo, double maximo, String orden,
                       Callback<List<Publicacion>> callback) {
        buscar(texto, minimo, maximo, orden, LIMITE_PAGINA, 0, callback);
    }

    @Override
    public void buscar(String texto, double minimo, double maximo, String orden,
                       int limite, int desplazamiento, Callback<List<Publicacion>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError("Supabase no configurado");
            return;
        }
        HttpUrl.Builder url = baseQuery()
                .addQueryParameter("estado", "in.(ACTIVO,Activa)")
                .addQueryParameter("negocios.estado", "in.(APROBADO,Activo)")
                .addQueryParameter("stock", "gt.0")
                .addQueryParameter("precio", "gte." + numero(minimo))
                .addQueryParameter("order", "precio."
                        + (OrdenadorPublicaciones.MAYOR_A_MENOR.equals(orden) ? "desc" : "asc"))
                .addQueryParameter("limit", String.valueOf(Math.max(1, limite)))
                .addQueryParameter("offset", String.valueOf(Math.max(0, desplazamiento)));
        if (maximo > 0 && maximo < Double.MAX_VALUE) {
            url.addQueryParameter("precio", "lte." + numero(maximo));
        }
        String filtro = limpiarFiltro(texto);
        if (!filtro.isEmpty()) {
            url.addQueryParameter("productos.nombre", "ilike.*" + filtro + "*");
        }
        ejecutar(url.build(), orden, callback);
    }

    @Override
    public void publicacionesDeProducto(String idProducto, Callback<List<Publicacion>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError("Supabase no configurado");
            return;
        }
        if (idProducto == null || idProducto.trim().isEmpty()) {
            callback.onExito(new ArrayList<>());
            return;
        }
        HttpUrl url = baseQuery()
                .addQueryParameter("id_producto", "eq." + idProducto)
                .addQueryParameter("estado", "in.(ACTIVO,Activa)")
                .addQueryParameter("negocios.estado", "in.(APROBADO,Activo)")
                .addQueryParameter("stock", "gt.0")
                .addQueryParameter("order", "precio.asc")
                .addQueryParameter("limit", "100")
                .build();
        ejecutar(url, OrdenadorPublicaciones.MENOR_A_MAYOR, callback);
    }

    private HttpUrl.Builder baseQuery() {
        return cliente.restUrl("publicaciones", null).newBuilder()
                .addQueryParameter("select", SELECT);
    }

    private void ejecutar(HttpUrl url, String orden, Callback<List<Publicacion>> callback) {
        cliente.get(url, new Callback<String>() {
            @Override
            public void onExito(String cuerpo) {
                try {
                    List<Publicacion> lista = ParserPublicacion.lista(cuerpo);
                    callback.onExito(OrdenadorPublicaciones.ordenar(lista, orden));
                } catch (JSONException e) {
                    callback.onError("No se pudo leer el catálogo: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    private static String numero(double valor) {
        return String.format(Locale.US, "%.2f", valor);
    }

    /** PostgREST usa * como comodín en ilike; se eliminan caracteres que rompen el filtro. */
    static String limpiarFiltro(String texto) {
        if (texto == null) return "";
        String limpio = texto.trim().replaceAll("[*,()%_\\\\]", " ").replaceAll("\\s+", " ").trim();
        return limpio.length() > 80 ? limpio.substring(0, 80) : limpio;
    }

    // ------------------------------------------------------------------
    // Lista de deseos: local para invitados, sincronizada para autenticados
    // ------------------------------------------------------------------
    @Override
    public List<ItemDeseo> leerListaDeseos() {
        return listaLocal.leerListaDeseos();
    }

    @Override
    public void guardarListaDeseos(List<ItemDeseo> items) {
        listaLocal.guardarListaDeseos(items);
    }

    @Override
    public void cargarListaDeseos(Callback<List<ItemDeseo>> callback) {
        List<ItemDeseo> locales = listaLocal.leerListaDeseos();
        String idUsuario = SesionManager.getIdUsuario(contexto);
        if (!SesionManager.hayJwt(contexto) || idUsuario.isEmpty()) {
            callback.onExito(locales);
            return;
        }
        Map<String, String> q = new HashMap<>();
        q.put("select", "id_lista,lista_deseo_items(cantidad,"
                + "publicaciones(id_publicacion,precio,productos(nombre),negocios(nombre)))");
        q.put("id_usuario", "eq." + idUsuario);
        q.put("limit", "1");
        cliente.get("lista_deseos", q, new Callback<String>() {
            @Override
            public void onExito(String cuerpo) {
                List<ItemDeseo> remotos = parsearDeseos(cuerpo);
                List<ItemDeseo> fusion = fusionar(remotos, locales);
                listaLocal.guardarListaDeseos(fusion);
                if (fusion.size() > remotos.size()) {
                    // Los ítems guardados como invitado se suben al iniciar sesión.
                    guardarListaDeseos(fusion, new Callback<Void>() {
                        @Override public void onExito(Void dato) { }
                        @Override public void onError(String mensaje) { }
                    });
                }
                callback.onExito(fusion);
            }

            @Override
            public void onError(String mensaje) {
                // La lista local sigue disponible aunque falle la red.
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void guardarListaDeseos(List<ItemDeseo> items, Callback<Void> callback) {
        listaLocal.guardarListaDeseos(items);
        String idUsuario = SesionManager.getIdUsuario(contexto);
        if (!SesionManager.hayJwt(contexto) || idUsuario.isEmpty()) {
            callback.onExito(null);
            return;
        }
        try {
            JSONArray array = new JSONArray();
            for (ItemDeseo item : items) {
                JSONObject o = new JSONObject();
                o.put("id_publicacion", item.getIdPublicacion());
                o.put("cantidad", Math.max(1, Math.min(99, item.getCantidad())));
                array.put(o);
            }
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("p_items", array);
            cliente.rpc("reemplazar_lista_deseos", cuerpo.toString(), new Callback<String>() {
                @Override public void onExito(String dato) { callback.onExito(null); }
                @Override public void onError(String mensaje) { callback.onError(mensaje); }
            });
        } catch (JSONException e) {
            callback.onError("No se pudo preparar la lista de deseos: " + e.getMessage());
        }
    }

    private static List<ItemDeseo> parsearDeseos(String cuerpo) {
        List<ItemDeseo> items = new ArrayList<>();
        try {
            JSONArray filas = new JSONArray(cuerpo == null ? "[]" : cuerpo);
            if (filas.length() == 0) return items;
            JSONObject lista = filas.optJSONObject(0);
            if (lista == null) return items;
            JSONArray filaItems = lista.optJSONArray("lista_deseo_items");
            if (filaItems == null) return items;
            for (int i = 0; i < filaItems.length(); i++) {
                JSONObject fila = filaItems.optJSONObject(i);
                if (fila == null) continue;
                JSONObject publicacion = fila.optJSONObject("publicaciones");
                if (publicacion == null) continue;
                JSONObject producto = publicacion.optJSONObject("productos");
                JSONObject negocio = publicacion.optJSONObject("negocios");
                items.add(new ItemDeseo(
                        publicacion.optString("id_publicacion"),
                        producto == null ? "" : producto.optString("nombre"),
                        negocio == null ? "" : negocio.optString("nombre"),
                        publicacion.optDouble("precio", 0),
                        fila.optInt("cantidad", 1)));
            }
        } catch (JSONException ignorado) {
            // Se devuelve lo que se haya podido leer.
        }
        return items;
    }

    private static List<ItemDeseo> fusionar(List<ItemDeseo> remotos, List<ItemDeseo> locales) {
        Map<String, ItemDeseo> porId = new LinkedHashMap<>();
        for (ItemDeseo item : remotos) porId.put(item.getIdPublicacion(), item);
        for (ItemDeseo item : locales) {
            if (!porId.containsKey(item.getIdPublicacion())) {
                porId.put(item.getIdPublicacion(), item);
            }
        }
        return new ArrayList<>(porId.values());
    }
}
