package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;

/**
 * Marcador geográfico de un negocio activo que ofrece el producto buscado (R30–R33).
 */
public final class MarcadorPuesto {
    @NonNull
    private final Publicacion publicacion;
    @NonNull
    private final Negocio negocio;

    /** Crea el marcador vinculando la publicación y los datos geográficos del negocio. */
    public MarcadorPuesto(@NonNull Publicacion publicacion, @NonNull Negocio negocio) {
        this.publicacion = publicacion;
        this.negocio = negocio;
    }

    /** Publicación asociada (útil para agregar directamente a la Lista de Deseos). */
    @NonNull
    public Publicacion getPublicacion() {
        return publicacion;
    }

    /** Negocio propietario con coordenadas y referencia escrita. */
    @NonNull
    public Negocio getNegocio() {
        return negocio;
    }

    /** Nombre del puesto mostrado en el marcador. */
    @NonNull
    public String getNombreNegocio() {
        return negocio.getNombre();
    }

    /** Dirección o referencia escrita (calle, pasillo, puesto). */
    @Nullable
    public String getDireccion() {
        return negocio.getDireccion();
    }

    /** Nombre del producto ofrecido. */
    @NonNull
    public String getNombreProducto() {
        return publicacion.getProducto().getNombre();
    }

    /** Precio en bolivianos. */
    @NonNull
    public BigDecimal getPrecio() {
        return publicacion.getPrecio();
    }

    /** Latitud geográfica para el mapa. */
    public double getLatitud() {
        return negocio.latitudDouble();
    }

    /** Longitud geográfica para el mapa. */
    public double getLongitud() {
        return negocio.longitudDouble();
    }
}
