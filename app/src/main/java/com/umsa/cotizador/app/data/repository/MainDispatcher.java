package com.umsa.cotizador.app.data.repository;

/** Publica resultados en el hilo principal sin acoplar el repositorio a Android. */
public interface MainDispatcher {
    /** Ejecuta la tarea en el hilo principal de la interfaz. */
    void ejecutar(Runnable tarea);
}
