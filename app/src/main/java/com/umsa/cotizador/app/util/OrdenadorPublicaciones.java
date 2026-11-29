package com.umsa.cotizador.app.util;

import com.umsa.cotizador.app.model.Publicacion;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Regla de negocio pura: ordenar por precio y resaltar la publicación más barata. */
public final class OrdenadorPublicaciones {
    public static final String MENOR_A_MAYOR = "MENOR_A_MAYOR";
    public static final String MAYOR_A_MENOR = "MAYOR_A_MENOR";

    private OrdenadorPublicaciones() { }

    public static List<Publicacion> ordenar(List<Publicacion> origen, String criterio) {
        List<Publicacion> resultado = new ArrayList<>(origen);
        Comparator<Publicacion> porPrecio = Comparator.comparingDouble(Publicacion::getPrecio);
        if (MAYOR_A_MENOR.equals(criterio)) {
            porPrecio = porPrecio.reversed();
        }
        resultado.sort(porPrecio.thenComparing(Publicacion::getNombreNegocio));

        double minimo = Double.POSITIVE_INFINITY;
        for (Publicacion p : resultado) {
            minimo = Math.min(minimo, p.getPrecio());
        }
        for (Publicacion p : resultado) {
            p.setMasBarata(p.getPrecio() == minimo);
        }
        return resultado;
    }
}
