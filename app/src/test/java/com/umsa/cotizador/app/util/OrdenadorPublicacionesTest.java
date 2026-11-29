package com.umsa.cotizador.app.util;

import com.umsa.cotizador.app.model.Publicacion;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class OrdenadorPublicacionesTest {
    private Publicacion publicacion(String id, double precio) {
        return new Publicacion(id, "p1", "Audífonos", "Electrónica", "Bluetooth",
                "n" + id, "Puesto " + id, "Referencia", -16.5, -68.15, "Pasillo 1", precio, 5);
    }

    @Test
    public void ordenaDeMenorAMayorYResaltaElMasBarato() {
        List<Publicacion> entrada = Arrays.asList(publicacion("a", 75), publicacion("b", 60), publicacion("c", 80));
        List<Publicacion> salida = OrdenadorPublicaciones.ordenar(entrada, OrdenadorPublicaciones.MENOR_A_MAYOR);
        assertEquals("b", salida.get(0).getId());
        assertTrue(salida.get(0).isMasBarata());
        assertTrue(!salida.get(1).isMasBarata());
    }

    @Test
    public void ordenaDeMayorAMenorPeroSigueResaltandoElPrecioMinimo() {
        List<Publicacion> entrada = Arrays.asList(publicacion("a", 75), publicacion("b", 60), publicacion("c", 80));
        List<Publicacion> salida = OrdenadorPublicaciones.ordenar(entrada, OrdenadorPublicaciones.MAYOR_A_MENOR);
        assertEquals("c", salida.get(0).getId());
        assertTrue(salida.get(2).isMasBarata());
    }
}
