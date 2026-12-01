package com.umsa.cotizador.app.data.remote;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;

import java.util.List;

/** Acceso remoto público para obtener las ubicaciones de puestos con un producto (R30–R33). */
public interface MapaDataSource {
    /** Consulta los puestos activos con publicaciones activas del producto indicado. */
    void obtenerPuestosConProducto(String idProducto, String nombreProducto,
                                   Callback<List<ResultadoBusqueda>> callback);
}
