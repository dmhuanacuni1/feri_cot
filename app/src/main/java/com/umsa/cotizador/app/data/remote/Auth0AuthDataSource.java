package com.umsa.cotizador.app.data.remote;

import android.app.Activity;

import com.auth0.android.Auth0;
import com.auth0.android.authentication.AuthenticationException;
import com.auth0.android.result.Credentials;
import com.auth0.android.result.UserProfile;
import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Rol;

/** Universal Login de Auth0 con PKCE. Nunca usa client secret (R01, RNF-03). */
public final class Auth0AuthDataSource implements AutenticacionDataSource {
    private static final String ESQUEMA = "https";
    private static final String SCOPES = "openid profile email offline_access";

    @Override
    public boolean estaDisponible() {
        return Configuracion.hayAuth0();
    }

    @Override
    public void iniciarSesion(Activity actividad, Callback<CredencialesAuth0> callback) {
        if (!estaDisponible()) {
            callback.onError("Auth0 no está configurado en local.properties.");
            return;
        }
        Auth0 auth0 = Auth0.getInstance(BuildConfig.AUTH0_CLIENT_ID, BuildConfig.AUTH0_DOMAIN);
        com.auth0.android.provider.WebAuthProvider.login(auth0)
                .withScheme(ESQUEMA)
                .withScope(SCOPES)
                .start(actividad, new com.auth0.android.callback.Callback<Credentials,
                        AuthenticationException>() {
                    @Override
                    public void onSuccess(Credentials credentials) {
                        callback.onExito(convertir(credentials));
                    }

                    @Override
                    public void onFailure(AuthenticationException error) {
                        callback.onError(error.getDescription());
                    }
                });
    }

    @Override
    public void cerrarSesion(Activity actividad, Runnable alTerminar) {
        if (!estaDisponible()) {
            alTerminar.run();
            return;
        }
        Auth0 auth0 = Auth0.getInstance(BuildConfig.AUTH0_CLIENT_ID, BuildConfig.AUTH0_DOMAIN);
        com.auth0.android.provider.WebAuthProvider.logout(auth0)
                .withScheme(ESQUEMA)
                .start(actividad, new com.auth0.android.callback.Callback<Void,
                        AuthenticationException>() {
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

    /** Extrae sub, correo y rol del ID token y del perfil devuelto por Auth0. */
    private CredencialesAuth0 convertir(Credentials credentials) {
        String idToken = credentials.getIdToken();
        UserProfile perfil = credentials.getUser();
        String sub = perfil == null ? "" : perfil.getId();
        String correo = perfil == null ? "" : perfil.getEmail();
        String rol = Rol.desdeToken(idToken);
        if (rol.isEmpty() && perfil != null && perfil.getAppMetadata() != null) {
            Object metadata = perfil.getAppMetadata().get("role");
            rol = metadata == null ? "" : metadata.toString().trim();
        }
        return new CredencialesAuth0(sub, correo, rol, idToken);
    }
}
