package com.umsa.cotizador.app.utils;

import java.math.BigDecimal;

/** Validaciones compartidas de usuarios, negocios y catálogo (R01–R17). */
public final class Validaciones {
    private Validaciones() {
        // Utilitario.
    }

    /** true cuando el texto tiene contenido después de recortar espacios. */
    public static boolean noVacio(String texto) {
        return texto != null && !texto.trim().isEmpty();
    }

    /** Valida el formato básico de un correo antes de enviarlo a Supabase. */
    public static boolean correoValido(String correo) {
        return correo != null && correo.matches("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$");
    }

    /** Valida que la latitud esté en el rango permitido por DECIMAL(10,8). */
    public static boolean latitudValida(BigDecimal latitud) {
        return latitud != null && latitud.compareTo(new BigDecimal("-90")) >= 0
                && latitud.compareTo(new BigDecimal("90")) <= 0;
    }

    /** Valida que la longitud esté en el rango permitido por DECIMAL(11,8). */
    public static boolean longitudValida(BigDecimal longitud) {
        return longitud != null && longitud.compareTo(new BigDecimal("-180")) >= 0
                && longitud.compareTo(new BigDecimal("180")) <= 0;
    }
}
