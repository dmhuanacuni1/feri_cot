package com.umsa.cotizador.app.data.remote;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;

import java.util.List;

/** Acceso remoto público para comparar precios de un producto entre puestos (R22–R25). */
public interface ComparacionDataSource {
    /** Obtiene las publicaciones activas del producto indicado para comparar precios. */
    void compararProducto(String idProducto, String nombreProducto,
                          Callback<List<ResultadoBusqueda>> callback);
}
