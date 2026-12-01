package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.remote.SupabaseBusquedaDataSource;

import java.util.concurrent.Executors;

/** Punto de composición del módulo 04: construye el repositorio de búsqueda una sola vez. */
public final class BusquedaRepositoryFactory {
    private static BusquedaRepository instancia;

    private BusquedaRepositoryFactory() {
        // Fábrica estática.
    }

    /** Devuelve el repositorio compartido por los fragments de búsqueda y filtros. */
    public static synchronized BusquedaRepository crear(Context contexto) {
        if (instancia == null) {
            Context app = contexto.getApplicationContext();
            instancia = new BusquedaRepositoryImpl(
                    new SupabaseBusquedaDataSource(new ClienteSupabase(app)),
                    Executors.newSingleThreadExecutor(),
                    new MainLooperDispatcher());
        }
        return instancia;
    }
}
