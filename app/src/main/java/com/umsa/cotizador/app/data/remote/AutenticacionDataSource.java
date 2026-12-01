package com.umsa.cotizador.app.data.remote;

import android.app.Activity;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;

/** Proveedor de identidad. La implementación real usa Auth0 con PKCE (RNF-03). */
public interface AutenticacionDataSource {
    /** Indica si Auth0 está configurado en local.properties. */
    boolean estaDisponible();

    /** Inicia Universal Login y devuelve las credenciales públicas del usuario. */
    void iniciarSesion(Activity actividad, Callback<CredencialesAuth0> callback);

    /** Cierra la sesión local y la de Auth0 cuando es posible. */
    void cerrarSesion(Activity actividad, Runnable alTerminar);
}
