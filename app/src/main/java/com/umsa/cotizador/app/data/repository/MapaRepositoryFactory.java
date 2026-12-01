package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.remote.SupabaseMapaDataSource;

import java.util.concurrent.Executors;

/** Punto de composición del módulo 07: construye el repositorio del mapa. */
public final class MapaRepositoryFactory {
    private static MapaRepository instancia;

    private MapaRepositoryFactory() {
        // Fábrica estática.
    }

    /** Devuelve el repositorio compartido por el grafo del mapa. */
    public static synchronized MapaRepository crear(Context contexto) {
        if (instancia == null) {
            Context app = contexto.getApplicationContext();
            instancia = new MapaRepositoryImpl(
                    new SupabaseMapaDataSource(new ClienteSupabase(app)),
                    Executors.newSingleThreadExecutor(),
                    new MainLooperDispatcher());
        }
        return instancia;
    }
}
