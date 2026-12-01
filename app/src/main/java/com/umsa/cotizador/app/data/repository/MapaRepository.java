package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.MarcadorPuesto;

import java.util.List;

/** Casos de uso del mapa de ubicación geográfica de puestos (R30–R33). */
public interface MapaRepository {
    /** Obtiene únicamente los marcadores de puestos activos que ofrecen el producto. */
    void cargarMarcadores(String idProducto, String nombreProducto,
                          Callback<List<MarcadorPuesto>> callback);
}
