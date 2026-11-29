package com.umsa.cotizador.app.worker;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.umsa.cotizador.app.data.ContadorCotizaciones;
import com.umsa.cotizador.app.data.Notificador;

/** WorkManager dispara la notificación pasadas 24 h si el usuario sigue anónimo. */
public final class RecordatorioLoginWorker extends Worker {
    public RecordatorioLoginWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context c = getApplicationContext();
        if (ContadorCotizaciones.getConteo(c) > 0 && ContadorCotizaciones.paso24Horas(c)) {
            Notificador.mostrar(c);
        }
        return Result.success();
    }
}
