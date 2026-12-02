package com.umsa.cotizador.app.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenComparacion;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

/** Pruebas unitarias del resumen comparativo de precios y ahorro (R22–R25). */
public class ComparadorPreciosTest {
    private static ResultadoBusqueda oferta(String idPub, String negocioNombre, String precio) {
        Negocio negocio = new Negocio("neg-" + idPub, "usr", negocioNombre, "",
                BigDecimal.ZERO, BigDecimal.ZERO, "Pasillo 1", Negocio.ESTADO_ACTIVO, null);
        Producto producto = new Producto("prod-1", "cat-1", "Ferretería", "Taladro 800W",
                "Percutor", "800W", Producto.ESTADO_ACTIVO, null);
        Publicacion pub = new Publicacion(idPub, negocio.getId(), negocioNombre, producto,
                new BigDecimal(precio), 5, Publicacion.ESTADO_ACTIVA, false, null,
                Collections.emptyList());
        return new ResultadoBusqueda(pub, negocio, false);
    }

    /** Calcula mínimo, máximo, ahorro y marca el puesto más barato. */
    @Test
    public void resumeOfertasConAhorroYMuestraMasBarato() {
        ResumenComparacion resumen = ComparadorPrecios.resumir(
                "Taladro 800W",
                Arrays.asList(
                        oferta("1", "Puesto B", "320.00"),
                        oferta("2", "Puesto A", "299.00"),
                        oferta("3", "Puesto C", "349.50")),
                FiltroBusqueda.ORDEN_PRECIO_ASC);

        assertEquals("Taladro 800W", resumen.getNombreProducto());
        assertEquals(3, resumen.getTotalPuestos());
        assertEquals(new BigDecimal("299.00"), resumen.getPrecioMinimo());
        assertEquals(new BigDecimal("349.50"), resumen.getPrecioMaximo());
        assertEquals(new BigDecimal("50.50"), resumen.getAhorroMaximo());
        assertTrue(resumen.hayAhorro());
        assertTrue(resumen.getOfertas().get(0).isMasBarata());
        assertFalse(resumen.getOfertas().get(1).isMasBarata());
    }

    /** Sin ofertas devuelve métricas en cero sin ahorro. */
    @Test
    public void sinOfertasDevuelveResumenVacio() {
        ResumenComparacion resumen = ComparadorPrecios.resumir(
                "Taladro", Collections.emptyList(), FiltroBusqueda.ORDEN_PRECIO_ASC);

        assertEquals(0, resumen.getTotalPuestos());
        assertEquals(BigDecimal.ZERO, resumen.getPrecioMinimo());
        assertEquals(BigDecimal.ZERO, resumen.getAhorroMaximo());
        assertFalse(resumen.hayAhorro());
    }
}
