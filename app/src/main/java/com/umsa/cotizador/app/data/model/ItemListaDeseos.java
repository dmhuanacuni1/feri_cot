package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;

import java.math.BigDecimal;

/** Ítem dentro de la lista de deseos y cotización estimada (R26–R29). */
public final class ItemListaDeseos {
    /** Cantidad mínima permitida por ítem. */
    public static final int MIN_CANTIDAD = 1;
    /** Cantidad máxima permitida por ítem. */
    public static final int MAX_CANTIDAD = 99;

    @NonNull
    private final String idPublicacion;
    @NonNull
    private final String nombreProducto;
    @NonNull
    private final String nombreNegocio;
    @NonNull
    private final BigDecimal precioUnitario;
    private final int cantidad;

    /** Crea un ítem con cantidad acotada entre 1 y 99. */
    public ItemListaDeseos(@NonNull String idPublicacion, @NonNull String nombreProducto,
                           @NonNull String nombreNegocio, @NonNull BigDecimal precioUnitario,
                           int cantidad) {
        this.idPublicacion = idPublicacion == null ? "" : idPublicacion;
        this.nombreProducto = nombreProducto == null ? "" : nombreProducto;
        this.nombreNegocio = nombreNegocio == null ? "" : nombreNegocio;
        this.precioUnitario = precioUnitario == null || precioUnitario.compareTo(BigDecimal.ZERO) < 0
                ? BigDecimal.ZERO : precioUnitario;
        this.cantidad = Math.max(MIN_CANTIDAD, Math.min(MAX_CANTIDAD, cantidad));
    }

    /** UUID de la publicación cotizada. */
    @NonNull
    public String getIdPublicacion() {
        return idPublicacion;
    }

    /** Nombre del producto. */
    @NonNull
    public String getNombreProducto() {
        return nombreProducto;
    }

    /** Nombre del puesto vendedor. */
    @NonNull
    public String getNombreNegocio() {
        return nombreNegocio;
    }

    /** Precio unitario en bolivianos. */
    @NonNull
    public BigDecimal getPrecioUnitario() {
        return precioUnitario;
    }

    /** Cantidad solicitada (> 0). */
    public int getCantidad() {
        return cantidad;
    }

    /** Subtotal calculado como precioUnitario * cantidad. */
    @NonNull
    public BigDecimal getSubtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }

    /** Devuelve una copia del ítem con la nueva cantidad acotada. */
    @NonNull
    public ItemListaDeseos conCantidad(int nuevaCantidad) {
        return new ItemListaDeseos(idPublicacion, nombreProducto, nombreNegocio,
                precioUnitario, nuevaCantidad);
    }
}
