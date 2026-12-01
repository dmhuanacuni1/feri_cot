package com.umsa.cotizador.app.data.repository;

import android.os.Handler;
import android.os.Looper;

/** MainDispatcher real basado en Handler del looper principal. */
public final class MainLooperDispatcher implements MainDispatcher {
    private final Handler principal = new Handler(Looper.getMainLooper());

    @Override
    public void ejecutar(Runnable tarea) {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            tarea.run();
        } else {
            principal.post(tarea);
        }
    }
}
