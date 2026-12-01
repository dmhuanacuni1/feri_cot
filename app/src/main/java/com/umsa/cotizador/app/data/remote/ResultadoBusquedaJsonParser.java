package com.umsa.cotizador.app.data.remote;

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
import java.util.List;

/**
 * Parser compartido de respuestas PostgREST de publicaciones con negocio,
 * producto, categoría e imágenes para búsqueda y comparación.
 */
final class ResultadoBusquedaJsonParser {
    static final String SELECT_PUBLICACION = "id_publicacion,id_negocio,id_producto,precio,stock,"
            + "estado,verificado,actualizado_en,"
            + "negocios!inner(id_negocio,id_usuario,nombre,descripcion,latitud,longitud,"
            + "direccion,referencia,estado,creado_en),"
            + "productos!inner(id_producto,id_categoria,nombre,descripcion,especificaciones,"
            + "caracteristicas,estado,creado_en,categorias(nombre),"
            + "imagenes_producto(id_imagen,id_producto,ruta_storage,orden))";
    private static final int MAX_FILTRO_LEN = 80;

    private ResultadoBusquedaJsonParser() {
        // Utilitario de paquete.
    }

    /** Convierte un arreglo JSON de PostgREST en lista de ResultadoBusqueda. */
    static List<ResultadoBusqueda> parsearLista(String dato) throws JSONException {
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

    /** Limpia caracteres que rompen los filtros ilike de PostgREST. */
    static String limpiarFiltro(String texto) {
        if (texto == null) {
            return "";
        }
        String limpio = texto.trim()
                .replaceAll("[*,()%_\\\\]", " ")
                .replaceAll("\\s+", " ")
                .trim();
        return limpio.length() > MAX_FILTRO_LEN ? limpio.substring(0, MAX_FILTRO_LEN) : limpio;
    }

    private static ResultadoBusqueda parsearFila(JSONObject fila) {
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

    private static Negocio parsearNegocio(JSONObject json) {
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

    private static Producto parsearProducto(JSONObject json, String idDefecto) {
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

    private static List<ImagenProducto> parsearImagenes(JSONArray filas, String idProducto) {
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

    private static BigDecimal decimal(String valor) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private static String normalizarEstadoPublicacion(String estado) {
        if ("INACTIVO".equals(estado)) {
            return Publicacion.ESTADO_SUSPENDIDA;
        }
        if ("ACTIVO".equals(estado) || estado == null || estado.isEmpty()) {
            return Publicacion.ESTADO_ACTIVA;
        }
        return estado;
    }

    private static String normalizarEstadoNegocio(String estado) {
        if ("APROBADO".equals(estado) || estado == null || estado.isEmpty()) {
            return Negocio.ESTADO_ACTIVO;
        }
        return estado;
    }
}
