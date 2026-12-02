package com.umsa.cotizador.app.util;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Las características del producto se guardan como jsonb en Supabase.
 * El formulario del vendedor usa una línea por característica; aquí se
 * convierten a {"items": ["...", "..."]} y se vuelven a texto para la UI.
 */
public final class Caracteristicas {
    private Caracteristicas() { }

    public static JSONObject desdeTexto(String texto) {
        JSONObject objeto = new JSONObject();
        JSONArray items = new JSONArray();
        if (texto != null) {
            for (String linea : texto.split("\\r?\\n")) {
                String limpia = linea.trim();
                if (!limpia.isEmpty()) items.put(limpia);
            }
        }
        try {
            objeto.put("items", items);
        } catch (JSONException ignorado) {
            // JSONArray.put no lanza en la práctica para este caso.
        }
        return objeto;
    }

    public static String aTexto(JSONObject objeto) {
        if (objeto == null) return "";
        JSONArray items = objeto.optJSONArray("items");
        if (items != null) {
            List<String> partes = new ArrayList<>();
            for (int i = 0; i < items.length(); i++) {
                String valor = items.optString(i, "").trim();
                if (!valor.isEmpty()) partes.add(valor);
            }
            return unir(partes);
        }
        // Compatibilidad con características guardadas como objeto clave/valor.
        List<String> partes = new ArrayList<>();
        Iterator<String> claves = objeto.keys();
        while (claves.hasNext()) {
            String clave = claves.next();
            Object valor = objeto.opt(clave);
            if (valor == null) continue;
            String texto = valor.toString().trim();
            if (texto.isEmpty() || "null".equals(texto)) continue;
            partes.add(clave + ": " + texto);
        }
        return unir(partes);
    }

    public static String desdeLineas(String texto) {
        return aTexto(desdeTexto(texto));
    }

    private static String unir(List<String> partes) {
        StringBuilder sb = new StringBuilder();
        for (String parte : partes) {
            if (sb.length() > 0) sb.append(" · ");
            sb.append(parte);
        }
        return sb.toString();
    }
}
