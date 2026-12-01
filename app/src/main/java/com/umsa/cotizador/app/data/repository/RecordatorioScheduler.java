package com.umsa.cotizador.app.data.repository;

/** Abstracción para programar notificaciones locales sin acoplar el repositorio a Android. */
public interface RecordatorioScheduler {
    /** Programa la notificación local a las 24 horas de la primera cotización anónima. */
    void programar24Horas();

    /** Dispara la notificación local al alcanzar las 3 cotizaciones anónimas. */
    void notificarLimiteAlcanzado();
}
