package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Oferta de un producto dentro de un negocio en public.publicaciones (R12–R17).
 * Usa BigDecimal para respetar NUMERIC(12,2) de PostgreSQL.
 */
public final class Publicacion {
    /** Publicación visible para los compradores. */
    public static final String ESTADO_ACTIVA = "Activa";
    /** Publicación pausada por el vendedor o administrador. */
    public static final String ESTADO_SUSPENDIDA = "Suspendida";
    /** Publicación sin stock disponible. */
    public static final String ESTADO_AGOTADA = "Agotada";

    @NonNull
    private final String id;
    @NonNull
    private final String idNegocio;
    @NonNull
    private final String nombreNegocio;
    @NonNull
    private final Producto producto;
    @NonNull
    private final BigDecimal precio;
    private final int stock;
    @NonNull
    private final String estado;
    private final boolean verificado;
    @Nullable
    private final String actualizadoEn;
    @NonNull
    private final List<ImagenProducto> imagenes;

    /** Crea una publicación de catálogo vinculada a un negocio y un producto. */
    public Publicacion(@NonNull String id, @NonNull String idNegocio,
                       @NonNull String nombreNegocio, @NonNull Producto producto,
                       @NonNull BigDecimal precio, int stock, @NonNull String estado,
                       boolean verificado, @Nullable String actualizadoEn,
                       @Nullable List<ImagenProducto> imagenes) {
        this.id = id == null ? "" : id;
        this.idNegocio = idNegocio == null ? "" : idNegocio;
        this.nombreNegocio = nombreNegocio == null ? "" : nombreNegocio;
        this.producto = producto;
        this.precio = precio == null ? BigDecimal.ZERO : precio;
        this.stock = stock;
        this.estado = estado == null || estado.isEmpty() ? ESTADO_ACTIVA : estado;
        this.verificado = verificado;
        this.actualizadoEn = actualizadoEn;
        this.imagenes = imagenes == null
                ? Collections.emptyList()
                : Collections.unmodifiableList(new ArrayList<>(imagenes));
    }

    /** UUID de public.publicaciones; vacío cuando es nueva. */
    @NonNull
    public String getId() {
        return id;
    }

    /** UUID del negocio propietario. */
    @NonNull
    public String getIdNegocio() {
        return idNegocio;
    }

    /** Nombre visible del negocio propietario. */
    @NonNull
    public String getNombreNegocio() {
        return nombreNegocio;
    }

    /** Producto asociado a la publicación. */
    @NonNull
    public Producto getProducto() {
        return producto;
    }

    /** Precio unitario en bolivianos (>= 0). */
    @NonNull
    public BigDecimal getPrecio() {
        return precio;
    }

    /** Cantidad disponible (>= 0). */
    public int getStock() {
        return stock;
    }

    /** Activa, Suspendida o Agotada. */
    @NonNull
    public String getEstado() {
        return estado;
    }

    /** true cuando el administrador verificó la veracidad de la publicación. */
    public boolean isVerificado() {
        return verificado;
    }

    /** Fecha de última actualización; puede ser nula. */
    @Nullable
    public String getActualizadoEn() {
        return actualizadoEn;
    }

    /** Lista inmutable de imágenes ordenadas del producto. */
    @NonNull
    public List<ImagenProducto> getImagenes() {
        return imagenes;
    }

    /** Devuelve la ruta de la primera imagen o cadena vacía si no hay fotos. */
    @NonNull
    public String primeraRutaImagen() {
        return imagenes.isEmpty() ? "" : imagenes.get(0).getRutaStorage();
    }

    /** Indica si el estado corresponde a uno de los valores válidos del dominio. */
    public static boolean estadoValido(@Nullable String estado) {
        return ESTADO_ACTIVA.equals(estado)
                || ESTADO_SUSPENDIDA.equals(estado)
                || ESTADO_AGOTADA.equals(estado);
    }
}
