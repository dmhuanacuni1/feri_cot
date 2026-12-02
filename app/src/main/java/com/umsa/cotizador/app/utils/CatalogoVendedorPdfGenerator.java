package com.umsa.cotizador.app.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;

import androidx.annotation.NonNull;

import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.util.Formato;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Genera el reporte PDF del catálogo publicado de un vendedor usando {@link PdfDocument}. */
public final class CatalogoVendedorPdfGenerator {
    private static final int ANCHO_A4 = 595;
    private static final int ALTO_A4 = 842;
    private static final int MARGEN_X = 40;
    private static final int LIMITE_Y = 760;

    private CatalogoVendedorPdfGenerator() {
        // Utilitario.
    }

    /** Exporta el listado de productos y precios de un puesto a PDF en Documents/reportes/. */
    @NonNull
    public static File exportar(@NonNull Context context, @NonNull String nombreNegocio,
                                @NonNull List<Publicacion> publicaciones) throws IOException {
        File base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (base == null) {
            base = context.getFilesDir();
        }
        File directorio = new File(base, "reportes");
        if (!directorio.exists() && !directorio.mkdirs()) {
            throw new IOException("No se pudo crear el directorio de reportes.");
        }
        String sello = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File archivo = new File(directorio, "catalogo_vendedor_" + sello + ".pdf");

        PdfDocument documento = new PdfDocument();
        Paint titulo = crearPaint(18, true, Color.rgb(8, 63, 59));
        Paint normal = crearPaint(11, false, Color.rgb(31, 41, 55));
        Paint destacado = crearPaint(12, true, Color.rgb(15, 118, 110));

        PdfDocument.Page pagina = documento.startPage(
                new PdfDocument.PageInfo.Builder(ANCHO_A4, ALTO_A4, 1).create());
        Canvas canvas = pagina.getCanvas();
        int y = 60;
        canvas.drawText("CATÁLOGO DE VENDEDOR · UYUSTUS", MARGEN_X, y, titulo);
        y += 24;
        canvas.drawText("Negocio: " + (nombreNegocio.isEmpty() ? "-" : nombreNegocio),
                MARGEN_X, y, destacado);
        y += 18;
        canvas.drawText("Generado: " + new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
                .format(new Date()), MARGEN_X, y, normal);
        y += 28;

        if (publicaciones.isEmpty()) {
            canvas.drawText("No hay productos publicados actualmente.", MARGEN_X, y, normal);
        }
        for (Publicacion p : publicaciones) {
            if (y > LIMITE_Y) {
                documento.finishPage(pagina);
                pagina = documento.startPage(new PdfDocument.PageInfo.Builder(
                        ANCHO_A4, ALTO_A4, documento.getPages().size() + 1).create());
                canvas = pagina.getCanvas();
                y = 60;
            }
            String verif = p.isVerificado() ? "Verificado" : "Sin verificar";
            canvas.drawText(p.getProducto().getNombre() + " · "
                    + Formato.dinero(p.getPrecio().doubleValue()), MARGEN_X, y, destacado);
            y += 16;
            canvas.drawText("Stock: " + p.getStock() + " · " + p.getEstado() + " · " + verif,
                    MARGEN_X, y, normal);
            y += 24;
        }
        documento.finishPage(pagina);

        try (FileOutputStream salida = new FileOutputStream(archivo)) {
            documento.writeTo(salida);
        } finally {
            documento.close();
        }
        return archivo;
    }

    private static Paint crearPaint(int tamano, boolean negrita, int color) {
        Paint paint = new Paint();
        paint.setTextSize(tamano);
        paint.setColor(color);
        paint.setFakeBoldText(negrita);
        paint.setAntiAlias(true);
        return paint;
    }
}
