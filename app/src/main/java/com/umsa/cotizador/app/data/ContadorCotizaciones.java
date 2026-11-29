package com.umsa.cotizador.app.data;

import android.content.Context;

import java.util.concurrent.TimeUnit;

/** Límite de 3 cotizaciones anónimas contado en SharedPreferences. */
public final class ContadorCotizaciones {
    private static final String PREFS = "uyustus_cotizaciones";
    private static final String KEY_CONTEO = "conteo";
    private static final String KEY_PRIMERA = "primera_cotizacion_ms";
    public static final int LIMITE = 3;

    private ContadorCotizaciones() { }

    private static android.content.SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static int getConteo(Context c) {
        return prefs(c).getInt(KEY_CONTEO, 0);
    }

    /** true cuando el usuario anónimo está por realizar la 3ª cotización. */
    public static boolean necesitaLogin(Context c) {
        return !SesionManager.estaAutenticado(c) && getConteo(c) >= LIMITE - 1;
    }

    public static void registrar(Context c) {
        android.content.SharedPreferences p = prefs(c);
        long primera = p.getLong(KEY_PRIMERA, 0L);
        if (primera == 0L) {
            primera = System.currentTimeMillis();
            Notificador.programarRecordatorio24h(c);
        }
        p.edit()
                .putInt(KEY_CONTEO, Math.min(LIMITE, p.getInt(KEY_CONTEO, 0) + 1))
                .putLong(KEY_PRIMERA, primera)
                .apply();
    }

    public static boolean paso24Horas(Context c) {
        long primera = prefs(c).getLong(KEY_PRIMERA, 0L);
        return primera > 0 && System.currentTimeMillis() - primera >= TimeUnit.HOURS.toMillis(24);
    }

    public static void reiniciar(Context c) {
        prefs(c).edit().clear().apply();
    }
}
