package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.remote.SupabaseResenasDataSource;

import java.util.concurrent.Executors;

/** Construye {@link ResenasRepository} para la capa de UI sin exponer el origen remoto. */
public final class ResenasRepositoryFactory {
    private static ResenasRepository instancia;

    private ResenasRepositoryFactory() {
        // Fábrica estática.
    }

    /** Devuelve el repositorio compartido de reseñas, calificaciones y reportes. */
    public static synchronized ResenasRepository crear(Context context) {
        if (instancia == null) {
            Context app = context.getApplicationContext();
            instancia = new ResenasRepositoryImpl(
                    new SupabaseResenasDataSource(new ClienteSupabase(app)),
                    new PreferencesSesionStore(app),
                    Executors.newFixedThreadPool(2),
                    new MainLooperDispatcher());
        }
        return instancia;
    }
}
