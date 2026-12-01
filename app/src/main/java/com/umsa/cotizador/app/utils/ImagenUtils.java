package com.umsa.cotizador.app.utils;

import android.content.ContentResolver;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;

/** Utilitario para leer y comprimir imágenes antes de subirlas a Supabase Storage. */
public final class ImagenUtils {
    private static final int MAX_LADO_PX = 1600;
    private static final int CALIDAD_JPEG = 85;
    private static final int BUFFER_BYTES = 8192;

    private ImagenUtils() {
        // Utilitario.
    }

    /**
     * Lee la imagen desde {@code uri}, la reduce a un máximo de 1600 px por lado
     * y la comprime a JPEG para mantenerse por debajo de 5 MB.
     */
    @Nullable
    public static byte[] comprimirJpeg(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        try {
            BitmapFactory.Options limites = new BitmapFactory.Options();
            limites.inJustDecodeBounds = true;
            try (InputStream entrada = resolver.openInputStream(uri)) {
                BitmapFactory.decodeStream(entrada, null, limites);
            }
            if (limites.outWidth <= 0 || limites.outHeight <= 0) {
                return leerBytesCrudos(resolver, uri);
            }
            int mayor = Math.max(limites.outWidth, limites.outHeight);
            int muestra = 1;
            while (mayor / muestra > MAX_LADO_PX) {
                muestra *= 2;
            }
            BitmapFactory.Options opciones = new BitmapFactory.Options();
            opciones.inSampleSize = muestra;
            Bitmap mapa;
            try (InputStream entrada = resolver.openInputStream(uri)) {
                mapa = BitmapFactory.decodeStream(entrada, null, opciones);
            }
            if (mapa == null) {
                return leerBytesCrudos(resolver, uri);
            }
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            mapa.compress(Bitmap.CompressFormat.JPEG, CALIDAD_JPEG, salida);
            mapa.recycle();
            byte[] comprimida = salida.toByteArray();
            return comprimida.length == 0 ? leerBytesCrudos(resolver, uri) : comprimida;
        } catch (IOException | SecurityException | OutOfMemoryError e) {
            return leerBytesCrudos(resolver, uri);
        }
    }

    /** Lee los bytes originales si no se pudo decodificar la imagen como bitmap. */
    @Nullable
    private static byte[] leerBytesCrudos(@NonNull ContentResolver resolver, @NonNull Uri uri) {
        try (InputStream entrada = resolver.openInputStream(uri)) {
            if (entrada == null) {
                return null;
            }
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            byte[] buffer = new byte[BUFFER_BYTES];
            int leidos;
            while ((leidos = entrada.read(buffer)) > 0) {
                salida.write(buffer, 0, leidos);
            }
            return salida.toByteArray();
        } catch (IOException | SecurityException e) {
            return null;
        }
    }
}
