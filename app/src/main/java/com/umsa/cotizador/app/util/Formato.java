package com.umsa.cotizador.app.util;

import java.util.Locale;

public final class Formato {
    private Formato() { }

    public static String dinero(double valor) {
        return "Bs " + String.format(Locale.US, "%.2f", valor);
    }
}
