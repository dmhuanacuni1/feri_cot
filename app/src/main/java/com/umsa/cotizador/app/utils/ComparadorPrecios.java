package com.umsa.cotizador.app.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenComparacion;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/** Calcula el resumen comparativo de precios y el ahorro entre puestos (R22–R25). */
public final class ComparadorPrecios {
    private ComparadorPrecios() {
        // Utilitario.
    }

    /**
     * Ordena las ofertas por precio, marca la opción más barata y calcula
     * mínimo, máximo y ahorro máximo.
     */
    @NonNull
    public static ResumenComparacion resumir(@Nullable String nombreProducto,
                                             @Nullable List<ResultadoBusqueda> ofertas,
                                             @Nullable String orden) {
        List<ResultadoBusqueda> ordenadas = OrdenadorBusqueda.ordenarYMarcarMasBarato(
                ofertas, orden);
        if (ordenadas.isEmpty()) {
            return new ResumenComparacion(
                    nombreProducto == null ? "" : nombreProducto,
                    Collections.emptyList(),
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    BigDecimal.ZERO);
        }

        BigDecimal minimo = null;
        BigDecimal maximo = null;
        for (ResultadoBusqueda item : ordenadas) {
            BigDecimal precio = item.getPrecio();
            if (minimo == null || precio.compareTo(minimo) < 0) {
                minimo = precio;
            }
            if (maximo == null || precio.compareTo(maximo) > 0) {
                maximo = precio;
            }
        }
        String titulo = nombreProducto == null || nombreProducto.trim().isEmpty()
                ? ordenadas.get(0).getNombreProducto()
                : nombreProducto.trim();
        BigDecimal ahorro = maximo.subtract(minimo);
        return new ResumenComparacion(titulo, ordenadas, minimo, maximo, ahorro);
    }
}
