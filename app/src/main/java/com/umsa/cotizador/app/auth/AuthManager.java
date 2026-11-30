package com.umsa.cotizador.app.auth;

import android.app.Activity;
import android.content.Context;

import com.auth0.android.Auth0;
import com.auth0.android.authentication.AuthenticationException;
import com.auth0.android.callback.Callback;
import com.auth0.android.provider.WebAuthProvider;
import com.auth0.android.result.Credentials;
import com.auth0.android.result.UserProfile;
import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.RepositorioCuenta;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.model.Usuario;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/**
 * Universal Login de Auth0 con PKCE. El client secret NO se usa en la app nativa.
 * Guardamos el ID token porque es el que lleva los custom claims que Supabase lee.
 * Después del login se sincroniza public.usuarios para obtener el rol real.
 */
public final class AuthManager {
    public interface Exito { void onExito(); }
    public interface Fallo { void onFallo(String mensaje); }

    private AuthManager() { }

    private static Auth0 cliente(Context c) {
        return Auth0.getInstance(BuildConfig.AUTH0_CLIENT_ID, BuildConfig.AUTH0_DOMAIN);
    }

    public static boolean disponible() {
        return Configuracion.hayAuth0();
    }

    public static void iniciarSesion(Activity actividad, Exito exito, Fallo fallo) {
        if (!disponible()) {
            fallo.onFallo("Auth0 no configurado");
            return;
        }
        WebAuthProvider.login(cliente(actividad))
                .withScheme("https")
                .withScope("openid profile email offline_access")
                .start(actividad, new Callback<Credentials, AuthenticationException>() {
                    @Override
                    public void onSuccess(Credentials credentials) {
                        guardarCredenciales(actividad, credentials);
                        sincronizarCuenta(actividad, exito);
                    }

                    @Override
                    public void onFailure(AuthenticationException error) {
                        fallo.onFallo(error.getDescription());
                    }
                });
    }

    /** El login local ya es válido; si Supabase falla, MainActivity reintenta la sincronización. */
    private static void sincronizarCuenta(Context c, Exito exito) {
        if (!Configuracion.hayBackend()) {
            exito.onExito();
            return;
        }
        new RepositorioCuenta(c).sincronizarUsuario(new com.umsa.cotizador.app.data.Callback<Usuario>() {
            @Override
            public void onExito(Usuario usuario) {
                exito.onExito();
            }

            @Override
            public void onError(String mensaje) {
                // No se bloquea el acceso: el rol y el id se completan al reintentar.
                exito.onExito();
            }
        });
    }

    private static void guardarCredenciales(Context c, Credentials credentials) {
        String idToken = credentials.getIdToken();
        UserProfile perfil = credentials.getUser();
        String sub = perfil == null ? "" : perfil.getId();
        String email = perfil == null ? "" : perfil.getEmail();

        // El rol se toma de los claims del ID token; nunca se inventa por el correo.
        String rol = "Comprador";
        String desdeToken = rolDesdeToken(idToken);
        if (!desdeToken.isEmpty()) {
            rol = desdeToken;
        } else if (perfil != null && perfil.getAppMetadata() != null) {
            Object desdeMetadata = perfil.getAppMetadata().get("role");
            if (desdeMetadata != null && !desdeMetadata.toString().trim().isEmpty()) {
                rol = desdeMetadata.toString().trim();
            }
        }
        SesionManager.guardarSesionAuth0(c, sub, email, rol, idToken);
    }

    /** Lee app_role / https://uyustus.bo/role del payload del ID token (sin validar firma). */
    static String rolDesdeToken(String idToken) {
        if (idToken == null || idToken.isEmpty()) return "";
        String[] partes = idToken.split("\\.");
        if (partes.length < 2) return "";
        try {
            byte[] payload = Base64.getUrlDecoder().decode(partes[1]);
            JSONObject claims = new JSONObject(new String(payload, StandardCharsets.UTF_8));
            String rol = claims.optString("app_role", "").trim();
            if (rol.isEmpty()) rol = claims.optString("https://uyustus.bo/role", "").trim();
            return rol;
        } catch (Exception e) {
            return "";
        }
    }

    /** Cierra la sesión local y, si es posible, también la de Auth0. */
    public static void cerrarSesion(Context c) {
        SesionManager.cerrarSesion(c);
    }

    public static void cerrarSesion(Activity actividad, Runnable alTerminar) {
        SesionManager.cerrarSesion(actividad);
        if (!disponible()) {
            alTerminar.run();
            return;
        }
        WebAuthProvider.logout(cliente(actividad))
                .withScheme("https")
                .start(actividad, new Callback<Void, AuthenticationException>() {
                    @Override
                    public void onSuccess(Void resultado) {
                        alTerminar.run();
                    }

                    @Override
                    public void onFailure(AuthenticationException error) {
                        alTerminar.run();
                    }
                });
    }
}
