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

    public static boolean hayMapa() {
        return !BuildConfig.MAPS_API_KEY.isEmpty();
    }
}
