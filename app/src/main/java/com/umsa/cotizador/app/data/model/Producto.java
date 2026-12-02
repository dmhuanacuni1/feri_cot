package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Producto del catálogo en public.productos (R12–R17). */
public final class Producto {
    /** Estado activo visible en el catálogo. */
    public static final String ESTADO_ACTIVO = "Activo";
    /** Estado inactivo oculto para compradores. */
    public static final String ESTADO_INACTIVO = "Inactivo";

    @NonNull
    private final String id;
    @Nullable
    private final String idCategoria;
    @Nullable
    private final String nombreCategoria;
    @NonNull
    private final String nombre;
    @Nullable
    private final String descripcion;
    @NonNull
    private final String especificaciones;
    @NonNull
    private final String estado;
    @Nullable
    private final String creadoEn;

    /** Crea un producto con sus datos de catálogo y especificaciones. */
    public Producto(@NonNull String id, @Nullable String idCategoria,
                    @Nullable String nombreCategoria, @NonNull String nombre,
                    @Nullable String descripcion, @NonNull String especificaciones,
                    @NonNull String estado, @Nullable String creadoEn) {
        this.id = id == null ? "" : id;
        this.idCategoria = idCategoria;
        this.nombreCategoria = nombreCategoria;
        this.nombre = nombre == null ? "" : nombre;
        this.descripcion = descripcion;
        this.especificaciones = especificaciones == null ? "" : especificaciones;
        this.estado = estado == null || estado.isEmpty() ? ESTADO_ACTIVO : estado;
        this.creadoEn = creadoEn;
    }

    /** UUID de public.productos; vacío antes de guardarse. */
    @NonNull
    public String getId() {
        return id;
    }

    /** UUID de la categoría asociada; puede ser nulo. */
    @Nullable
    public String getIdCategoria() {
        return idCategoria;
    }

    /** Nombre de la categoría para mostrar en la UI. */
    @Nullable
    public String getNombreCategoria() {
        return nombreCategoria;
    }

    /** Nombre comercial del producto. */
    @NonNull
    public String getNombre() {
        return nombre;
    }

    /** Descripción general del producto. */
    @Nullable
    public String getDescripcion() {
        return descripcion;
    }

    /** Especificaciones técnicas serializadas como texto legible. */
    @NonNull
    public String getEspecificaciones() {
        return especificaciones;
    }

    /** Activo o Inactivo. */
    @NonNull
    public String getEstado() {
        return estado;
    }

    /** Marca temporal de creación; puede ser nula. */
    @Nullable
    public String getCreadoEn() {
        return creadoEn;
    }
}
