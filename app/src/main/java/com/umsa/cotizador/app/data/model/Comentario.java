package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Comentario publicado por un comprador sobre precio, existencia o veracidad (Módulo 11). */
public final class Comentario {
    /** Comentario referente a coincidencia de precio publicado. */
    public static final String TIPO_PRECIO = "PRECIO";
    /** Comentario referente a stock o disponibilidad real. */
    public static final String TIPO_EXISTENCIA = "EXISTENCIA";
    /** Comentario referente a veracidad general del puesto u oferta. */
    public static final String TIPO_VERACIDAD = "VERACIDAD";

    @NonNull
    private final String id;
    @NonNull
    private final String idUsuario;
    @NonNull
    private final String idProducto;
    @Nullable
    private final String idPublicacion;
    @NonNull
    private final String texto;
    @NonNull
    private final String tipo;
    @NonNull
    private final String creadoEn;

    /** Crea un comentario validando valores nulos para uso seguro en adaptadores. */
    public Comentario(@NonNull String id, @NonNull String idUsuario, @NonNull String idProducto,
                      @Nullable String idPublicacion, @NonNull String texto,
                      @NonNull String tipo, @NonNull String creadoEn) {
        this.id = id == null ? "" : id;
        this.idUsuario = idUsuario == null ? "" : idUsuario;
        this.idProducto = idProducto == null ? "" : idProducto;
        this.idPublicacion = idPublicacion;
        this.texto = texto == null ? "" : texto;
        this.tipo = tipoValido(tipo) ? tipo : TIPO_VERACIDAD;
        this.creadoEn = creadoEn == null ? "" : creadoEn;
    }

    /** UUID del comentario. */
    @NonNull
    public String getId() {
        return id;
    }

    /** UUID del comprador autor del comentario. */
    @NonNull
    public String getIdUsuario() {
        return idUsuario;
    }

    /** UUID del producto comentado. */
    @NonNull
    public String getIdProducto() {
        return idProducto;
    }

    /** UUID opcional de la publicación asociada. */
    @Nullable
    public String getIdPublicacion() {
        return idPublicacion;
    }

    /** Contenido textual del comentario. */
    @NonNull
    public String getTexto() {
        return texto;
    }

    /** Categoría del comentario (PRECIO, EXISTENCIA o VERACIDAD). */
    @NonNull
    public String getTipo() {
        return tipo;
    }

    /** Fecha formateada de publicación. */
    @NonNull
    public String getCreadoEn() {
        return creadoEn;
    }

    /** Indica si la categoría del comentario pertenece al dominio permitido. */
    public static boolean tipoValido(@Nullable String valor) {
        return TIPO_PRECIO.equals(valor)
                || TIPO_EXISTENCIA.equals(valor)
                || TIPO_VERACIDAD.equals(valor);
    }
}
