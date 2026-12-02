package com.umsa.cotizador.app.data;

import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.util.Caracteristicas;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** Convierte las filas PostgREST (producto + negocio + fotos + calificaciones) en modelos. */
public final class ParserPublicacion {
    private ParserPublicacion() { }

    public static List<Publicacion> lista(String json) throws JSONException {
        JSONArray filas = new JSONArray(json == null ? "[]" : json);
        List<Publicacion> resultado = new ArrayList<>();
        for (int i = 0; i < filas.length(); i++) {
            Publicacion p = desde(filas.optJSONObject(i));
            if (p != null) resultado.add(p);
        }
        return resultado;
    }

    public static Publicacion desde(JSONObject fila) {
        if (fila == null) return null;
        JSONObject negocio = fila.optJSONObject("negocios");
        JSONObject producto = fila.optJSONObject("productos");
        if (negocio == null || producto == null) return null;

        JSONObject categoria = producto.optJSONObject("categorias");
        String nombreCategoria = categoria == null ? "" : categoria.optString("nombre", "");
        String caracteristicas = Caracteristicas.aTexto(producto.optJSONObject("caracteristicas"));
        String imagen = primeraImagen(producto.optJSONArray("imagenes_producto"));

        JSONArray calificaciones = producto.optJSONArray("calificaciones");
        double suma = 0;
        int cantidad = 0;
        if (calificaciones != null) {
            for (int i = 0; i < calificaciones.length(); i++) {
                JSONObject c = calificaciones.optJSONObject(i);
                if (c == null) continue;
                double puntaje = c.optDouble("puntaje", 0);
                if (puntaje > 0) {
                    suma += puntaje;
                    cantidad++;
                }
            }
        }

        String direccion = negocio.optString("direccion", "").trim();
        if (direccion.isEmpty()) {
            direccion = negocio.optString("referencia", "").trim();
        }
        Publicacion publicacion = new Publicacion(
                fila.optString("id_publicacion"),
                producto.optString("id_producto", fila.optString("id_producto")),
                producto.optString("nombre", ""),
                nombreCategoria,
                producto.optString("descripcion", ""),
                negocio.optString("id_negocio", fila.optString("id_negocio")),
                negocio.optString("nombre", ""),
                negocio.optString("descripcion", ""),
                negocio.optDouble("latitud", 0),
                negocio.optDouble("longitud", 0),
                direccion,
                fila.optDouble("precio", 0),
                fila.optInt("stock", 0));
        publicacion.setVerificado(fila.optBoolean("verificado", false));
        publicacion.setEstado(fila.optString("estado", "ACTIVO"));
        publicacion.setCaracteristicas(caracteristicas);
        publicacion.setImagenUrl(imagen);
        publicacion.setNumCalificaciones(cantidad);
        publicacion.setPromedioCalificacion(cantidad == 0 ? 0 : suma / cantidad);
        return publicacion;
    }

    private static String primeraImagen(JSONArray imagenes) {
        if (imagenes == null || imagenes.length() == 0) return "";
        String mejor = "";
        int menorOrden = Integer.MAX_VALUE;
        for (int i = 0; i < imagenes.length(); i++) {
            JSONObject o = imagenes.optJSONObject(i);
            if (o == null) continue;
            String ruta = o.optString("ruta_storage", "").trim();
            if (ruta.isEmpty()) continue;
            int orden = o.optInt("orden", 0);
            if (orden < menorOrden) {
                menorOrden = orden;
                mejor = ruta;
            }
        }
        if (mejor.isEmpty()) return "";
        if (mejor.startsWith("http://") || mejor.startsWith("https://")) return mejor;
        return BuildConfig.SUPABASE_URL + "/storage/v1/object/public/productos/" + mejor;
    }
}
