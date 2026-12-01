package com.umsa.cotizador.app.data.remote;

import android.content.Context;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.utils.Validaciones;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** Sincroniza y actualiza public.usuarios mediante PostgREST y RPC con el ID token de Auth0. */
public final class SupabaseUsuarioDataSource implements UsuarioDataSource {
    private static final String PREFER = "resolution=merge-duplicates,return=representation";
    private static final String SIN_BACKEND = "Supabase no está configurado en local.properties.";

    private final ClienteSupabase cliente;

    /** Crea el data source con el contexto de la aplicación. */
    public SupabaseUsuarioDataSource(Context context) {
        this.cliente = new ClienteSupabase(context.getApplicationContext());
    }

    /** Constructor para inyectar el cliente HTTP en pruebas de integración. */
    public SupabaseUsuarioDataSource(ClienteSupabase cliente) {
        this.cliente = cliente;
    }

    @Override
    public void sincronizar(CredencialesAuth0 credenciales, Callback<Usuario> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        if (!Validaciones.noVacio(credenciales.getSub())
                || !Validaciones.noVacio(credenciales.getIdToken())) {
            callback.onError("La sesión de Auth0 no tiene sub o ID token.");
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("auth0_sub", credenciales.getSub());
            if (Validaciones.correoValido(credenciales.getCorreo())) {
                cuerpo.put("correo", credenciales.getCorreo());
            }
            if (Rol.VENDEDOR.equals(credenciales.getRolClaim())) {
                cuerpo.put("id_rol", Rol.VENDEDOR);
            }
            Map<String, String> parametros = new HashMap<>();
            parametros.put("on_conflict", "auth0_sub");
            cliente.post("usuarios", parametros, cuerpo.toString(), PREFER,
                    new Callback<String>() {
                        @Override
                        public void onExito(String dato) {
                            try {
                                callback.onExito(parsear(dato, credenciales));
                            } catch (JSONException e) {
                                callback.onError("Respuesta de usuario inválida: " + e.getMessage());
                            }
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

    @Override
    public void activarVendedor(CredencialesAuth0 credenciales, Callback<Usuario> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        cliente.rpc("activar_rol_vendedor", "{}", new Callback<String>() {
            @Override
            public void onExito(String dato) {
                try {
                    callback.onExito(parsearObjeto(dato, credenciales));
                } catch (JSONException e) {
                    callback.onError("No se pudo leer el rol actualizado: " + e.getMessage());
                }
            }

            @Override
            public void onError(String mensaje) {
                callback.onError(mensaje);
            }
        });
    }

    @Override
    public void actualizarCorreo(String idUsuario, String correo, Callback<Void> callback) {
        if (!Configuracion.hayBackend()) {
            callback.onError(SIN_BACKEND);
            return;
        }
        try {
            JSONObject cuerpo = new JSONObject();
            cuerpo.put("correo", correo);
            cliente.patch("usuarios", "id_usuario", idUsuario, cuerpo.toString(),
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
            callback.onError("No se pudo preparar el correo: " + e.getMessage());
        }
    }

    /** Convierte la primera fila devuelta por PostgREST; el rol puede venir en los claims. */
    private Usuario parsear(String dato, CredencialesAuth0 credenciales) throws JSONException {
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        JSONObject fila = filas.optJSONObject(0);
        if (fila == null) {
            throw new JSONException("Supabase no devolvió la fila del usuario");
        }
        return construirUsuario(fila, credenciales);
    }

    private Usuario parsearObjeto(String dato, CredencialesAuth0 credenciales)
            throws JSONException {
        String limpio = dato == null ? "" : dato.trim();
        if (limpio.startsWith("[")) {
            return parsear(limpio, credenciales);
        }
        return construirUsuario(new JSONObject(limpio.isEmpty() ? "{}" : limpio), credenciales);
    }

    private Usuario construirUsuario(JSONObject fila, CredencialesAuth0 credenciales) {
        String rol = fila.optString("id_rol", "");
        if (!Rol.esValido(rol)) {
            rol = credenciales.getRolClaim();
        }
        String correo = fila.isNull("correo")
                ? credenciales.getCorreo() : fila.optString("correo", credenciales.getCorreo());
        return new Usuario(
                fila.optString("id_usuario", ""),
                fila.optString("auth0_sub", credenciales.getSub()),
                correo,
                rol,
                fila.optString("estado", "Activo"));
    }
}
