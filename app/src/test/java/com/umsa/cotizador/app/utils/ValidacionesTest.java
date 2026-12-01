package com.umsa.cotizador.app.utils;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigDecimal;

/** Pruebas unitarias de validaciones de catálogo, negocios y archivos. */
public class ValidacionesTest {
    /** Acepta precios mayores o iguales a cero y rechaza nulos o negativos. */
    @Test
    public void precioValidoRespetaRestriccionSql() {
        assertTrue(Validaciones.precioValido(BigDecimal.ZERO));
        assertTrue(Validaciones.precioValido(new BigDecimal("125.50")));
        assertFalse(Validaciones.precioValido(new BigDecimal("-0.01")));
        assertFalse(Validaciones.precioValido(null));
    }

    /** Acepta stock mayor o igual a cero y rechaza valores negativos. */
    @Test
    public void stockValidoRespetaRestriccionSql() {
        assertTrue(Validaciones.stockValido(0));
        assertTrue(Validaciones.stockValido(15));
        assertFalse(Validaciones.stockValido(-1));
    }

    /** Acepta imágenes con contenido hasta 5 MB y rechaza vacías o excedidas. */
    @Test
    public void imagenValidaControlaTamanoMaximo() {
        assertTrue(Validaciones.imagenValida(new byte[]{1, 2, 3}));
        assertTrue(Validaciones.imagenValida(new byte[Validaciones.MAX_BYTES_IMAGEN]));
        assertFalse(Validaciones.imagenValida(new byte[0]));
        assertFalse(Validaciones.imagenValida(null));
        assertFalse(Validaciones.imagenValida(new byte[Validaciones.MAX_BYTES_IMAGEN + 1]));
    }

    /** Acepta rangos opcionales válidos y rechaza negativos o mínimo mayor que máximo. */
    @Test
    public void rangoPreciosValidoControlaLimites() {
        assertTrue(Validaciones.rangoPreciosValido(null, null));
        assertTrue(Validaciones.rangoPreciosValido(new BigDecimal("10"), null));
        assertTrue(Validaciones.rangoPreciosValido(null, new BigDecimal("200")));
        assertTrue(Validaciones.rangoPreciosValido(new BigDecimal("50"), new BigDecimal("50")));
        assertFalse(Validaciones.rangoPreciosValido(new BigDecimal("-1"), new BigDecimal("50")));
        assertFalse(Validaciones.rangoPreciosValido(new BigDecimal("300"), new BigDecimal("100")));
    }
}
