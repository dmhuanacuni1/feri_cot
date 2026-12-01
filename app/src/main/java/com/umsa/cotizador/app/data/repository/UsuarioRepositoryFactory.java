package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.data.remote.Auth0AuthDataSource;
import com.umsa.cotizador.app.data.remote.SupabaseUsuarioDataSource;

import java.util.concurrent.Executors;

/** Punto de composición del módulo 01: construye el repositorio real una sola vez. */
public final class UsuarioRepositoryFactory {
    private static UsuarioRepository instancia;

    private UsuarioRepositoryFactory() {
        // Fábrica estática.
    }

    /** Devuelve el repositorio compartido por los fragments de autenticación. */
    public static synchronized UsuarioRepository crear(Context contexto) {
        if (instancia == null) {
            Context app = contexto.getApplicationContext();
            instancia = new UsuarioRepositoryImpl(
                    new Auth0AuthDataSource(),
                    new SupabaseUsuarioDataSource(app),
                    new PreferencesSesionStore(app),
                    Executors.newSingleThreadExecutor(),
                    new MainLooperDispatcher());
        }
        return instancia;
    }
}
