package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;

/** Imagen vinculada a un producto en Supabase Storage (R12–R17). */
public final class ImagenProducto {
    @NonNull
    private final String id;
    @NonNull
    private final String idProducto;
    @NonNull
    private final String rutaStorage;
    private final int orden;

    /** Crea una referencia de imagen en Supabase Storage. */
    public ImagenProducto(@NonNull String id, @NonNull String idProducto,
                          @NonNull String rutaStorage, int orden) {
        this.id = id == null ? "" : id;
        this.idProducto = idProducto == null ? "" : idProducto;
        this.rutaStorage = rutaStorage == null ? "" : rutaStorage;
        this.orden = Math.max(0, orden);
    }

    /** UUID de public.imagenes_producto. */
    @NonNull
    public String getId() {
        return id;
    }

    /** UUID del producto propietario. */
    @NonNull
    public String getIdProducto() {
        return idProducto;
    }

    /** Ruta dentro del bucket público productos o URL completa. */
    @NonNull
    public String getRutaStorage() {
        return rutaStorage;
    }

    /** Posición de visualización de la imagen. */
    public int getOrden() {
        return orden;
    }

    /** Construye la URL HTTPS pública del objeto en el bucket productos. */
    @NonNull
    public String urlPublica(@NonNull String supabaseUrl) {
        if (rutaStorage.startsWith("https://") || rutaStorage.startsWith("http://")) {
            return rutaStorage;
        }
        if (rutaStorage.isEmpty() || supabaseUrl == null || supabaseUrl.isEmpty()) {
            return "";
        }
        return supabaseUrl + "/storage/v1/object/public/productos/" + rutaStorage;
    }
}
