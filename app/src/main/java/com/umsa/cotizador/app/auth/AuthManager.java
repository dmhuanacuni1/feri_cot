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
import com.umsa.cotizador.app.data.SesionManager;

/**
 * Universal Login de Auth0 con PKCE. El client secret NO se usa en la app nativa.
 * Guardamos el ID token porque es el que lleva los custom claims que Supabase lee.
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
                        exito.onExito();
                    }

                    @Override
                    public void onFailure(AuthenticationException error) {
                        fallo.onFallo(error.getDescription());
                    }
                });
    }

    private static void guardarCredenciales(Context c, Credentials credentials) {
        String idToken = credentials.getIdToken();
        UserProfile perfil = credentials.getUser();
        String sub = perfil == null ? "" : perfil.getId();
        String email = perfil == null ? "" : perfil.getEmail();
        String rol = "";

        // La Action de Auth0 agrega app_role al ID token; UserProfile lo expone según el claim.
        if (perfil != null) {
            Object desdeMetadata = perfil.getAppMetadata() == null
                    ? null : perfil.getAppMetadata().get("role");
            Object desdeClaim = perfil.getExtraInfo() == null
                    ? null : perfil.getExtraInfo().get("app_role");
            if (desdeMetadata != null) rol = desdeMetadata.toString();
            else if (desdeClaim != null) rol = desdeClaim.toString();
        }
        if (rol.isEmpty()) {
            rol = email != null && email.toLowerCase().contains("admin") ? "Administrador"
                    : email != null && email.toLowerCase().contains("vendedor") ? "Vendedor" : "Comprador";
        }
        SesionManager.guardarSesionAuth0(c, sub, email, rol, idToken);
    }

    /** Cierra la sesión local; el logout remoto de Auth0 se hará en el siguiente incremento. */
    public static void cerrarSesion(Context c) {
        SesionManager.cerrarSesion(c);
    }
}
