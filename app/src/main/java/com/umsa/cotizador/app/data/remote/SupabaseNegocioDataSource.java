package com.umsa.cotizador.app.data.remote;

import android.content.Context;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.model.Negocio;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Implementación PostgREST de NegocioDataSource. Todas las llamadas usan HTTPS. */
public final class SupabaseNegocioDataSource implements NegocioDataSource {
    private static final String SIN_JWT =
            "Tu sesión expiró o no tiene JWT válido. Vuelve a iniciar sesión.";
    private static final String SELECT = "id_negocio,id_usuario,nombre,descripcion,"
            + "latitud,longitud,direccion,referencia,estado,creado_en";
    private static final String PREFER = "return=representation";

    private final ClienteSupabase cliente;

    /** Crea el data source con el contexto de la aplicación. */
    public SupabaseNegocioDataSource(Context context) {
        this.cliente = new ClienteSupabase(context.getApplicationContext());
    }

    /** Constructor para inyectar el cliente HTTP en pruebas de integración. */
    public SupabaseNegocioDataSource(ClienteSupabase cliente) {
        this.cliente = cliente;
    }

    @Override
    public void listar(String idUsuario, Callback<List<Negocio>> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError("Supabase no está configurado en local.properties.");
            return;
        }
        Map<String, String> parametros = new HashMap<>();
        parametros.put("select", SELECT);
        parametros.put("id_usuario", "eq." + idUsuario);
        parametros.put("order", "creado_en.desc");
        cliente.get("negocios", parametros, new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(parsearLista(dato));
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
    public void crear(String idUsuario, Negocio negocio, Callback<Negocio> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError("Supabase no está configurado en local.properties.");
            return;
        }
        if (!cliente.haySesion()) {
            callback.onError(SIN_JWT);
            return;
        }
        try {
            JSONObject rpcCuerpo = cuerpoRpc(negocio);
            cliente.rpc("registrar_negocio", rpcCuerpo.toString(), new Callback<String>() {
                @Override
                public void onExito(String dato) {
                    try {
                        callback.onExito(parsearFila(primeraFila(dato)));
                    } catch (JSONException e) {
                        callback.onError("Respuesta de negocio inválida: " + e.getMessage());
                    }
                }

                @Override
                public void onError(String mensaje) {
                    if (esRpcNoDisponible(mensaje)) {
                        crearDirecto(idUsuario, negocio, callback);
                    } else {
                        callback.onError(mensaje);
                    }
                }
            });
        } catch (JSONException e) {
            callback.onError("No se pudo preparar el negocio: " + e.getMessage());
        }
    }

    @Override
    public void actualizar(Negocio negocio, Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError("Supabase no está configurado en local.properties.");
            return;
        }
        if (!cliente.haySesion()) {
            callback.onError(SIN_JWT);
            return;
        }
        try {
            JSONObject rpcCuerpo = cuerpoRpc(negocio);
            rpcCuerpo.put("p_id_negocio", negocio.getId());
            cliente.rpc("actualizar_negocio", rpcCuerpo.toString(), new Callback<String>() {
                @Override
                public void onExito(String dato) {
                    callback.onExito(null);
                }

                @Override
                public void onError(String mensaje) {
                    if (esRpcNoDisponible(mensaje)) {
                        actualizarDirecto(negocio, callback);
                    } else {
                        callback.onError(mensaje);
                    }
                }
            });
        } catch (JSONException e) {
            callback.onError("No se pudo actualizar el negocio: " + e.getMessage());
        }
    }

    private void crearDirecto(String idUsuario, Negocio negocio, Callback<Negocio> callback) {
        try {
            JSONObject cuerpo = cuerpo(negocio);
            cuerpo.put("id_usuario", idUsuario);
            cliente.post("negocios", null, cuerpo.toString(), PREFER, new Callback<String>() {
                @Override
                public void onExito(String dato) {
                    try {
                        callback.onExito(parsearFila(primeraFila(dato)));
                    } catch (JSONException e) {
                        callback.onError("Respuesta de negocio inválida: " + e.getMessage());
                    }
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

    private void actualizarDirecto(Negocio negocio, Callback<Void> callback) {
        try {
            cliente.patch("negocios", "id_negocio", negocio.getId(), cuerpo(negocio).toString(),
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
            callback.onError("No se pudo actualizar el negocio: " + e.getMessage());
        }
    }

    private boolean esRpcNoDisponible(String mensaje) {
        return mensaje != null && (mensaje.contains("404") || mensaje.contains("PGRST202"));
    }

    private JSONObject cuerpoRpc(Negocio negocio) throws JSONException {
        JSONObject cuerpo = new JSONObject();
        cuerpo.put("p_nombre", negocio.getNombre());
        cuerpo.put("p_descripcion", negocio.getDescripcion() == null ? "" : negocio.getDescripcion());
        cuerpo.put("p_latitud", negocio.getLatitud());
        cuerpo.put("p_longitud", negocio.getLongitud());
        cuerpo.put("p_direccion", negocio.getDireccion() == null ? "" : negocio.getDireccion());
        return cuerpo;
    }

    @Override
    public void eliminar(String idNegocio, Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError("Supabase no está configurado en local.properties.");
            return;
        }
        cliente.delete("negocios", "id_negocio", idNegocio, new Callback<String>() {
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

    /** Construye el cuerpo JSON; `referencia` se conserva para pantallas legadas. */
    private JSONObject cuerpo(Negocio negocio) throws JSONException {
        JSONObject cuerpo = new JSONObject();
        cuerpo.put("nombre", negocio.getNombre());
        cuerpo.put("descripcion", negocio.getDescripcion() == null ? "" : negocio.getDescripcion());
        cuerpo.put("latitud", negocio.getLatitud().toPlainString());
        cuerpo.put("longitud", negocio.getLongitud().toPlainString());
        String direccion = negocio.getDireccion() == null ? "" : negocio.getDireccion();
        cuerpo.put("direccion", direccion);
        cuerpo.put("referencia", direccion);
        return cuerpo;
    }

    /** Convierte la respuesta de PostgREST en una lista de POJOs. */
    private List<Negocio> parsearLista(String dato) throws JSONException {
        List<Negocio> lista = new ArrayList<>();
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        for (int i = 0; i < filas.length(); i++) {
            lista.add(parsearFila(filas.optJSONObject(i)));
        }
        return lista;
    }

    /** Devuelve la primera fila de una respuesta `return=representation`. */
    private JSONObject primeraFila(String dato) throws JSONException {
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        JSONObject fila = filas.optJSONObject(0);
        if (fila == null) {
            throw new JSONException("Supabase no devolvió la fila del negocio");
        }
        return fila;
    }

    /** Parsea una fila; si no hay direccion, usa la referencia legada. */
    private Negocio parsearFila(JSONObject fila) {
        String direccion = fila.optString("direccion", "");
        if (direccion.isEmpty()) {
            direccion = fila.optString("referencia", "");
        }
        return new Negocio(
                fila.optString("id_negocio", ""),
                fila.optString("id_usuario", ""),
                fila.optString("nombre", ""),
                fila.optString("descripcion", ""),
                decimal(fila.optString("latitud", "0")),
                decimal(fila.optString("longitud", "0")),
                direccion,
                fila.optString("estado", Negocio.ESTADO_EN_REVISION),
                fila.optString("creado_en", ""));
    }

    /** Convierte texto numérico de PostgREST a BigDecimal. */
    private BigDecimal decimal(String valor) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
