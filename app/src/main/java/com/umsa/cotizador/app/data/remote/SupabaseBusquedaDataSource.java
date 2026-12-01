package com.umsa.cotizador.app.data.remote;

import android.content.Context;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ImagenProducto;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.util.Caracteristicas;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import okhttp3.HttpUrl;

/** Implementación PostgREST de BusquedaDataSource (HTTPS, lectura pública con RLS). */
public final class SupabaseBusquedaDataSource implements BusquedaDataSource {
    private static final String SELECT = "id_publicacion,id_negocio,id_producto,precio,stock,"
            + "estado,verificado,actualizado_en,"
            + "negocios!inner(id_negocio,id_usuario,nombre,descripcion,latitud,longitud,"
            + "direccion,referencia,estado,creado_en),"
            + "productos!inner(id_producto,id_categoria,nombre,descripcion,especificaciones,"
            + "caracteristicas,estado,creado_en,categorias(nombre),"
            + "imagenes_producto(id_imagen,id_producto,ruta_storage,orden))";
    private static final String SIN_BACKEND = "Supabase no está configurado en local.properties.";
    private static final int MAX_FILTRO_LEN = 80;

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
                .addQueryParameter("select", SELECT)
                .addQueryParameter("estado", "in.(Activa,ACTIVO)")
                .addQueryParameter("negocios.estado", "in.(Activo,APROBADO)")
                .addQueryParameter("productos.estado", "in.(Activo,ACTIVO)")
                .addQueryParameter("stock", "gt.0")
                .addQueryParameter("order", "precio." + filtro.getOrden())
                .addQueryParameter("limit", String.valueOf(filtro.getLimite()))
                .addQueryParameter("offset", String.valueOf(filtro.getDesplazamiento()));

        String textoLimpio = limpiarFiltro(filtro.getTexto());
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
                    callback.onExito(parsearResultados(dato));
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

    /** Convierte la respuesta JSON de PostgREST en resultados de búsqueda. */
    private List<ResultadoBusqueda> parsearResultados(String dato) throws JSONException {
        List<ResultadoBusqueda> lista = new ArrayList<>();
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        for (int i = 0; i < filas.length(); i++) {
            ResultadoBusqueda item = parsearFila(filas.optJSONObject(i));
            if (item != null) {
                lista.add(item);
            }
        }
        return lista;
    }

    /** Parsea una fila anidada de publicación, producto y negocio. */
    private ResultadoBusqueda parsearFila(JSONObject fila) {
        if (fila == null) {
            return null;
        }
        JSONObject negocioJson = fila.optJSONObject("negocios");
        JSONObject productoJson = fila.optJSONObject("productos");
        if (negocioJson == null || productoJson == null) {
            return null;
        }
        Negocio negocio = parsearNegocio(negocioJson);
        Producto producto = parsearProducto(productoJson, fila.optString("id_producto", ""));
        List<ImagenProducto> imagenes = parsearImagenes(
                productoJson.optJSONArray("imagenes_producto"), producto.getId());
        Publicacion publicacion = new Publicacion(
                fila.optString("id_publicacion", ""),
                negocio.getId(),
                negocio.getNombre(),
                producto,
                decimal(fila.optString("precio", "0")),
                fila.optInt("stock", 0),
                normalizarEstadoPublicacion(fila.optString("estado", Publicacion.ESTADO_ACTIVA)),
                fila.optBoolean("verificado", false),
                fila.optString("actualizado_en", ""),
                imagenes);
        return new ResultadoBusqueda(publicacion, negocio, false);
    }

    /** Construye el POJO Negocio a partir de la relación anidada. */
    private Negocio parsearNegocio(JSONObject json) {
        String direccion = json.optString("direccion", "");
        if (direccion.isEmpty()) {
            direccion = json.optString("referencia", "");
        }
        return new Negocio(
                json.optString("id_negocio", ""),
                json.optString("id_usuario", ""),
                json.optString("nombre", ""),
                json.optString("descripcion", ""),
                decimal(json.optString("latitud", "0")),
                decimal(json.optString("longitud", "0")),
                direccion,
                normalizarEstadoNegocio(json.optString("estado", Negocio.ESTADO_ACTIVO)),
                json.optString("creado_en", ""));
    }

    /** Construye el POJO Producto leyendo especificaciones o caracteristicas legadas. */
    private Producto parsearProducto(JSONObject json, String idDefecto) {
        JSONObject categoriaJson = json.optJSONObject("categorias");
        JSONObject especsJson = json.optJSONObject("especificaciones");
        if (especsJson == null || especsJson.length() == 0) {
            especsJson = json.optJSONObject("caracteristicas");
        }
        String idProducto = json.optString("id_producto", idDefecto);
        return new Producto(
                idProducto,
                json.isNull("id_categoria") ? "" : json.optString("id_categoria", ""),
                categoriaJson == null ? "" : categoriaJson.optString("nombre", ""),
                json.optString("nombre", ""),
                json.optString("descripcion", ""),
                Caracteristicas.aTexto(especsJson),
                Producto.ESTADO_ACTIVO,
                json.optString("creado_en", ""));
    }

    /** Ordena y convierte las imágenes asociadas al producto. */
    private List<ImagenProducto> parsearImagenes(JSONArray filas, String idProducto) {
        List<ImagenProducto> lista = new ArrayList<>();
        if (filas == null) {
            return lista;
        }
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.optJSONObject(i);
            if (fila == null) {
                continue;
            }
            lista.add(new ImagenProducto(
                    fila.optString("id_imagen", ""),
                    fila.optString("id_producto", idProducto),
                    fila.optString("ruta_storage", ""),
                    fila.optInt("orden", 0)));
        }
        lista.sort(Comparator.comparingInt(ImagenProducto::getOrden));
        return lista;
    }

    /** Limpia caracteres que alteran los operadores de PostgREST en ilike. */
    private String limpiarFiltro(String texto) {
        if (texto == null) {
            return "";
        }
        String limpio = texto.trim()
                .replaceAll("[*,()%_\\\\]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return limpio.length() > MAX_FILTRO_LEN ? limpio.substring(0, MAX_FILTRO_LEN) : limpio;
    }

    /** Convierte valores numéricos de PostgREST a BigDecimal de forma segura. */
    private BigDecimal decimal(String valor) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    /** Mapea estados legados de publicación a los valores del dominio. */
    private String normalizarEstadoPublicacion(String estado) {
        if ("INACTIVO".equals(estado)) {
            return Publicacion.ESTADO_SUSPENDIDA;
        }
        if ("ACTIVO".equals(estado) || estado == null || estado.isEmpty()) {
            return Publicacion.ESTADO_ACTIVA;
        }
        return estado;
    }

    /** Mapea estados legados de negocio a los valores del dominio. */
    private String normalizarEstadoNegocio(String estado) {
        if ("APROBADO".equals(estado) || estado == null || estado.isEmpty()) {
            return Negocio.ESTADO_ACTIVO;
        }
        return estado;
    }
}
