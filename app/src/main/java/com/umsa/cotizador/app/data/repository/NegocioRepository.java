package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Negocio;

import java.util.List;

/** Casos de uso de negocios y puestos del vendedor (R07–R11). */
public interface NegocioRepository {
    /** Lista los negocios del vendedor con sesión activa. */
    void listarPropios(Callback<List<Negocio>> callback);

    /** Registra un negocio nuevo con el vendedor de la sesión. */
    void crear(Negocio negocio, Callback<Negocio> callback);

    /** Edita nombre, descripción, dirección y ubicación de un negocio propio. */
    void actualizar(Negocio negocio, Callback<Void> callback);

    /** Elimina un negocio propio. */
    void eliminar(String idNegocio, Callback<Void> callback);

    /** true cuando el rol de la sesión permite gestionar negocios. */
    boolean puedeGestionar();
}
