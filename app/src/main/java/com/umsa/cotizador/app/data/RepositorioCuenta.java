package com.umsa.cotizador.app.data;

import android.content.Context;

import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.model.Categoria;
import com.umsa.cotizador.app.model.Comentario;
import com.umsa.cotizador.app.model.Negocio;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.model.Reporte;
import com.umsa.cotizador.app.model.Usuario;
import com.umsa.cotizador.app.util.Caracteristicas;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Operaciones de cuenta contra Supabase: sincroniza la fila de public.usuarios
 * con el sub de Auth0 y expone el CRUD que usan vendedor, comprador y admin.
 * Todas las escrituras exigen un ID token vigente; RLS decide qué se permite.
 */
public final class RepositorioCuenta {
    private final Context contexto;
    private final ClienteSupabase cliente;

    public RepositorioCuenta(Context context) {
        this.contexto = context.getApplicationContext();
        this.cliente = new ClienteSupabase(contexto);
    }

    /** Resultado de crear un producto + su publicación en una sola llamada. */
    public static final class Creada {
        private final String idProducto;
        private final String idPublicacion;

        Creada(String idProducto, String idPublicacion) {
            this.idProducto = idProducto;
            this.idPublicacion = idPublicacion;
        }

        public String getIdProducto() { return idProducto; }
        public String getIdPublicacion() { return idPublicacion; }
    }

    // ------------------------------------------------------------------
    // Sesión y rol efectivo
    // ------------------------------------------------------------------
    private boolean exigirSesion(Callback<?> callback) {
        if (!SesionManager.hayJwt(contexto)) {
            callback.onError("Inicia sesión con Auth0 para continuar.");
            return false;
        }
        return true;
    }

    private String idUsuario() {
        return SesionManager.getIdUsuario(contexto);
    }

    /**
     * Crea o actualiza public.usuarios usando el sub de Auth0 y devuelve el rol
     * guardado en la base (puede ser Administrador, Vendedor o Comprador).
     */
    public void sincronizarUsuario(Callback<Usuario> callback) {
        if (!exigirSesion(callback)) return;
        String sub = SesionManager.getSub(contexto);
        if (sub.isEmpty()) {
            callback.onError("La sesión de Auth0 no tiene identificador (sub).");
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("auth0_sub", sub);
            String correo = SesionManager.getEmail(contexto);
            if (!correo.isEmpty()) cuerpo.put("correo", correo);
            Map<String, String> params = new HashMap<>();
            params.put("on_conflict", "auth0_sub");
            cliente.post("usuarios", params, cuerpo.toString(),
                    "resolution=merge-duplicates,return=representation", new Callback<String>() {
                        @Override
                        public void onExito(String dato) {
                            JSONObject fila = primerObjeto(dato);
                            if (fila == null) {
                                callback.onError("Supabase no devolvió el perfil del usuario.");
                                return;
                            }
                            Usuario usuario = new Usuario(
                                    fila.optString("id_usuario"),
                                    fila.optString("auth0_sub", sub),
                                    fila.optString("correo", correo),
                                    fila.optString("id_rol", "Comprador"));
                            SesionManager.actualizarPerfil(contexto, usuario.getId(), usuario.getRol());
                            callback.onExito(usuario);
                        }

                        @Override
                        public void onError(String mensaje) {
                            callback.onError(mensaje);
                        }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo preparar el perfil: " + e.getMessage());
        }
    }

    /** El comprador puede autoasignarse Vendedor; un admin nunca se degrada aquí. */
    public void activarVendedor(Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        if ("Administrador".equals(SesionManager.getRol(contexto))) {
            callback.onExito(null);
            return;
        }
        String id = idUsuario();
        if (id.isEmpty()) {
            callback.onError("Primero sincroniza tu cuenta; vuelve a iniciar sesión.");
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_rol", "Vendedor");
            cliente.patch("usuarios", "id_usuario", id, cuerpo.toString(), new Callback<String>() {
                @Override
                public void onExito(String dato) {
                    SesionManager.actualizarPerfil(contexto, id, "Vendedor");
                    callback.onExito(null);
                }

                @Override
                public void onError(String mensaje) {
                    callback.onError(mensaje);
                }
            });
        } catch (JSONException e) {
            callback.onError("No se pudo cambiar el rol: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Negocios
    // ------------------------------------------------------------------
    public void miNegocio(Callback<Negocio> callback) {
        if (!exigirSesion(callback)) return;
        String id = idUsuario();
        if (id.isEmpty()) {
            callback.onError("Primero sincroniza tu cuenta; vuelve a iniciar sesión.");
            return;
        }
        Map<String, String> q = new HashMap<>();
        q.put("select", "id_negocio,id_usuario,nombre,descripcion,latitud,longitud,"
                + "referencia,estado,creado_en");
        q.put("id_usuario", "eq." + id);
        q.put("order", "creado_en.asc");
        q.put("limit", "1");
        cliente.get("negocios", q, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                JSONObject fila = primerObjeto(dato);
                callback.onExito(fila == null ? null : parseNegocio(fila));
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    public void crearNegocio(String nombre, String descripcion, double latitud, double longitud,
                             String referencia, Callback<Negocio> callback) {
        if (!exigirSesion(callback)) return;
        String id = idUsuario();
        if (id.isEmpty()) {
            callback.onError("Primero sincroniza tu cuenta; vuelve a iniciar sesión.");
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_usuario", id);
            cuerpo.put("nombre", nombre);
            cuerpo.put("descripcion", descripcion == null ? "" : descripcion);
            cuerpo.put("latitud", latitud);
            cuerpo.put("longitud", longitud);
            cuerpo.put("referencia", referencia == null ? "" : referencia);
            cliente.post("negocios", null, cuerpo.toString(), "return=representation",
                    new Callback<String>() {
                        @Override
                        public void onExito(String dato) {
                            JSONObject fila = primerObjeto(dato);
                            callback.onExito(fila == null ? null : parseNegocio(fila));
                        }

                        @Override
                        public void onError(String mensaje) {
                            callback.onError(mensaje);
                        }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo preparar el negocio: " + e.getMessage());
        }
    }

    public void actualizarNegocio(String idNegocio, String nombre, String descripcion,
                                  double latitud, double longitud, String referencia,
                                  Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("nombre", nombre);
            cuerpo.put("descripcion", descripcion == null ? "" : descripcion);
            cuerpo.put("latitud", latitud);
            cuerpo.put("longitud", longitud);
            cuerpo.put("referencia", referencia == null ? "" : referencia);
            cliente.patch("negocios", "id_negocio", idNegocio, cuerpo.toString(),
                    new Callback<String>() {
                        @Override public void onExito(String dato) { callback.onExito(null); }
                        @Override public void onError(String mensaje) { callback.onError(mensaje); }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo actualizar el negocio: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Publicaciones del vendedor
    // ------------------------------------------------------------------
    public void misPublicaciones(Callback<List<Publicacion>> callback) {
        if (!exigirSesion(callback)) return;
        String id = idUsuario();
        if (id.isEmpty()) {
            callback.onError("Primero sincroniza tu cuenta; vuelve a iniciar sesión.");
            return;
        }
        Map<String, String> q = new HashMap<>();
        q.put("select", RepositorioSupabase.SELECT);
        q.put("negocios.id_usuario", "eq." + id);
        q.put("order", "actualizado_en.desc");
        q.put("limit", "200");
        cliente.get("publicaciones", q, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(ParserPublicacion.lista(dato));
                } catch (JSONException e) {
                    callback.onError("No se pudieron leer tus publicaciones: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    public void crearPublicacion(String idNegocio, String idCategoria, String nombre,
                                 String descripcion, String caracteristicas,
                                 double precio, int stock, Callback<Creada> callback) {
        if (!exigirSesion(callback)) return;
        try {
            JSONObject cuerpo = cuerpoProducto(idCategoria, nombre, descripcion,
                    caracteristicas, precio, stock);
            cuerpo.put("p_id_negocio", idNegocio);
            cliente.rpc("crear_producto_publicacion", cuerpo.toString(), new Callback<String>() {
                @Override
                public void onExito(String dato) {
                    JSONObject fila = primerObjeto(dato);
                    if (fila == null) {
                        callback.onError("Supabase no devolvió la publicación creada.");
                        return;
                    }
                    callback.onExito(new Creada(
                            fila.optString("id_producto"), fila.optString("id_publicacion")));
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

    public void actualizarPublicacion(String idProducto, String idPublicacion, String idCategoria,
                                      String nombre, String descripcion,
                                      String caracteristicas, double precio, int stock,
                                      Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        try {
            JSONObject cuerpo = cuerpoProducto(idCategoria, nombre, descripcion,
                    caracteristicas, precio, stock);
            cuerpo.put("p_id_producto", idProducto);
            cuerpo.put("p_id_publicacion", idPublicacion);
            cliente.rpc("actualizar_producto_publicacion", cuerpo.toString(),
                    new Callback<String>() {
                        @Override public void onExito(String dato) { callback.onExito(null); }
                        @Override public void onError(String mensaje) { callback.onError(mensaje); }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo actualizar la publicación: " + e.getMessage());
        }
    }

    /** Borra las fotos vinculadas a un producto para reemplazarlas por las nuevas. */
    public void eliminarFotos(String idProducto, Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        Map<String, String> filtros = new HashMap<>();
        filtros.put("id_producto", "eq." + idProducto);
        cliente.delete("imagenes_producto", filtros, new Callback<String>() {
            @Override public void onExito(String dato) { callback.onExito(null); }
            @Override public void onError(String mensaje) { callback.onError(mensaje); }
        });
    }

    public void eliminarPublicacion(String idPublicacion, Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        cliente.delete("publicaciones", "id_publicacion", idPublicacion, new Callback<String>() {
            @Override public void onExito(String dato) { callback.onExito(null); }
            @Override public void onError(String mensaje) { callback.onError(mensaje); }
        });
    }

    private static JSONObject cuerpoProducto(String idCategoria, String nombre, String descripcion,
                                             String caracteristicas, double precio, int stock)
            throws JSONException {
        JSONObject cuerpo = new JSONObject();
        cuerpo.put("p_nombre", nombre);
        cuerpo.put("p_descripcion", descripcion == null ? "" : descripcion);
        cuerpo.put("p_caracteristicas", Caracteristicas.desdeTexto(caracteristicas));
        cuerpo.put("p_precio", precio);
        cuerpo.put("p_stock", Math.max(0, stock));
        if (idCategoria != null && !idCategoria.trim().isEmpty()) {
            cuerpo.put("p_id_categoria", idCategoria);
        } else {
            cuerpo.put("p_id_categoria", JSONObject.NULL);
        }
        return cuerpo;
    }

    /** Sube una foto al bucket público `productos` y la vincula al producto. */
    public void subirFoto(String idProducto, byte[] bytes, String mime, int orden,
                          Callback<String> callback) {
        if (!exigirSesion(callback)) return;
        if (bytes == null || bytes.length == 0) {
            callback.onError("La imagen está vacía.");
            return;
        }
        if (bytes.length > 5 * 1024 * 1024) {
            callback.onError("La imagen supera los 5 MB permitidos.");
            return;
        }
        final String id = idUsuario();
        if (id.isEmpty()) {
            callback.onError("Primero sincroniza tu cuenta; vuelve a iniciar sesión.");
            return;
        }
        final String extension = mime != null && mime.contains("png") ? ".png" : ".jpg";
        final String ruta = id + "/" + UUID.randomUUID().toString().replace("-", "") + extension;
        cliente.subirImagen(ruta, bytes, mime, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    JSONObject cuerpo = new JSONObject();
                    cuerpo.put("id_producto", idProducto);
                    cuerpo.put("ruta_storage", ruta);
                    cuerpo.put("orden", Math.max(0, orden));
                    cliente.post("imagenes_producto", null, cuerpo.toString(), "return=minimal",
                            new Callback<String>() {
                                @Override
                                public void onExito(String ignorado) {
                                    callback.onExito(BuildConfig.SUPABASE_URL
                                            + "/storage/v1/object/public/productos/" + ruta);
                                }

                                @Override
                                public void onError(String mensaje) {
                                    callback.onError("La foto subió, pero no se vinculó: " + mensaje);
                                }
                            });
                } catch (JSONException e) {
                    callback.onError("La foto subió, pero no se pudo registrar: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    public void categorias(Callback<List<Categoria>> callback) {
        Map<String, String> q = new HashMap<>();
        q.put("select", "id_categoria,nombre");
        q.put("order", "nombre.asc");
        q.put("limit", "100");
        cliente.get("categorias", q, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                List<Categoria> lista = new ArrayList<>();
                try {
                    JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
                    for (int i = 0; i < filas.length(); i++) {
                        JSONObject fila = filas.optJSONObject(i);
                        if (fila == null) continue;
                        lista.add(new Categoria(
                                fila.optString("id_categoria"), fila.optString("nombre")));
                    }
                    callback.onExito(lista);
                } catch (JSONException e) {
                    callback.onError("No se pudieron leer las categorías: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    /** Devuelve el id de la categoría; si no existe, la crea. Cadena vacía = sin categoría. */
    public void obtenerOCrearCategoria(String nombre, Callback<String> callback) {
        final String limpio = nombre == null ? "" : nombre.trim();
        if (limpio.isEmpty()) {
            callback.onExito("");
            return;
        }
        if (!exigirSesion(callback)) return;
        Map<String, String> q = new HashMap<>();
        q.put("select", "id_categoria,nombre");
        q.put("nombre", "ilike." + limpio);
        q.put("limit", "1");
        cliente.get("categorias", q, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                JSONObject fila = primerObjeto(dato);
                if (fila != null) {
                    callback.onExito(fila.optString("id_categoria"));
                    return;
                }
                try {
                    JSONObject cuerpo = new JSONObject();
                    cuerpo.put("nombre", limpio);
                    cliente.post("categorias", null, cuerpo.toString(), "return=representation",
                            new Callback<String>() {
                                @Override
                                public void onExito(String creada) {
                                    JSONObject nueva = primerObjeto(creada);
                                    callback.onExito(nueva == null ? "" : nueva.optString("id_categoria"));
                                }

                                @Override
                                public void onError(String mensaje) {
                                    callback.onError(mensaje);
                                }
                            });
                } catch (JSONException e) {
                    callback.onError("No se pudo preparar la categoría: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    // ------------------------------------------------------------------
    // Calificaciones y comentarios (solo comprador autenticado)
    // ------------------------------------------------------------------
    /** Devuelve 0 cuando el usuario todavía no calificó el producto. */
    public void miCalificacion(String idProducto, Callback<Integer> callback) {
        if (!exigirSesion(callback)) return;
        Map<String, String> q = new HashMap<>();
        q.put("select", "puntaje");
        q.put("id_producto", "eq." + idProducto);
        q.put("id_usuario", "eq." + idUsuario());
        q.put("limit", "1");
        cliente.get("calificaciones", q, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                JSONObject fila = primerObjeto(dato);
                callback.onExito(fila == null ? 0 : fila.optInt("puntaje", 0));
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    public void calificar(String idProducto, int puntaje, Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_usuario", idUsuario());
            cuerpo.put("id_producto", idProducto);
            cuerpo.put("puntaje", Math.max(1, Math.min(5, puntaje)));
            Map<String, String> params = new HashMap<>();
            params.put("on_conflict", "id_usuario,id_producto");
            cliente.post("calificaciones", params, cuerpo.toString(),
                    "resolution=merge-duplicates,return=minimal", new Callback<String>() {
                        @Override public void onExito(String dato) { callback.onExito(null); }
                        @Override public void onError(String mensaje) { callback.onError(mensaje); }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo registrar la calificación: " + e.getMessage());
        }
    }

    public void comentar(String idProducto, String idPublicacion, String texto, String tipo,
                         Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        if (texto == null || texto.trim().isEmpty()) {
            callback.onError("Escribe un comentario.");
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_usuario", idUsuario());
            cuerpo.put("id_producto", idProducto);
            if (idPublicacion == null || idPublicacion.isEmpty()) {
                cuerpo.put("id_publicacion", JSONObject.NULL);
            } else {
                cuerpo.put("id_publicacion", idPublicacion);
            }
            cuerpo.put("texto", texto.trim());
            cuerpo.put("tipo", tipo == null || tipo.isEmpty() ? "VERACIDAD" : tipo);
            cliente.post("comentarios", null, cuerpo.toString(), "return=minimal",
                    new Callback<String>() {
                        @Override public void onExito(String dato) { callback.onExito(null); }
                        @Override public void onError(String mensaje) { callback.onError(mensaje); }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo enviar el comentario: " + e.getMessage());
        }
    }

    public void comentariosDeProducto(String idProducto, Callback<List<Comentario>> callback) {
        if (!exigirSesion(callback)) return;
        Map<String, String> q = new HashMap<>();
        q.put("select", "texto,tipo,creado_en");
        q.put("id_producto", "eq." + idProducto);
        q.put("order", "creado_en.desc");
        q.put("limit", "50");
        cliente.get("comentarios", q, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                List<Comentario> lista = new ArrayList<>();
                try {
                    JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
                    for (int i = 0; i < filas.length(); i++) {
                        JSONObject fila = filas.optJSONObject(i);
                        if (fila == null) continue;
                        lista.add(new Comentario(
                                fila.optString("texto"),
                                fila.optString("tipo", "VERACIDAD"),
                                fecha(fila.optString("creado_en"))));
                    }
                    callback.onExito(lista);
                } catch (JSONException e) {
                    callback.onError("No se pudieron leer los comentarios: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    // ------------------------------------------------------------------
    // Reportes
    // ------------------------------------------------------------------
    public void reportar(String idNegocio, String motivo, Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_usuario", idUsuario());
            cuerpo.put("id_negocio", idNegocio);
            cuerpo.put("motivo", motivo == null ? "" : motivo.trim());
            cliente.post("reportes", null, cuerpo.toString(), "return=minimal",
                    new Callback<String>() {
                        @Override public void onExito(String dato) { callback.onExito(null); }
                        @Override public void onError(String mensaje) { callback.onError(mensaje); }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo enviar el reporte: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Administración
    // ------------------------------------------------------------------
    public void publicacionesAdmin(Callback<List<Publicacion>> callback) {
        if (!exigirSesion(callback)) return;
        Map<String, String> q = new HashMap<>();
        q.put("select", RepositorioSupabase.SELECT);
        q.put("order", "actualizado_en.desc");
        q.put("limit", "200");
        cliente.get("publicaciones", q, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(ParserPublicacion.lista(dato));
                } catch (JSONException e) {
                    callback.onError("No se pudieron leer las publicaciones: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    public void verificarPublicacion(String idPublicacion, boolean verificado,
                                     Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("verificado", verificado);
            cliente.patch("publicaciones", "id_publicacion", idPublicacion, cuerpo.toString(),
                    new Callback<String>() {
                        @Override public void onExito(String dato) { callback.onExito(null); }
                        @Override public void onError(String mensaje) { callback.onError(mensaje); }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo verificar la publicación: " + e.getMessage());
        }
    }

    /** ACTIVO o INACTIVO; el administrador puede retirar una publicación del catálogo. */
    public void cambiarEstadoPublicacion(String idPublicacion, String estado,
                                         Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("estado", estado);
            cliente.patch("publicaciones", "id_publicacion", idPublicacion, cuerpo.toString(),
                    new Callback<String>() {
                        @Override public void onExito(String dato) { callback.onExito(null); }
                        @Override public void onError(String mensaje) { callback.onError(mensaje); }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo cambiar el estado: " + e.getMessage());
        }
    }

    public void negociosAdmin(Callback<List<Negocio>> callback) {
        if (!exigirSesion(callback)) return;
        Map<String, String> q = new HashMap<>();
        q.put("select", "id_negocio,id_usuario,nombre,descripcion,latitud,longitud,"
                + "referencia,estado,creado_en,usuarios(correo)");
        q.put("order", "creado_en.desc");
        q.put("limit", "200");
        cliente.get("negocios", q, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                List<Negocio> lista = new ArrayList<>();
                try {
                    JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
                    for (int i = 0; i < filas.length(); i++) {
                        JSONObject fila = filas.optJSONObject(i);
                        if (fila == null) continue;
                        Negocio negocio = parseNegocio(fila);
                        JSONObject usuario = fila.optJSONObject("usuarios");
                        if (usuario != null) {
                            negocio.setCorreoPropietario(usuario.optString("correo"));
                        }
                        lista.add(negocio);
                    }
                    callback.onExito(lista);
                } catch (JSONException e) {
                    callback.onError("No se pudieron leer los negocios: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    public void cambiarEstadoNegocio(String idNegocio, String estado, Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("estado", estado);
            cliente.patch("negocios", "id_negocio", idNegocio, cuerpo.toString(),
                    new Callback<String>() {
                        @Override public void onExito(String dato) { callback.onExito(null); }
                        @Override public void onError(String mensaje) { callback.onError(mensaje); }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo cambiar el estado del negocio: " + e.getMessage());
        }
    }

    public void usuariosAdmin(Callback<List<Usuario>> callback) {
        if (!exigirSesion(callback)) return;
        Map<String, String> q = new HashMap<>();
        q.put("select", "id_usuario,auth0_sub,correo,id_rol");
        q.put("order", "correo.asc");
        q.put("limit", "200");
        cliente.get("usuarios", q, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                List<Usuario> lista = new ArrayList<>();
                try {
                    JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
                    for (int i = 0; i < filas.length(); i++) {
                        JSONObject fila = filas.optJSONObject(i);
                        if (fila == null) continue;
                        lista.add(new Usuario(
                                fila.optString("id_usuario"),
                                fila.optString("auth0_sub"),
                                fila.optString("correo"),
                                fila.optString("id_rol", "Comprador")));
                    }
                    callback.onExito(lista);
                } catch (JSONException e) {
                    callback.onError("No se pudieron leer los usuarios: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    public void cambiarRolUsuario(String idUsuario, String rol, Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_rol", rol);
            cliente.patch("usuarios", "id_usuario", idUsuario, cuerpo.toString(),
                    new Callback<String>() {
                        @Override public void onExito(String dato) {
                            if (idUsuario.equals(idUsuario())) {
                                SesionManager.actualizarPerfil(contexto, idUsuario, rol);
                            }
                            callback.onExito(null);
                        }
                        @Override public void onError(String mensaje) { callback.onError(mensaje); }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo cambiar el rol: " + e.getMessage());
        }
    }

    public void reportesAdmin(Callback<List<Reporte>> callback) {
        if (!exigirSesion(callback)) return;
        Map<String, String> q = new HashMap<>();
        q.put("select", "id_reporte,motivo,estado,id_negocio,creado_en,"
                + "negocios(nombre),usuarios(correo)");
        q.put("order", "creado_en.desc");
        q.put("limit", "200");
        cliente.get("reportes", q, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                List<Reporte> lista = new ArrayList<>();
                try {
                    JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
                    for (int i = 0; i < filas.length(); i++) {
                        JSONObject fila = filas.optJSONObject(i);
                        if (fila == null) continue;
                        JSONObject negocio = fila.optJSONObject("negocios");
                        JSONObject usuario = fila.optJSONObject("usuarios");
                        lista.add(new Reporte(
                                fila.optString("id_reporte"),
                                fila.optString("motivo"),
                                fila.optString("estado", "PENDIENTE"),
                                fila.optString("id_negocio"),
                                negocio == null ? "" : negocio.optString("nombre"),
                                usuario == null ? "" : usuario.optString("correo"),
                                fecha(fila.optString("creado_en"))));
                    }
                    callback.onExito(lista);
                } catch (JSONException e) {
                    callback.onError("No se pudieron leer los reportes: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    public void cambiarEstadoReporte(String idReporte, String estado, Callback<Void> callback) {
        if (!exigirSesion(callback)) return;
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("estado", estado);
            cliente.patch("reportes", "id_reporte", idReporte, cuerpo.toString(),
                    new Callback<String>() {
                        @Override public void onExito(String dato) { callback.onExito(null); }
                        @Override public void onError(String mensaje) { callback.onError(mensaje); }
                    });
        } catch (JSONException e) {
            callback.onError("No se pudo actualizar el reporte: " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------
    // Utilidades de parseo
    // ------------------------------------------------------------------
    private static Negocio parseNegocio(JSONObject fila) {
        Negocio negocio = new Negocio(
                fila.optString("id_negocio"),
                fila.optString("nombre"),
                fila.optString("descripcion"),
                fila.optDouble("latitud", 0),
                fila.optDouble("longitud", 0),
                fila.optString("referencia"),
                fila.optString("estado", "PENDIENTE"));
        negocio.setIdUsuario(fila.optString("id_usuario"));
        negocio.setCreadoEn(fecha(fila.optString("creado_en")));
        return negocio;
    }

    private static JSONObject primerObjeto(String json) {
        try {
            JSONArray filas = new JSONArray(json == null ? "[]" : json);
            return filas.length() == 0 ? null : filas.optJSONObject(0);
        } catch (JSONException e) {
            return null;
        }
    }

    private static String fecha(String iso) {
        if (iso == null) return "";
        return iso.length() >= 10 ? iso.substring(0, 10) : iso;
    }

    /** Precio con dos decimales para formularios. */
    public static String precioTexto(double valor) {
        return String.format(Locale.US, "%.2f", valor);
    }
}
