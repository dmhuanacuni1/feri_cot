package com.umsa.cotizador.app.data.remote;

import android.content.Context;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.model.Comentario;
import com.umsa.cotizador.app.data.model.ResumenCalificaciones;
import com.umsa.cotizador.app.utils.CalculadoraCalificaciones;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Implementación PostgREST de {@link ResenasDataSource} sobre Supabase. */
public final class SupabaseResenasDataSource implements ResenasDataSource {
    private static final String SIN_BACKEND = "Supabase no está configurado en local.properties.";

    private final ClienteSupabase cliente;

    /** Crea el data source con el contexto de aplicación. */
    public SupabaseResenasDataSource(Context context) {
        this.cliente = new ClienteSupabase(context.getApplicationContext());
    }

    /** Constructor para inyectar cliente HTTP en pruebas. */
    public SupabaseResenasDataSource(ClienteSupabase cliente) {
        this.cliente = cliente;
    }

    @Override
    public void cargarResumenCalificaciones(String idProducto, String idUsuarioOpcional,
                                            Callback<ResumenCalificaciones> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        Map<String, String> params = new HashMap<>();
        params.put("select", "id_usuario,puntaje");
        params.put("id_producto", "eq." + idProducto);
        params.put("limit", "500");
        cliente.get("calificaciones", params, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(parsearResumen(dato, idUsuarioOpcional));
                } catch (JSONException e) {
                    callback.onError("Respuesta de calificaciones inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void guardarCalificacion(String idUsuario, String idProducto, int puntaje,
                                    Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_usuario", idUsuario);
            cuerpo.put("id_producto", idProducto);
            cuerpo.put("puntaje", puntaje);
            Map<String, String> params = new HashMap<>();
            params.put("on_conflict", "id_usuario,id_producto");
            cliente.post("calificaciones", params, cuerpo.toString(),
                    "resolution=merge-duplicates,return=minimal", adaptarVoid(callback));
        } catch (JSONException e) {
            callback.onError("No se pudo preparar la calificación: " + e.getMessage());
        }
    }

    @Override
    public void listarComentarios(String idProducto, Callback<List<Comentario>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        Map<String, String> params = new HashMap<>();
        params.put("select", "id_comentario,id_usuario,id_producto,id_publicacion,"
                + "texto,tipo,creado_en");
        params.put("id_producto", "eq." + idProducto);
        params.put("order", "creado_en.desc");
        params.put("limit", "50");
        cliente.get("comentarios", params, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(parsearComentarios(dato));
                } catch (JSONException e) {
                    callback.onError("Respuesta de comentarios inválida: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void crearComentario(String idUsuario, String idProducto, String idPublicacion,
                                String texto, String tipo, Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_usuario", idUsuario);
            cuerpo.put("id_producto", idProducto);
            if (idPublicacion == null || idPublicacion.isEmpty()) {
                cuerpo.put("id_publicacion", JSONObject.NULL);
            } else {
                cuerpo.put("id_publicacion", idPublicacion);
            }
            cuerpo.put("texto", texto);
            cuerpo.put("tipo", tipo);
            cliente.post("comentarios", null, cuerpo.toString(),
                    "return=minimal", adaptarVoid(callback));
        } catch (JSONException e) {
            callback.onError("No se pudo enviar el comentario: " + e.getMessage());
        }
    }

    @Override
    public void eliminarComentario(String idComentario, Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        cliente.delete("comentarios", "id_comentario", idComentario, adaptarVoid(callback));
    }

    @Override
    public void enviarReporte(String idUsuario, String idNegocio, String motivo,
                              Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("id_usuario", idUsuario);
            cuerpo.put("id_negocio", idNegocio);
            cuerpo.put("motivo", motivo);
            cliente.post("reportes", null, cuerpo.toString(),
                    "return=minimal", adaptarVoid(callback));
        } catch (JSONException e) {
            callback.onError("No se pudo enviar el reporte: " + e.getMessage());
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

    private ResumenCalificaciones parsearResumen(String dato, String idUsuarioOpcional)
            throws JSONException {
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        List<Integer> puntajes = new ArrayList<>();
        int miPuntaje = 0;
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.optJSONObject(i);
            if (fila == null) {
                continue;
            }
            int puntaje = fila.optInt("puntaje", 0);
            puntajes.add(puntaje);
            String autor = fila.optString("id_usuario", "");
            if (idUsuarioOpcional != null && !idUsuarioOpcional.isEmpty()
                    && idUsuarioOpcional.equals(autor)) {
                miPuntaje = puntaje;
            }
        }
        return CalculadoraCalificaciones.calcular(puntajes, miPuntaje);
    }

    private List<Comentario> parsearComentarios(String dato) throws JSONException {
        List<Comentario> lista = new ArrayList<>();
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        for (int i = 0; i < filas.length(); i++) {
            JSONObject fila = filas.optJSONObject(i);
            if (fila == null) {
                continue;
            }
            String pubId = fila.isNull("id_publicacion")
                    ? null : fila.optString("id_publicacion", null);
            lista.add(new Comentario(
                    fila.optString("id_comentario", ""),
                    fila.optString("id_usuario", ""),
                    fila.optString("id_producto", ""),
                    pubId,
                    fila.optString("texto", ""),
                    fila.optString("tipo", Comentario.TIPO_VERACIDAD),
                    formatearFecha(fila.optString("creado_en", ""))));
        }
        return lista;
    }

    private String formatearFecha(String iso) {
        if (iso == null || iso.length() < 10) {
            return "";
        }
        return iso.substring(0, 10);
    }
}
