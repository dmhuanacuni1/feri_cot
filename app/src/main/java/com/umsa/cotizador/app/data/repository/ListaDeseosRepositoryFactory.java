package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.data.ClienteSupabase;
import com.umsa.cotizador.app.data.remote.SupabaseListaDeseosDataSource;

import java.util.concurrent.Executors;

/** Punto de composición del módulo 06: construye el repositorio de lista de deseos. */
public final class ListaDeseosRepositoryFactory {
    private static ListaDeseosRepository instancia;

    private ListaDeseosRepositoryFactory() {
        // Fábrica estática.
    }

    /** Devuelve el repositorio compartido por las pantallas de búsqueda y lista de deseos. */
    public static synchronized ListaDeseosRepository crear(Context contexto) {
        if (instancia == null) {
            Context app = contexto.getApplicationContext();
            instancia = new ListaDeseosRepositoryImpl(
                    new SupabaseListaDeseosDataSource(new ClienteSupabase(app)),
                    new PreferencesListaDeseosStore(app),
                    new PreferencesSesionStore(app),
                    new WorkManagerRecordatorioScheduler(app),
                    Executors.newSingleThreadExecutor(),
                    new MainLooperDispatcher());
        }
        return instancia;
    }
}
