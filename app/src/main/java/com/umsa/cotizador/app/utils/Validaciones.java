package com.umsa.cotizador.app.utils;

/** Validaciones compartidas del módulo 01 (R01–R06). */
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
}
