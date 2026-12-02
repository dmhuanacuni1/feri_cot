package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.remote.SupabaseComparacionDataSource;

import java.util.concurrent.Executors;

/** Punto de composición del módulo 05: construye el repositorio de comparación. */
public final class ComparacionRepositoryFactory {
    private static ComparacionRepository instancia;

    private ComparacionRepositoryFactory() {
        // Fábrica estática.
    }

    /** Devuelve el repositorio compartido por los fragments de comparación. */
    public static synchronized ComparacionRepository crear(Context contexto) {
        if (instancia == null) {
            Context app = contexto.getApplicationContext();
            instancia = new ComparacionRepositoryImpl(
                    new SupabaseComparacionDataSource(new ClienteSupabase(app)),
                    Executors.newSingleThreadExecutor(),
                    new MainLooperDispatcher());
        }
        return instancia;
    }
}
