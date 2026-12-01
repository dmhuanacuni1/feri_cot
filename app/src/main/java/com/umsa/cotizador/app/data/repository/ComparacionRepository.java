package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.ResumenComparacion;

/** Casos de uso de comparación de precios entre puestos activos (R22–R25). */
public interface ComparacionRepository {
    /** Compara las ofertas de un producto y devuelve el resumen ordenado. */
    void comparar(String idProducto, String nombreProducto, String orden,
                  Callback<ResumenComparacion> callback);
}
