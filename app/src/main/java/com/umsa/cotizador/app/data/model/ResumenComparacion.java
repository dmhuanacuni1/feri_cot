package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Resumen de comparación de precios de un producto entre puestos activos (R22–R25).
 */
public final class ResumenComparacion {
    @NonNull
    private final String nombreProducto;
    @NonNull
    private final List<ResultadoBusqueda> ofertas;
    @NonNull
    private final BigDecimal precioMinimo;
    @NonNull
    private final BigDecimal precioMaximo;
    @NonNull
    private final BigDecimal ahorroMaximo;

    /** Crea el resumen comparativo con ofertas ya ordenadas y métricas de precio. */
    public ResumenComparacion(@NonNull String nombreProducto,
                              @NonNull List<ResultadoBusqueda> ofertas,
                              @NonNull BigDecimal precioMinimo,
                              @NonNull BigDecimal precioMaximo,
                              @NonNull BigDecimal ahorroMaximo) {
        this.nombreProducto = nombreProducto == null ? "" : nombreProducto;
        this.ofertas = ofertas == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(ofertas));
        this.precioMinimo = precioMinimo == null ? BigDecimal.ZERO : precioMinimo;
        this.precioMaximo = precioMaximo == null ? BigDecimal.ZERO : precioMaximo;
        this.ahorroMaximo = ahorroMaximo == null ? BigDecimal.ZERO : ahorroMaximo;
    }

    /** Nombre del producto comparado. */
    @NonNull
    public String getNombreProducto() {
        return nombreProducto;
    }

    /** Lista ordenada de ofertas con la opción más barata marcada. */
    @NonNull
    public List<ResultadoBusqueda> getOfertas() {
        return ofertas;
    }

    /** Precio más bajo encontrado entre los puestos. */
    @NonNull
    public BigDecimal getPrecioMinimo() {
        return precioMinimo;
    }

    /** Precio más alto encontrado entre los puestos. */
    @NonNull
    public BigDecimal getPrecioMaximo() {
        return precioMaximo;
    }

    /** Diferencia entre el precio máximo y el mínimo. */
    @NonNull
    public BigDecimal getAhorroMaximo() {
        return ahorroMaximo;
    }

    /** Cantidad total de puestos que ofrecen el producto. */
    public int getTotalPuestos() {
        return ofertas.size();
    }

    /** true cuando existe diferencia de precios entre puestos. */
    public boolean hayAhorro() {
        return ahorroMaximo.compareTo(BigDecimal.ZERO) > 0;
    }
}
