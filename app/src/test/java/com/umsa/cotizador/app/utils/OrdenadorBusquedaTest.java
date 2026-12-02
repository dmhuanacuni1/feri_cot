package com.umsa.cotizador.app.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Pruebas unitarias de ordenamiento por precio e identificación del más barato. */
public class OrdenadorBusquedaTest {
    private static ResultadoBusqueda crearResultado(String idPub, String nombreNegocio,
                                                    String precio) {
        Negocio negocio = new Negocio("neg-" + idPub, "usr", nombreNegocio, "",
                new BigDecimal("-16.4897"), new BigDecimal("-68.1193"), "Pasillo 1",
                Negocio.ESTADO_ACTIVO, null);
        Producto producto = new Producto("prod-1", "cat-1", "Ferretería", "Taladro",
                "800W", "Potencia: 800W", Producto.ESTADO_ACTIVO, null);
        Publicacion pub = new Publicacion(idPub, negocio.getId(), nombreNegocio, producto,
                new BigDecimal(precio), 3, Publicacion.ESTADO_ACTIVA, false, null,
                Collections.emptyList());
        return new ResultadoBusqueda(pub, negocio, false);
    }

    /** Ordena ascendente y marca únicamente la opción con menor precio. */
    @Test
    public void ordenaAscendenteYMarcaMasBarato() {
        List<ResultadoBusqueda> entrada = Arrays.asList(
                crearResultado("1", "Puesto B", "320.00"),
                crearResultado("2", "Puesto A", "299.00"),
                crearResultado("3", "Puesto C", "350.00"));

        List<ResultadoBusqueda> salida = OrdenadorBusqueda.ordenarYMarcarMasBarato(
                entrada, FiltroBusqueda.ORDEN_PRECIO_ASC);

        assertEquals("Puesto A", salida.get(0).getNombreNegocio());
        assertTrue(salida.get(0).isMasBarata());
        assertFalse(salida.get(1).isMasBarata());
        assertFalse(salida.get(2).isMasBarata());
    }

    /** Ordena descendente manteniendo marcada la opción más barata al final. */
    @Test
    public void ordenaDescendenteYMantieneMarcaEnElMenor() {
        List<ResultadoBusqueda> entrada = Arrays.asList(
                crearResultado("1", "Puesto B", "320.00"),
                crearResultado("2", "Puesto A", "299.00"),
                crearResultado("3", "Puesto C", "350.00"));

        List<ResultadoBusqueda> salida = OrdenadorBusqueda.ordenarYMarcarMasBarato(
                entrada, FiltroBusqueda.ORDEN_PRECIO_DESC);

        assertEquals("Puesto C", salida.get(0).getNombreNegocio());
        assertFalse(salida.get(0).isMasBarata());
        assertEquals("Puesto A", salida.get(2).getNombreNegocio());
        assertTrue(salida.get(2).isMasBarata());
    }
}
