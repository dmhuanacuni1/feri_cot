package com.umsa.cotizador.app.utils;

import androidx.annotation.Nullable;

import com.umsa.cotizador.app.data.model.ResumenCalificaciones;

import java.util.List;

/** Calcula el promedio y conteo de calificaciones sin dependencias de Android. */
public final class CalculadoraCalificaciones {
    private static final int MIN_PUNTAJE = 1;
    private static final int MAX_PUNTAJE = 5;

    private CalculadoraCalificaciones() {
        // Utilitario.
    }

    /** Calcula promedio redondeado a un decimal a partir de los puntajes válidos (1..5). */
    public static ResumenCalificaciones calcular(@Nullable List<Integer> puntajes, int miPuntaje) {
        if (puntajes == null || puntajes.isEmpty()) {
            return new ResumenCalificaciones(0.0, 0, normalizarMiPuntaje(miPuntaje));
        }
        int suma = 0;
        int validos = 0;
        for (Integer p : puntajes) {
            if (p != null && p >= MIN_PUNTAJE && p <= MAX_PUNTAJE) {
                suma += p;
                validos++;
            }
        }
        if (validos == 0) {
            return new ResumenCalificaciones(0.0, 0, normalizarMiPuntaje(miPuntaje));
        }
        double promedio = Math.round((suma * 10.0) / validos) / 10.0;
        return new ResumenCalificaciones(promedio, validos, normalizarMiPuntaje(miPuntaje));
    }

    private static int normalizarMiPuntaje(int puntaje) {
        if (puntaje < MIN_PUNTAJE || puntaje > MAX_PUNTAJE) {
            return 0;
        }
        return puntaje;
    }
}
