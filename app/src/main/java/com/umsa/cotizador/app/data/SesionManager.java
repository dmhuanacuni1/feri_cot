package com.umsa.cotizador.app.data;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONObject;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

/** Sesión de la app. Guarda el ID token de Auth0 usado como JWT ante Supabase. */
public final class SesionManager {
    private static final String PREFS = "uyustus_sesion";
    private static final String KEY_AUTH = "autenticado";
    private static final String KEY_ROL = "rol";
    private static final String KEY_SUB = "auth0_sub";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_TOKEN = "id_token";
    private static final String KEY_ID_USUARIO = "id_usuario";

    private SesionManager() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean estaAutenticado(Context c) {
        if (!prefs(c).getBoolean(KEY_AUTH, false)) return false;
        String token = getToken(c);
        // Los accesos demo no tienen JWT y siguen siendo válidos.
        return token.isEmpty() || tokenVigente(token);
    }

    /** true solo cuando hay un JWT de Auth0 usable ante Supabase. */
    public static boolean hayJwt(Context c) {
        return estaAutenticado(c) && !getToken(c).isEmpty();
    }

    /**
     * Un ID token de Auth0 vence (claim exp) y PostgREST rechaza el request con
     * PGRST303 si se envía un token expirado o emitido en el futuro (iat/nbf).
     */
    public static boolean tokenVigente(String token) {
        return tokenVigente(token, System.currentTimeMillis() / 1000);
    }

    static boolean tokenVigente(String token, long ahoraSegundos) {
        if (token == null) return false;
        String[] partes = token.split("\\.");
        if (partes.length < 2) return false;
        try {
            byte[] payload = Base64.getUrlDecoder().decode(partes[1]);
            JSONObject claims = new JSONObject(new String(payload, StandardCharsets.UTF_8));
            long exp = claims.optLong("exp", 0);
            long iat = claims.optLong("iat", 0);
            long nbf = claims.optLong("nbf", 0);
            if (exp <= 0 || ahoraSegundos >= exp - 30) return false;
            if (iat > ahoraSegundos + 60) return false;
            if (nbf > ahoraSegundos + 60) return false;
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public static String getRol(Context c) {
        return prefs(c).getString(KEY_ROL, "Comprador");
    }

    public static String getSub(Context c) {
        return prefs(c).getString(KEY_SUB, "");
    }

    public static String getEmail(Context c) {
        return prefs(c).getString(KEY_EMAIL, "");
    }

    /** UUID de la fila public.usuarios; vacío si aún no se sincronizó. */
    public static String getIdUsuario(Context c) {
        return prefs(c).getString(KEY_ID_USUARIO, "");
    }

    public static void actualizarPerfil(Context c, String idUsuario, String rol) {
        prefs(c).edit()
                .putString(KEY_ID_USUARIO, idUsuario == null ? "" : idUsuario)
                .putString(KEY_ROL, rol == null || rol.isEmpty() ? "Comprador" : rol)
                .apply();
    }

    /** ID token de Auth0: incluye los custom claims (`role`, `app_role`) que exige Supabase. */
    public static String getToken(Context c) {
        return prefs(c).getString(KEY_TOKEN, "");
    }

    public static void guardarSesionAuth0(Context c, String sub, String email, String rol, String idToken) {
        prefs(c).edit()
                .putBoolean(KEY_AUTH, true)
                .putString(KEY_SUB, sub == null ? "" : sub)
                .putString(KEY_EMAIL, email == null ? "" : email)
                .putString(KEY_ROL, rol == null ? "Comprador" : rol)
                .putString(KEY_TOKEN, idToken == null ? "" : idToken)
                .putString(KEY_ID_USUARIO, "")
                .apply();
    }

    public static void guardarIdUsuario(Context c, String idUsuario) {
        prefs(c).edit().putString(KEY_ID_USUARIO, idUsuario == null ? "" : idUsuario).apply();
    }

    /** Acceso de demostración sin Auth0: mantiene el comportamiento del proyecto original. */
    public static void iniciarSesionDemo(Context c, String correo) {
        String rol = correo.toLowerCase().contains("vendedor") ? "Vendedor"
                : correo.toLowerCase().contains("admin") ? "Administrador" : "Comprador";
        prefs(c).edit()
                .putBoolean(KEY_AUTH, true)
                .putString(KEY_ROL, rol)
                .putString(KEY_SUB, "demo|" + correo)
                .putString(KEY_EMAIL, correo)
                .putString(KEY_TOKEN, "")
                .putString(KEY_ID_USUARIO, "")
                .apply();
    }

    public static void cerrarSesion(Context c) {
        prefs(c).edit()
                .putBoolean(KEY_AUTH, false)
                .putString(KEY_SUB, "")
                .putString(KEY_EMAIL, "")
                .putString(KEY_TOKEN, "")
                .putString(KEY_ID_USUARIO, "")
                .apply();
    }
}
