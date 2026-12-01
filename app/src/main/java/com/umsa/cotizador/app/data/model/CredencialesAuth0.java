package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;

/**
 * Datos obtenidos de Auth0 tras el Universal Login con PKCE.
 * No contiene client secret: la app nativa solo conoce el client ID público.
 */
public final class CredencialesAuth0 {
    @NonNull
    private final String sub;
    @NonNull
    private final String correo;
    @NonNull
    private final String rolClaim;
    @NonNull
    private final String idToken;

    /** Crea las credenciales devueltas por el proveedor. */
    public CredencialesAuth0(@NonNull String sub, @NonNull String correo,
                             @NonNull String rolClaim, @NonNull String idToken) {
        this.sub = sub == null ? "" : sub;
        this.correo = correo == null ? "" : correo;
        this.rolClaim = rolClaim == null ? "" : rolClaim;
        this.idToken = idToken == null ? "" : idToken;
    }

    /** sub del ID token. */
    @NonNull
    public String getSub() {
        return sub;
    }

    /** Correo del perfil. */
    @NonNull
    public String getCorreo() {
        return correo;
    }

    /** Rol leído de los claims; se conserva solo como referencia. */
    @NonNull
    public String getRolClaim() {
        return rolClaim;
    }

    /** ID token enviado como JWT a Supabase. */
    @NonNull
    public String getIdToken() {
        return idToken;
    }
}
