package com.umsa.cotizador.app.utils;

import static org.junit.Assert.assertEquals;

import com.umsa.cotizador.app.data.model.ResumenCalificaciones;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

/** Pruebas unitarias de cálculo agregado de calificaciones (Módulo 11). */
public class CalculadoraCalificacionesTest {
    /** Calcula el promedio a un decimal ignorando puntajes fuera de rango. */
    @Test
    public void calcularPromediaPuntajesValidos() {
        ResumenCalificaciones res = CalculadoraCalificaciones.calcular(
                Arrays.asList(5, 4, 4, 0, 7, null), 4);

        assertEquals(4.3, res.getPromedio(), 0.01);
        assertEquals(3, res.getTotalVotos());
        assertEquals(4, res.getMiPuntaje());
    }

    /** Lista vacía o nula devuelve ceros sin lanzar excepciones. */
    @Test
    public void calcularSinVotosDevuelveCero() {
        ResumenCalificaciones vacio = CalculadoraCalificaciones.calcular(
                Collections.emptyList(), 9);

        assertEquals(0.0, vacio.getPromedio(), 0.001);
        assertEquals(0, vacio.getTotalVotos());
        assertEquals(0, vacio.getMiPuntaje());
    }
}
