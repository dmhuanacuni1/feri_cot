package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;

/** Datos binarios de una foto lista para subirse a Supabase Storage. */
public final class ImagenSubida {
    @NonNull
    private final byte[] datos;
    @NonNull
    private final String mimeType;

    /** Crea el contenedor de imagen comprimida para el repositorio. */
    public ImagenSubida(@NonNull byte[] datos, @NonNull String mimeType) {
        this.datos = datos == null ? new byte[0] : datos.clone();
        this.mimeType = mimeType == null || mimeType.trim().isEmpty() ? "image/jpeg" : mimeType;
    }

    /** Copia defensiva de los bytes de la imagen. */
    @NonNull
    public byte[] getDatos() {
        return datos.clone();
    }

    /** Tipo MIME (por defecto image/jpeg). */
    @NonNull
    public String getMimeType() {
        return mimeType;
    }
}
