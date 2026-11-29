package com.umsa.cotizador.app.data;

/** Contrato simple de callback para no depender de APIs de Java 8 en la capa de datos. */
public interface Callback<T> {
    void onExito(T dato);
    void onError(String mensaje);
}
