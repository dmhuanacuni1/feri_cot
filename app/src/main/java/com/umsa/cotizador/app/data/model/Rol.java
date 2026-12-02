package com.umsa.cotizador.app.data.model;

import android.util.Base64;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;

/**
 * Roles permitidos por el RBAC del sistema (RNF-04).
 * El valor guardado en public.usuarios manda; los claims de Auth0 solo son el origen inicial.
 */
public final class Rol {
    public static final String COMPRADOR = "Comprador";
    public static final String VENDEDOR = "Vendedor";
    public static final String ADMINISTRADOR = "Administrador";

    private Rol() {
        // Clase de constantes.
    }

    /** Indica si el texto corresponde a uno de los tres roles del sistema. */
    public static boolean esValido(String rol) {
        return COMPRADOR.equals(rol) || VENDEDOR.equals(rol) || ADMINISTRADOR.equals(rol);
    }

    /** Devuelve el rol válido o Comprador como valor por defecto. */
    public static String seguro(String rol) {
        return esValido(rol) ? rol : COMPRADOR;
    }

    /**
     * Lee app_role o https://uyustus.bo/role del payload del ID token.
     * No valida la firma: eso lo hace Supabase al recibir el JWT.
     */
    public static String desdeToken(String idToken) {
        if (idToken == null || idToken.isEmpty()) {
            return "";
        }
        String[] partes = idToken.split("\\.");
        if (partes.length < 2) {
            return "";
        }
        try {
            byte[] payload = Base64.decode(partes[1], Base64.URL_SAFE | Base64.NO_PADDING);
            JSONObject claims = new JSONObject(new String(payload, StandardCharsets.UTF_8));
            String rol = claims.optString("app_role", "").trim();
            if (rol.isEmpty()) {
                rol = claims.optString("https://uyustus.bo/role", "").trim();
            }
            return esValido(rol) ? rol : "";
        } catch (Exception ignorado) {
            return "";
        }
    }
}
