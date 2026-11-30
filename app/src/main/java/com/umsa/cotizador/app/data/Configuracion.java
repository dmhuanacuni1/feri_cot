package com.umsa.cotizador.app.data;

import com.umsa.cotizador.app.BuildConfig;

/** Determina qué servicios externos están configurados sin filtrar secretos. */
public final class Configuracion {
    private Configuracion() { }

    public static boolean hayBackend() {
        return !BuildConfig.SUPABASE_URL.isEmpty() && !BuildConfig.SUPABASE_ANON_KEY.isEmpty();
    }

    public static boolean hayAuth0() {
        return !BuildConfig.AUTH0_DOMAIN.isEmpty() && !BuildConfig.AUTH0_CLIENT_ID.isEmpty();
    }

    // El mapa usa OpenStreetMap (osmdroid), por lo que no necesita API key.
}
