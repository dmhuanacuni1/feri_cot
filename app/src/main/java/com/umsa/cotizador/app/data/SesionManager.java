package com.umsa.cotizador.app.data;

import android.content.Context;
import android.content.SharedPreferences;

/** Sesión local. En el siguiente incremento se sustituye por el token JWT de Auth0. */
public final class SesionManager {
    private static final String PREFS = "uyustus_sesion";
    private static final String KEY_AUTH = "autenticado";
    private static final String KEY_ROL = "rol";
    private static final String KEY_SUB = "auth0_sub";

    private SesionManager() { }

    private static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static boolean estaAutenticado(Context c) {
        return prefs(c).getBoolean(KEY_AUTH, false);
    }

    public static String getRol(Context c) {
        return prefs(c).getString(KEY_ROL, "Comprador");
    }

    public static String getSub(Context c) {
        return prefs(c).getString(KEY_SUB, "");
    }

    public static void iniciarSesionDemo(Context c, String correo) {
        String rol = correo.toLowerCase().contains("vendedor") ? "Vendedor"
                : correo.toLowerCase().contains("admin") ? "Administrador" : "Comprador";
        prefs(c).edit()
                .putBoolean(KEY_AUTH, true)
                .putString(KEY_ROL, rol)
                .putString(KEY_SUB, "demo|" + correo)
                .apply();
    }

    public static void cerrarSesion(Context c) {
        prefs(c).edit().putBoolean(KEY_AUTH, false).putString(KEY_SUB, "").apply();
    }
}
