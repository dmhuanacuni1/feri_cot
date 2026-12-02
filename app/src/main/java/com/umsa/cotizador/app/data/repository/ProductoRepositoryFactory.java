package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.remote.SupabaseProductoDataSource;

import java.util.concurrent.Executors;

/** Punto de composición del módulo 03: construye el repositorio real una sola vez. */
public final class ProductoRepositoryFactory {
    private static ProductoRepository instancia;

    private ProductoRepositoryFactory() {
        // Fábrica estática.
    }

    /** Devuelve el repositorio compartido por los fragments de catálogo del vendedor. */
    public static synchronized ProductoRepository crear(Context contexto) {
        if (instancia == null) {
            Context app = contexto.getApplicationContext();
            instancia = new ProductoRepositoryImpl(
                    new SupabaseProductoDataSource(new ClienteSupabase(app)),
                    new PreferencesSesionStore(app),
                    Executors.newSingleThreadExecutor(),
                    new MainLooperDispatcher());
        }
        return instancia;
    }
}
