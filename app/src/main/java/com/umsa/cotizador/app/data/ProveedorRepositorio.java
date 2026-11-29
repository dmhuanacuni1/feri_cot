package com.umsa.cotizador.app.data;

import android.content.Context;

/** Elige el origen de datos según las clases disponibles en local.properties. */
public final class ProveedorRepositorio {
    private ProveedorRepositorio() { }

    public static RepositorioCatalogo catalogo(Context context) {
        if (Configuracion.hayBackend()) {
            return new RepositorioSupabase(context);
        }
        return new RepositorioLocal(context);
    }
}
