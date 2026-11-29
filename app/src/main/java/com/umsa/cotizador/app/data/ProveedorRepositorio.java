package com.umsa.cotizador.app.data;

import android.content.Context;

/** Punto único de sustitución: hoy local; mañana RepositorioSupabase con JWT de Auth0. */
public final class ProveedorRepositorio {
    private ProveedorRepositorio() { }

    public static RepositorioCatalogo catalogo(Context context) {
        // Cuando Configuracion.hayBackend() sea true, devolver la implementación Supabase.
        return new RepositorioLocal(context);
    }
}
