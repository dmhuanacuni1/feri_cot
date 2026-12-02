package com.umsa.cotizador.app.utils;

import java.math.BigDecimal;

/** Validaciones compartidas de usuarios, negocios y catálogo (R01–R17). */
public final class Validaciones {
    /** Tamaño máximo permitido por foto subida a Supabase Storage (5 MB). */
    public static final int MAX_BYTES_IMAGEN = 5 * 1024 * 1024;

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

    /** Valida que el precio sea mayor o igual a cero según la restricción SQL. */
    public static boolean precioValido(BigDecimal precio) {
        return precio != null && precio.compareTo(BigDecimal.ZERO) >= 0;
    }

    /** Valida que el stock disponible sea mayor o igual a cero. */
    public static boolean stockValido(int stock) {
        return stock >= 0;
    }

    /** Valida que la imagen tenga contenido y no supere los 5 MB permitidos. */
    public static boolean imagenValida(byte[] bytes) {
        return bytes != null && bytes.length > 0 && bytes.length <= MAX_BYTES_IMAGEN;
    }

    /** Valida que los límites de precio opcionales sean >= 0 y mínimo <= máximo. */
    public static boolean rangoPreciosValido(BigDecimal minimo, BigDecimal maximo) {
        if (minimo != null && !precioValido(minimo)) {
            return false;
        }
        if (maximo != null && !precioValido(maximo)) {
            return false;
        }
        return minimo == null || maximo == null || minimo.compareTo(maximo) <= 0;
    }
}
