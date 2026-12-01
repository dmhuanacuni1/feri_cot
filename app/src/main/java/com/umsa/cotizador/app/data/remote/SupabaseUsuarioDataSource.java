package com.umsa.cotizador.app.data.remote;

import android.content.Context;

import androidx.annotation.Nullable;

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

/** Sincroniza y actualiza public.usuarios mediante PostgREST con el ID token de Auth0. */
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
        sincronizar(credenciales, null, callback);
    }

    @Override
    public void sincronizar(CredencialesAuth0 credenciales, @Nullable String rolSolicitado,
                            Callback<Usuario> callback) {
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
            String rolAEnviar = elegirRolParaUpsert(credenciales, rolSolicitado);
            if (rolAEnviar != null) {
                cuerpo.put("id_rol", rolAEnviar);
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

    @Nullable
    private String elegirRolParaUpsert(CredencialesAuth0 credenciales,
                                       @Nullable String rolSolicitado) {
        if (Rol.COMPRADOR.equals(rolSolicitado) || Rol.VENDEDOR.equals(rolSolicitado)) {
            return rolSolicitado;
        }
        if (Rol.VENDEDOR.equals(credenciales.getRolClaim())) {
            return Rol.VENDEDOR;
        }
        return null;
    }

    private Usuario parsear(String dato, CredencialesAuth0 credenciales) throws JSONException {
        JSONArray filas = new JSONArray(dato == null ? "[]" : dato);
        JSONObject fila = filas.optJSONObject(0);
        if (fila == null) {
            throw new JSONException("Supabase no devolvió la fila del usuario");
        }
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
