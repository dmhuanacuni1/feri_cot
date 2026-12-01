package com.umsa.cotizador.app.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Ordena los resultados de búsqueda por precio e identifica la opción más barata (R20). */
public final class OrdenadorBusqueda {
    private OrdenadorBusqueda() {
        // Utilitario.
    }

    /**
     * Ordena una lista de resultados por precio ascendente o descendente y marca
     * como {@code masBarata} a las opciones que igualan el precio mínimo.
     */
    @NonNull
    public static List<ResultadoBusqueda> ordenarYMarcarMasBarato(
            @Nullable List<ResultadoBusqueda> origen, @Nullable String orden) {
        if (origen == null || origen.isEmpty()) {
            return Collections.emptyList();
        }
        List<ResultadoBusqueda> copia = new ArrayList<>(origen);
        Comparator<ResultadoBusqueda> comparador = Comparator
                .comparing(ResultadoBusqueda::getPrecio);
        if (FiltroBusqueda.ORDEN_PRECIO_DESC.equals(orden)) {
            comparador = comparador.reversed();
        }
        copia.sort(comparador.thenComparing(ResultadoBusqueda::getNombreNegocio));

        BigDecimal minimo = null;
        for (ResultadoBusqueda item : copia) {
            if (minimo == null || item.getPrecio().compareTo(minimo) < 0) {
                minimo = item.getPrecio();
            }
        }
        List<ResultadoBusqueda> resultado = new ArrayList<>(copia.size());
        for (ResultadoBusqueda item : copia) {
            boolean esMinimo = minimo != null && item.getPrecio().compareTo(minimo) == 0;
            resultado.add(item.conMasBarata(esMinimo));
        }
        return resultado;
    }
}
