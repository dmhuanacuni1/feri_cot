package com.umsa.cotizador.app.data.remote;

import android.content.Context;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.Usuario;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Implementación PostgREST de AdminDataSource (HTTPS + RLS exclusivo para Administrador). */
public final class SupabaseAdminDataSource implements AdminDataSource {
    private static final String SIN_BACKEND = "Supabase no está configurado en local.properties.";

    private final ClienteSupabase cliente;

    /** Crea el data source con el contexto de la aplicación. */
    public SupabaseAdminDataSource(Context context) {
        this.cliente = new ClienteSupabase(context.getApplicationContext());
    }

    /** Constructor para inyectar el cliente HTTP en pruebas de integración. */
    public SupabaseAdminDataSource(ClienteSupabase cliente) {
        this.cliente = cliente;
    }

    @Override
    public void listarUsuarios(Callback<List<Usuario>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        Map<String, String> params = new HashMap<>();
        params.put("select", "id_usuario,auth0_sub,correo,id_rol,estado");
        params.put("order", "correo.asc");
        params.put("limit", "200");
        cliente.get("usuarios", params, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(parsearUsuarios(dato));
                } catch (JSONException e) {
                    callback.onError("Respuesta de usuarios inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void actualizarUsuario(String idUsuario, String nuevoRol, String nuevoEstado,
                                  Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_rol", nuevoRol);
            cuerpo.put("estado", nuevoEstado);
            cliente.patch("usuarios", "id_usuario", idUsuario, cuerpo.toString(),
                    adaptarVoid(callback));
        } catch (JSONException e) {
            callback.onError("No se pudo preparar la actualización del usuario: " + e.getMessage());
        }
    }

    @Override
    public void listarNegocios(Callback<List<Negocio>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        Map<String, String> params = new HashMap<>();
        params.put("select", "id_negocio,id_usuario,nombre,descripcion,latitud,longitud,"
                + "direccion,referencia,estado,creado_en");
        params.put("order", "creado_en.desc");
        params.put("limit", "200");
        cliente.get("negocios", params, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(parsearNegocios(dato));
                } catch (JSONException e) {
                    callback.onError("Respuesta de negocios inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void actualizarEstadoNegocio(String idNegocio, String nuevoEstado,
                                        Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("estado", nuevoEstado);
            cliente.patch("negocios", "id_negocio", idNegocio, cuerpo.toString(),
                    adaptarVoid(callback));
        } catch (JSONException e) {
            callback.onError("No se pudo actualizar el negocio: " + e.getMessage());
        }
    }

    @Override
    public void listarPublicaciones(Callback<List<ResultadoBusqueda>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        Map<String, String> params = new HashMap<>();
        params.put("select", ResultadoBusquedaJsonParser.SELECT_PUBLICACION);
        params.put("order", "actualizado_en.desc");
        params.put("limit", "200");
        cliente.get("publicaciones", params, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(ResultadoBusquedaJsonParser.parsearLista(dato));
                } catch (JSONException e) {
                    callback.onError("Respuesta de publicaciones inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void actualizarPublicacion(String idPublicacion, boolean verificado, String nuevoEstado,
                                      Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("verificado", verificado);
            cuerpo.put("estado", nuevoEstado);
            cliente.patch("publicaciones", "id_publicacion", idPublicacion, cuerpo.toString(),
                    adaptarVoid(callback));
        } catch (JSONException e) {
            callback.onError("No se pudo actualizar la publicación: " + e.getMessage());
        }
    }

    @Override
    public void listarReportes(Callback<List<Reporte>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        Map<String, String> params = new HashMap<>();
        params.put("select", "id_reporte,id_usuario,id_negocio,motivo,estado,creado_en,"
                + "negocios(nombre),usuarios(correo)");
        params.put("order", "creado_en.desc");
        params.put("limit", "200");
        cliente.get("reportes", params, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(parsearReportes(dato));
                } catch (JSONException e) {
                    callback.onError("Respuesta de reportes inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void actualizarEstadoReporte(String idReporte, String nuevoEstado,
                                        Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("estado", nuevoEstado);
            cliente.patch("reportes", "id_reporte", idReporte, cuerpo.toString(),
                    adaptarVoid(callback));
        } catch (JSONException e) {
            callback.onError("No se pudo actualizar el reporte: " + e.getMessage());
        }
    }

    private Callback<String> adaptarVoid(Callback<Void> callback) {
        return new Callback<String>() {
            @Override
            public void onExito(String dato) {
                callback.onExito(null);
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        };
    }

    private List<Usuario> parsearUsuarios(String dato) throws JSONException {
        List<Usuario> lista = new ArrayList<>();
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.optJSONObject(i);
            if (fila == null) {
                continue;
            }
            lista.add(new Usuario(
                    fila.optString("id_usuario", ""),
                    fila.optString("auth0_sub", ""),
                    fila.isNull("correo") ? null : fila.optString("correo", ""),
                    fila.optString("id_rol", "Comprador"),
                    fila.optString("estado", "Activo")));
        }
        return lista;
    }

    private List<Negocio> parsearNegocios(String dato) throws JSONException {
        List<Negocio> lista = new ArrayList<>();
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.optJSONObject(i);
            if (fila == null) {
                continue;
            }
            String direccion = fila.optString("direccion", "");
            if (direccion.isEmpty()) {
                direccion = fila.optString("referencia", "");
            }
            lista.add(new Negocio(
                    fila.optString("id_negocio", ""),
                    fila.optString("id_usuario", ""),
                    fila.optString("nombre", ""),
                    fila.optString("descripcion", ""),
                    decimal(fila.optString("latitud", "0")),
                    decimal(fila.optString("longitud", "0")),
                    direccion,
                    normalizarEstadoNegocio(fila.optString("estado", Negocio.ESTADO_EN_REVISION)),
                    fila.optString("creado_en", "")));
        }
        return lista;
    }

    private List<Reporte> parsearReportes(String dato) throws JSONException {
        List<Reporte> lista = new ArrayList<>();
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.optJSONObject(i);
            if (fila == null) {
                continue;
            }
            JSONObject negocio = fila.optJSONObject("negocios");
            JSONObject usuario = fila.optJSONObject("usuarios");
            lista.add(new Reporte(
                    fila.optString("id_reporte", ""),
                    fila.isNull("id_usuario") ? null : fila.optString("id_usuario", ""),
                    fila.isNull("id_negocio") ? null : fila.optString("id_negocio", ""),
                    negocio == null ? "" : negocio.optString("nombre", ""),
                    usuario == null ? null : usuario.optString("correo", ""),
                    fila.optString("motivo", ""),
                    normalizarEstadoReporte(fila.optString("estado", Reporte.ESTADO_PENDIENTE)),
                    fila.optString("creado_en", "")));
        }
        return lista;
    }

    private BigDecimal decimal(String valor) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    private String normalizarEstadoNegocio(String estado) {
        if ("APROBADO".equals(estado)) {
            return Negocio.ESTADO_ACTIVO;
        }
        if ("PENDIENTE".equals(estado)) {
            return Negocio.ESTADO_EN_REVISION;
        }
        if ("RECHAZADO".equals(estado) || "SUSPENDIDO".equals(estado)) {
            return Negocio.ESTADO_SUSPENDIDO;
        }
        return estado;
    }

    private String normalizarEstadoReporte(String estado) {
        if ("REVISADO".equals(estado)) {
            return Reporte.ESTADO_REVISADO;
        }
        if ("DESCARTADO".equals(estado)) {
            return Reporte.ESTADO_DESCARTADO;
        }
        if ("PENDIENTE".equals(estado)) {
            return Reporte.ESTADO_PENDIENTE;
        }
        return estado;
    }
}
