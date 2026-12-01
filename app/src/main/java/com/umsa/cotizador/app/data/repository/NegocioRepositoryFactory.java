package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.remote.SupabaseNegocioDataSource;

import java.util.concurrent.Executors;

/** Punto de composición del módulo 02: construye el repositorio real una sola vez. */
public final class NegocioRepositoryFactory {
    private static NegocioRepository instancia;

    private NegocioRepositoryFactory() {
        // Fábrica estática.
    }

    /** Devuelve el repositorio compartido por los fragments de negocios. */
    public static synchronized NegocioRepository crear(Context contexto) {
        if (instancia == null) {
            Context app = contexto.getApplicationContext();
            instancia = new NegocioRepositoryImpl(
                    new SupabaseNegocioDataSource(new ClienteSupabase(app)),
                    new PreferencesSesionStore(app),
                    Executors.newSingleThreadExecutor(),
                    new MainLooperDispatcher());
        }
        return instancia;
    }
}
