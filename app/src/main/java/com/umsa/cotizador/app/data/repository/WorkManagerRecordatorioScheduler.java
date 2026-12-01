package com.umsa.cotizador.app.data.repository;

import android.content.Context;

import com.umsa.cotizador.app.workers.RecordatorioWorker;

/** Implementación de RecordatorioScheduler respaldada por WorkManager. */
public final class WorkManagerRecordatorioScheduler implements RecordatorioScheduler {
    private final Context contexto;

    /** Crea el programador con el contexto de la aplicación. */
    public WorkManagerRecordatorioScheduler(Context context) {
        this.contexto = context.getApplicationContext();
    }

    @Override
    public void programar24Horas() {
        RecordatorioWorker.programar24Horas(contexto);
    }

    @Override
    public void notificarLimiteAlcanzado() {
        RecordatorioWorker.notificarLimiteAlcanzado(contexto);
    }
}
