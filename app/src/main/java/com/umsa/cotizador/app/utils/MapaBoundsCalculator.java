package com.umsa.cotizador.app.utils;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.umsa.cotizador.app.data.model.MarcadorPuesto;

import java.math.BigDecimal;
import java.util.List;

/** Calcula límites geográficos para ajustar la cámara del mapa a todos los marcadores (R32). */
public final class MapaBoundsCalculator {
    /** Rectángulo geográfico envolvente de un conjunto de marcadores. */
    public static final class Limites {
        private final double norte;
        private final double sur;
        private final double este;
        private final double oeste;

        /** Crea el rectángulo envolvente con sus cuatro coordenadas extremas. */
        public Limites(double norte, double sur, double este, double oeste) {
            this.norte = norte;
            this.sur = sur;
            this.este = este;
            this.oeste = oeste;
        }

        /** Latitud máxima (borde norte). */
        public double getNorte() {
            return norte;
        }

        /** Latitud mínima (borde sur). */
        public double getSur() {
            return sur;
        }

        /** Longitud máxima (borde este). */
        public double getEste() {
            return este;
        }

        /** Longitud mínima (borde oeste). */
        public double getOeste() {
            return oeste;
        }
    }

    private MapaBoundsCalculator() {
        // Utilitario.
    }

    /** Valida si un par de coordenadas es válido y distinto del origen nulo (0,0). */
    public static boolean coordenadaMostrable(@Nullable BigDecimal latitud,
                                              @Nullable BigDecimal longitud) {
        if (!Validaciones.latitudValida(latitud) || !Validaciones.longitudValida(longitud)) {
            return false;
        }
        return latitud.compareTo(BigDecimal.ZERO) != 0
                || longitud.compareTo(BigDecimal.ZERO) != 0;
    }

    /** Calcula los límites norte/sur/este/oeste para encuadrar todos los marcadores. */
    @Nullable
    public static Limites calcular(@Nullable List<MarcadorPuesto> marcadores) {
        if (marcadores == null || marcadores.isEmpty()) {
            return null;
        }
        double norte = -90.0;
        double sur = 90.0;
        double este = -180.0;
        double oeste = 180.0;
        for (MarcadorPuesto marcador : marcadores) {
            double lat = marcador.getLatitud();
            double lng = marcador.getLongitud();
            norte = Math.max(norte, lat);
            sur = Math.min(sur, lat);
            este = Math.max(este, lng);
            oeste = Math.min(oeste, lng);
        }
        return new Limites(norte, sur, este, oeste);
    }

    /** Verifica si el nombre del mapa tiene al menos un marcador para encuadrar. */
    public static boolean requiereBoundingBox(@NonNull List<MarcadorPuesto> marcadores) {
        return marcadores.size() > 1;
    }
}
