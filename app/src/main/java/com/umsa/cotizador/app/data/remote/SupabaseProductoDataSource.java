package com.umsa.cotizador.app.data.remote;

import android.content.Context;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.ImagenProducto;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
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
import java.util.UUID;

/** Implementación PostgREST y Storage de ProductoDataSource. Todas las llamadas usan HTTPS. */
public final class SupabaseProductoDataSource implements ProductoDataSource {
    private static final String SELECT_PUBLICACION = "id_publicacion,id_negocio,id_producto,"
            + "precio,stock,estado,verificado,actualizado_en,negocios(nombre),"
            + "productos!inner(id_producto,id_categoria,nombre,descripcion,especificaciones,"
            + "caracteristicas,estado,creado_en,categorias(nombre),"
            + "imagenes_producto(id_imagen,id_producto,ruta_storage,orden))";
    private static final String PREFER_REPRESENTATION = "return=representation";
    private static final String SIN_BACKEND = "Supabase no está configurado en local.properties.";

    private final ClienteSupabase cliente;

    /** Crea el data source con el contexto de la aplicación. */
    public SupabaseProductoDataSource(Context context) {
        this.cliente = new ClienteSupabase(context.getApplicationContext());
    }

    /** Constructor para inyectar el cliente HTTP en pruebas de integración. */
    public SupabaseProductoDataSource(ClienteSupabase cliente) {
        this.cliente = cliente;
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

    @Override
    public void obtenerOCrearCategoria(String nombre, Callback<Categoria> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        final String limpio = nombre == null ? "" : nombre.trim();
        if (limpio.isEmpty()) {
            callback.onExito(new Categoria("", "", null));
            return;
        }
        Map<String, String> parametros = new HashMap<>();
        parametros.put("select", "id_categoria,nombre,descripcion");
        parametros.put("nombre", "ilike." + limpiarIlike(limpio));
        parametros.put("limit", "1");
        cliente.get("categorias", parametros, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    List<Categoria> encontradas = parsearCategorias(dato);
                    if (!encontradas.isEmpty()) {
                        callback.onExito(encontradas.get(0));
                        return;
                    }
                    crearCategoria(limpio, callback);
                } catch (JSONException e) {
                    callback.onError("Respuesta de categoría inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void listarPublicacionesDeNegocio(String idNegocio, Callback<List<Publicacion>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        Map<String, String> parametros = new HashMap<>();
        parametros.put("select", SELECT_PUBLICACION);
        parametros.put("id_negocio", "eq." + idNegocio);
        parametros.put("order", "actualizado_en.desc");
        parametros.put("limit", "200");
        cliente.get("publicaciones", parametros, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(parsearPublicaciones(dato));
                } catch (JSONException e) {
                    callback.onError("Respuesta de catálogo inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void crearPublicacion(String idNegocio, Publicacion publicacion,
                                 Callback<Publicacion> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONObject cuerpo = cuerpoRpc(publicacion);
            cuerpo.put("p_id_negocio", idNegocio);
            cliente.rpc("crear_producto_publicacion_mod03", cuerpo.toString(),
                    new Callback<String>() {
                        @Override
                        public void onExito(String dato) {
                            try {
                                JSONObject fila = primeraFila(dato, "la publicación creada");
                                String idProducto = fila.optString("id_producto", "");
                                String idPublicacion = fila.optString("id_publicacion", "");
                                Producto base = publicacion.getProducto();
                                Producto creado = new Producto(
                                        idProducto,
                                        base.getIdCategoria(),
                                        base.getNombreCategoria(),
                                        base.getNombre(),
                                        base.getDescripcion(),
                                        base.getEspecificaciones(),
                                        Producto.ESTADO_ACTIVO,
                                        base.getCreadoEn());
                                callback.onExito(new Publicacion(
                                        idPublicacion,
                                        idNegocio,
                                        publicacion.getNombreNegocio(),
                                        creado,
                                        publicacion.getPrecio(),
                                        publicacion.getStock(),
                                        publicacion.getEstado(),
                                        false,
                                        null,
                                        publicacion.getImagenes()));
                            } catch (JSONException e) {
                                callback.onError("Respuesta de creación inválida: " + e.getMessage());
                            }
                        }

                        @Override
                        public void onError(String mensaje) {
                            callback.onError(mensaje);
                        }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo preparar la publicación: " + e.getMessage());
        }
    }

    @Override
    public void actualizarPublicacion(Publicacion publicacion, Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONObject cuerpo = cuerpoRpc(publicacion);
            cuerpo.put("p_id_producto", publicacion.getProducto().getId());
            cuerpo.put("p_id_publicacion", publicacion.getId());
            cliente.rpc("actualizar_producto_publicacion_mod03", cuerpo.toString(),
                    new Callback<String>() {
                        @Override
                        public void onExito(String dato) {
                            callback.onExito(null);
                        }

                        @Override
                        public void onError(String mensaje) {
                            callback.onError(mensaje);
                        }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo actualizar la publicación: " + e.getMessage());
        }
    }

    @Override
    public void eliminarPublicacion(String idPublicacion, Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        cliente.delete("publicaciones", "id_publicacion", idPublicacion, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                callback.onExito(null);
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void subirImagen(String idUsuario, String idProducto, byte[] bytes, String mime,
                            int orden, Callback<ImagenProducto> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        final String extension = mime != null && mime.contains("png") ? ".png" : ".jpg";
        final String ruta = idUsuario + "/" + UUID.randomUUID().toString().replace("-", "")
                + extension;
        cliente.subirImagen(ruta, bytes, mime, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                vincularImagen(idProducto, ruta, orden, callback);
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void eliminarImagenesProducto(String idProducto, Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        Map<String, String> filtros = new HashMap<>();
        filtros.put("id_producto", "eq." + idProducto);
        cliente.delete("imagenes_producto", filtros, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                callback.onExito(null);
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    /** Inserta una nueva categoría en public.categorias. */
    private void crearCategoria(String nombre, Callback<Categoria> callback) {
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("nombre", nombre);
            cliente.post("categorias", null, cuerpo.toString(), PREFER_REPRESENTATION,
                    new Callback<String>() {
                        @Override
                        public void onExito(String dato) {
                            try {
                                JSONObject fila = primeraFila(dato, "la categoría creada");
                                callback.onExito(new Categoria(
                                        fila.optString("id_categoria", ""),
                                        fila.optString("nombre", nombre),
                                        fila.optString("descripcion", "")));
                            } catch (JSONException e) {
                                callback.onError("Respuesta de categoría inválida: " + e.getMessage());
                            }
                        }

                        @Override
                        public void onError(String mensaje) {
                            callback.onError(mensaje);
                        }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo crear la categoría: " + e.getMessage());
        }
    }

    /** Registra la ruta subida en public.imagenes_producto. */
    private void vincularImagen(String idProducto, String ruta, int orden,
                                Callback<ImagenProducto> callback) {
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_producto", idProducto);
            cuerpo.put("ruta_storage", ruta);
            cuerpo.put("orden", Math.max(0, orden));
            cliente.post("imagenes_producto", null, cuerpo.toString(), PREFER_REPRESENTATION,
                    new Callback<String>() {
                        @Override
                        public void onExito(String dato) {
                            try {
                                JSONObject fila = primeraFila(dato, "la imagen registrada");
                                callback.onExito(parsearImagen(fila, idProducto));
                            } catch (JSONException e) {
                                callback.onError("Respuesta de imagen inválida: " + e.getMessage());
                            }
                        }

                        @Override
                        public void onError(String mensaje) {
                            callback.onError(mensaje);
                        }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo registrar la imagen: " + e.getMessage());
        }
    }

    /** Arma el payload JSON común para los RPCs de creación y actualización. */
    private JSONObject cuerpoRpc(Publicacion publicacion) throws JSONException {
        Producto producto = publicacion.getProducto();
        JSONObject cuerpo = new JSONObject();
        String idCategoria = producto.getIdCategoria();
        if (idCategoria != null && !idCategoria.trim().isEmpty()) {
            cuerpo.put("p_id_categoria", idCategoria);
        } else {
            cuerpo.put("p_id_categoria", JSONObject.NULL);
        }
        cuerpo.put("p_nombre", producto.getNombre());
        cuerpo.put("p_descripcion", producto.getDescripcion() == null ? "" : producto.getDescripcion());
        cuerpo.put("p_especificaciones", Caracteristicas.desdeTexto(producto.getEspecificaciones()));
        cuerpo.put("p_precio", publicacion.getPrecio());
        cuerpo.put("p_stock", Math.max(0, publicacion.getStock()));
        cuerpo.put("p_estado", publicacion.getEstado());
        return cuerpo;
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

    /** Convierte la respuesta JSON de publicaciones en POJOs. */
    private List<Publicacion> parsearPublicaciones(String dato) throws JSONException {
        List<Publicacion> lista = new ArrayList<>();
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        for (int i = 0; i < filas.length(); i++) {
            Publicacion publicacion = parsearPublicacion(filas.optJSONObject(i));
            if (publicacion != null) {
                lista.add(publicacion);
            }
        }
        return lista;
    }

    /** Parsea una fila anidada de publicaciones, producto, categoría e imágenes. */
    private Publicacion parsearPublicacion(JSONObject fila) {
        if (fila == null) {
            return null;
        }
        JSONObject productoJson = fila.optJSONObject("productos");
        if (productoJson == null) {
            return null;
        }
        JSONObject negocioJson = fila.optJSONObject("negocios");
        JSONObject categoriaJson = productoJson.optJSONObject("categorias");
        JSONObject especsJson = productoJson.optJSONObject("especificaciones");
        if (especsJson == null || especsJson.length() == 0) {
            especsJson = productoJson.optJSONObject("caracteristicas");
        }
        String idProducto = productoJson.optString("id_producto", fila.optString("id_producto", ""));
        Producto producto = new Producto(
                idProducto,
                productoJson.isNull("id_categoria") ? "" : productoJson.optString("id_categoria", ""),
                categoriaJson == null ? "" : categoriaJson.optString("nombre", ""),
                productoJson.optString("nombre", ""),
                productoJson.optString("descripcion", ""),
                Caracteristicas.aTexto(especsJson),
                normalizarEstadoProducto(productoJson.optString("estado", Producto.ESTADO_ACTIVO)),
                productoJson.optString("creado_en", ""));
        List<ImagenProducto> imagenes = parsearImagenes(
                productoJson.optJSONArray("imagenes_producto"), idProducto);
        return new Publicacion(
                fila.optString("id_publicacion", ""),
                fila.optString("id_negocio", ""),
                negocioJson == null ? "" : negocioJson.optString("nombre", ""),
                producto,
                decimal(fila.optString("precio", "0")),
                fila.optInt("stock", 0),
                normalizarEstadoPublicacion(fila.optString("estado", Publicacion.ESTADO_ACTIVA)),
                fila.optBoolean("verificado", false),
                fila.optString("actualizado_en", ""),
                imagenes);
    }

    /** Ordena y convierte las imágenes de un producto. */
    private List<ImagenProducto> parsearImagenes(JSONArray filas, String idProducto) {
        List<ImagenProducto> imagenes = new ArrayList<>();
        if (filas == null) {
            return imagenes;
        }
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.optJSONObject(i);
            if (fila != null) {
                imagenes.add(parsearImagen(fila, idProducto));
            }
        }
        imagenes.sort(Comparator.comparingInt(ImagenProducto::getOrden));
        return imagenes;
    }

    /** Parsea un registro de public.imagenes_producto. */
    private ImagenProducto parsearImagen(JSONObject fila, String idProductoDefecto) {
        return new ImagenProducto(
                fila.optString("id_imagen", ""),
                fila.optString("id_producto", idProductoDefecto),
                fila.optString("ruta_storage", ""),
                fila.optInt("orden", 0));
    }

    /** Devuelve la primera fila de una respuesta PostgREST `return=representation`. */
    private JSONObject primeraFila(String dato, String contexto) throws JSONException {
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        JSONObject fila = filas.optJSONObject(0);
        if (fila == null) {
            throw new JSONException("Supabase no devolvió " + contexto);
        }
        return fila;
    }

    /** Convierte valores numéricos de PostgREST a BigDecimal de forma segura. */
    private BigDecimal decimal(String valor) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    /** Limpia caracteres especiales antes de usar un filtro `ilike` en PostgREST. */
    private String limpiarIlike(String texto) {
        return texto.replaceAll("[*,()%_\\\\]", " ").replaceAll("\\s+", " ").trim();
    }

    /** Mapea estados legados de producto a los nombres del dominio. */
    private String normalizarEstadoProducto(String estado) {
        if ("INACTIVO".equals(estado)) {
            return Producto.ESTADO_INACTIVO;
        }
        if ("ACTIVO".equals(estado) || estado == null || estado.isEmpty()) {
            return Producto.ESTADO_ACTIVO;
        }
        return estado;
    }

    /** Mapea estados legados de publicación a Activa/Suspendida/Agotada. */
    private String normalizarEstadoPublicacion(String estado) {
        if ("INACTIVO".equals(estado)) {
            return Publicacion.ESTADO_SUSPENDIDA;
        }
        if ("ACTIVO".equals(estado) || estado == null || estado.isEmpty()) {
            return Publicacion.ESTADO_ACTIVA;
        }
        return estado;
    }
}
