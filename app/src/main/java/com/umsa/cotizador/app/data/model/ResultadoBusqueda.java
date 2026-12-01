package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;

import java.math.BigDecimal;

/**
 * Resultado de búsqueda del comprador: publicación activa junto con los datos
 * de su negocio y el indicador de opción más barata (R18–R21).
 */
public final class ResultadoBusqueda {
    @NonNull
    private final Publicacion publicacion;
    @NonNull
    private final Negocio negocio;
    private final boolean masBarata;

    /** Crea un resultado combinando publicación activa, negocio e indicador de menor precio. */
    public ResultadoBusqueda(@NonNull Publicacion publicacion, @NonNull Negocio negocio,
                             boolean masBarata) {
        this.publicacion = publicacion;
        this.negocio = negocio;
        this.masBarata = masBarata;
    }

    /** Publicación activa con producto, categoría, precio, stock e imágenes. */
    @NonNull
    public Publicacion getPublicacion() {
        return publicacion;
    }

    /** Negocio activo propietario de la publicación. */
    @NonNull
    public Negocio getNegocio() {
        return negocio;
    }

    /** true cuando este resultado tiene el precio más bajo del conjunto actual. */
    public boolean isMasBarata() {
        return masBarata;
    }

    /** Devuelve una copia con la marca de opción más barata actualizada. */
    @NonNull
    public ResultadoBusqueda conMasBarata(boolean esMasBarata) {
        return new ResultadoBusqueda(publicacion, negocio, esMasBarata);
    }

    /** Precio unitario de la publicación. */
    @NonNull
    public BigDecimal getPrecio() {
        return publicacion.getPrecio();
    }

    /** Nombre del producto publicado. */
    @NonNull
    public String getNombreProducto() {
        return publicacion.getProducto().getNombre();
    }

    /** Nombre del negocio vendedor. */
    @NonNull
    public String getNombreNegocio() {
        return negocio.getNombre();
    }
}
