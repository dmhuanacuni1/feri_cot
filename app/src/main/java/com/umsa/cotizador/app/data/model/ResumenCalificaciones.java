package com.umsa.cotizador.app.data.model;

/** Resumen agregado de calificaciones de un producto junto con el voto del usuario actual. */
public final class ResumenCalificaciones {
    private final double promedio;
    private final int totalVotos;
    private final int miPuntaje;

    /** Crea el resumen con promedio (0..5), cantidad total de votos y voto propio. */
    public ResumenCalificaciones(double promedio, int totalVotos, int miPuntaje) {
        this.promedio = promedio;
        this.totalVotos = totalVotos;
        this.miPuntaje = miPuntaje;
    }

    /** Promedio aritmético de calificaciones (0 cuando no existen votos). */
    public double getPromedio() {
        return promedio;
    }

    /** Cantidad total de compradores que calificaron el producto. */
    public int getTotalVotos() {
        return totalVotos;
    }

    /** Calificación actual del usuario autenticado (1..5, o 0 si aún no calificó). */
    public int getMiPuntaje() {
        return miPuntaje;
    }
}
