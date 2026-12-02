package com.umsa.cotizador.app.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;

import androidx.annotation.NonNull;

import com.umsa.cotizador.app.data.model.ItemListaDeseos;
import com.umsa.cotizador.app.data.model.ListaDeseos;
import com.umsa.cotizador.app.util.Formato;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Genera el archivo PDF de cotización estimada de la Lista de Deseos
 * usando {@link PdfDocument} nativo de Android (R29).
 */
public final class CotizacionPdfGenerator {
    private static final int ANCHO_A4 = 595;
    private static final int ALTO_A4 = 842;
    private static final int MARGEN_X = 40;
    private static final int LIMITE_Y = 760;

    private CotizacionPdfGenerator() {
        // Utilitario.
    }

    /** Exporta la cotización estimada a PDF dentro del almacenamiento privado de la app. */
    @NonNull
    public static File exportar(@NonNull Context context, @NonNull ListaDeseos lista)
            throws IOException {
        File base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (base == null) {
            base = context.getFilesDir();
        }
        File directorio = new File(base, "cotizaciones");
        if (!directorio.exists() && !directorio.mkdirs()) {
            throw new IOException("No se pudo crear el directorio de cotizaciones.");
        }
        String sello = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File archivo = new File(directorio, "cotizacion_uyustus_" + sello + ".pdf");

        PdfDocument documento = new PdfDocument();
        Paint titulo = crearPaint(20, true, Color.rgb(8, 63, 59));
        Paint normal = crearPaint(11, false, Color.rgb(31, 41, 55));
        Paint destacado = crearPaint(12, true, Color.rgb(15, 118, 110));

        PdfDocument.Page pagina = documento.startPage(
                new PdfDocument.PageInfo.Builder(ANCHO_A4, ALTO_A4, 1).create());
        Canvas canvas = pagina.getCanvas();
        int y = 60;
        canvas.drawText("UYUSTUS COTIZADOR", MARGEN_X, y, titulo);
        y += 26;
        canvas.drawText("Cotización estimada - Feria Uyustus, La Paz", MARGEN_X, y, normal);
        y += 16;
        canvas.drawText("Fecha: " + new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US)
                .format(new Date()), MARGEN_X, y, normal);
        y += 32;

        if (lista.getItems().isEmpty()) {
            canvas.drawText("La lista de deseos está vacía.", MARGEN_X, y, normal);
            y += 24;
        }
        for (ItemListaDeseos item : lista.getItems()) {
            if (y > LIMITE_Y) {
                documento.finishPage(pagina);
                pagina = documento.startPage(new PdfDocument.PageInfo.Builder(
                        ANCHO_A4, ALTO_A4, documento.getPages().size() + 1).create());
                canvas = pagina.getCanvas();
                y = 60;
            }
            canvas.drawText(item.getNombreProducto() + " - " + item.getNombreNegocio(),
                    MARGEN_X, y, destacado);
            y += 18;
            canvas.drawText("Cantidad: " + item.getCantidad()
                    + "   Precio unit.: " + Formato.dinero(item.getPrecioUnitario().doubleValue())
                    + "   Subtotal: " + Formato.dinero(item.getSubtotal().doubleValue()),
                    MARGEN_X, y, normal);
            y += 28;
        }
        if (y > LIMITE_Y) {
            documento.finishPage(pagina);
            pagina = documento.startPage(new PdfDocument.PageInfo.Builder(
                    ANCHO_A4, ALTO_A4, documento.getPages().size() + 1).create());
            canvas = pagina.getCanvas();
            y = 60;
        }
        canvas.drawText("TOTAL ESTIMADO: "
                + Formato.dinero(lista.getTotalEstimado().doubleValue()), MARGEN_X, y, titulo);
        y += 28;
        canvas.drawText("Esta cotización no constituye un pedido ni un pago.", MARGEN_X, y, normal);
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
