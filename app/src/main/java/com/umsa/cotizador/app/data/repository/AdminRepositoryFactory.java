package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.remote.SupabaseAdminDataSource;

import java.util.concurrent.Executors;

/** Punto de composición del módulo 08: construye el repositorio de administración. */
public final class AdminRepositoryFactory {
    private static AdminRepository instancia;

    private AdminRepositoryFactory() {
        // Fábrica estática.
    }

    /** Devuelve el repositorio compartido por el panel de administración. */
    public static synchronized AdminRepository crear(Context contexto) {
        if (instancia == null) {
            Context app = contexto.getApplicationContext();
            instancia = new AdminRepositoryImpl(
                    new SupabaseAdminDataSource(new ClienteSupabase(app)),
                    new PreferencesSesionStore(app),
                    Executors.newSingleThreadExecutor(),
                    new MainLooperDispatcher());
        }
        return instancia;
    }
}
