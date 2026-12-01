package com.umsa.cotizador.app.data.remote;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Negocio;

import java.util.List;

/** Acceso remoto a public.negocios para los puestos del vendedor (R07–R11). */
public interface NegocioDataSource {
    /** Lista los negocios pertenecientes al vendedor indicado. */
    void listar(String idUsuario, Callback<List<Negocio>> callback);

    /** Inserta un negocio asociado al vendedor indicado. */
    void crear(String idUsuario, Negocio negocio, Callback<Negocio> callback);

    /** Actualiza nombre, descripción, dirección y ubicación del negocio. */
    void actualizar(Negocio negocio, Callback<Void> callback);

    /** Elimina un negocio propio; RLS rechaza cualquier otro dueño. */
    void eliminar(String idNegocio, Callback<Void> callback);
}
