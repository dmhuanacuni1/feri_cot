package com.umsa.cotizador.app.data;

import android.content.Context;
import android.content.SharedPreferences;

/** Sesión de la app. Guarda el ID token de Auth0 usado como JWT ante Supabase. */
public final class SesionManager {
    private static final String PREFS = "uyustus_sesion";
    private static final String KEY_AUTH = "autenticado";
    private static final String KEY_ROL = "rol";
    private static final String KEY_SUB = "auth0_sub";
    private static final String KEY_EMAIL = "email";
    private static final String KEY_TOKEN = "id_token";

    private SesionManager() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean estaAutenticado(Context c) {
        return prefs(c).getBoolean(KEY_AUTH, false);
    }

    /** true solo cuando hay un JWT de Auth0 usable ante Supabase. */
    public static boolean hayJwt(Context c) {
        return estaAutenticado(c) && !getToken(c).isEmpty();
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
                .apply();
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
                .apply();
    }

    public static void cerrarSesion(Context c) {
        prefs(c).edit()
                .putBoolean(KEY_AUTH, false)
                .putString(KEY_SUB, "")
                .putString(KEY_EMAIL, "")
                .putString(KEY_TOKEN, "")
                .apply();
    }
}
