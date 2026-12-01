package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;

/** Parámetros de búsqueda, filtros opcionales y orden de precio (R18–R21). */
public final class FiltroBusqueda {
    /** Orden ascendente por precio (opción más barata primero). */
    public static final String ORDEN_PRECIO_ASC = "asc";
    /** Orden descendente por precio. */
    public static final String ORDEN_PRECIO_DESC = "desc";
    /** Tamaño de página por defecto para consultas rápidas. */
    public static final int LIMITE_DEFECTO = 20;

    @NonNull
    private final String texto;
    @Nullable
    private final String idCategoria;
    @Nullable
    private final BigDecimal precioMinimo;
    @Nullable
    private final BigDecimal precioMaximo;
    @NonNull
    private final String orden;
    private final int limite;
    private final int desplazamiento;

    /** Crea el filtro de búsqueda con sus valores opcionales normalizados. */
    public FiltroBusqueda(@Nullable String texto, @Nullable String idCategoria,
                          @Nullable BigDecimal precioMinimo, @Nullable BigDecimal precioMaximo,
                          @Nullable String orden, int limite, int desplazamiento) {
        this.texto = texto == null ? "" : texto.trim();
        this.idCategoria = idCategoria == null || idCategoria.trim().isEmpty()
                ? null : idCategoria.trim();
        this.precioMinimo = precioMinimo;
        this.precioMaximo = precioMaximo;
        this.orden = ORDEN_PRECIO_DESC.equals(orden) ? ORDEN_PRECIO_DESC : ORDEN_PRECIO_ASC;
        this.limite = limite > 0 ? limite : LIMITE_DEFECTO;
        this.desplazamiento = Math.max(0, desplazamiento);
    }

    /** Texto de búsqueda ingresado por el comprador. */
    @NonNull
    public String getTexto() {
        return texto;
    }

    /** UUID de la categoría filtrada; nulo si incluye todas. */
    @Nullable
    public String getIdCategoria() {
        return idCategoria;
    }

    /** Precio mínimo opcional en bolivianos. */
    @Nullable
    public BigDecimal getPrecioMinimo() {
        return precioMinimo;
    }

    /** Precio máximo opcional en bolivianos. */
    @Nullable
    public BigDecimal getPrecioMaximo() {
        return precioMaximo;
    }

    /** Dirección del orden por precio: {@code asc} o {@code desc}. */
    @NonNull
    public String getOrden() {
        return orden;
    }

    /** Máximo de registros por página. */
    public int getLimite() {
        return limite;
    }

    /** Desplazamiento (offset) de paginación. */
    public int getDesplazamiento() {
        return desplazamiento;
    }
}
