package com.umsa.cotizador.app.util;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;

import com.umsa.cotizador.app.model.ItemDeseo;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Exporta la cotización sin dependencias externas usando android.graphics.pdf.PdfDocument. */
public final class ExportadorPdf {
    private ExportadorPdf() { }

    public static File exportar(Context c, List<ItemDeseo> items, double total) throws IOException {
        File base = c.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (base == null) base = c.getFilesDir();
        File directorio = new File(base, "cotizaciones");
        if (!directorio.exists() && !directorio.mkdirs()) {
            throw new IOException("No se pudo crear el directorio de cotizaciones");
        }
        String sello = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        File archivo = new File(directorio, "cotizacion_uyustus_" + sello + ".pdf");

        PdfDocument documento = new PdfDocument();
        Paint titulo = nuevaPaint(20, true, Color.rgb(8, 63, 59));
        Paint normal = nuevaPaint(11, false, Color.rgb(31, 41, 55));
        Paint negrita = nuevaPaint(12, true, Color.rgb(15, 118, 110));

        PdfDocument.Page pagina = documento.startPage(
                new PdfDocument.PageInfo.Builder(595, 842, 1).create());
        Canvas canvas = pagina.getCanvas();
        int y = 60;
        canvas.drawText("UYUSTUS COTIZADOR", 40, y, titulo);
        y += 26;
        canvas.drawText("Cotización estimada - Feria Uyustus, La Paz", 40, y, normal);
        y += 16;
        canvas.drawText("Fecha: " + new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date()), 40, y, normal);
        y += 34;

        if (items.isEmpty()) {
            canvas.drawText("La lista de deseos está vacía.", 40, y, normal);
            y += 24;
        }
        for (ItemDeseo item : items) {
            if (y > 760) {
                documento.finishPage(pagina);
                pagina = documento.startPage(new PdfDocument.PageInfo.Builder(595, 842,
                        documento.getPages().size() + 1).create());
                canvas = pagina.getCanvas();
                y = 60;
            }
            canvas.drawText(item.getNombreProducto() + " - " + item.getNombreNegocio(), 40, y, negrita);
            y += 18;
            canvas.drawText("Cantidad: " + item.getCantidad()
                    + "   Precio unitario: " + Formato.dinero(item.getPrecio())
                    + "   Subtotal: " + Formato.dinero(item.getSubtotal()), 40, y, normal);
            y += 28;
        }
        if (y > 760) {
            documento.finishPage(pagina);
            pagina = documento.startPage(new PdfDocument.PageInfo.Builder(595, 842,
                    documento.getPages().size() + 1).create());
            canvas = pagina.getCanvas();
            y = 60;
        }
        canvas.drawText("TOTAL ESTIMADO: " + Formato.dinero(total), 40, y, titulo);
        y += 30;
        canvas.drawText("Esta cotización no constituye un pedido ni un pago.", 40, y, normal);
        documento.finishPage(pagina);

        try (FileOutputStream salida = new FileOutputStream(archivo)) {
            documento.writeTo(salida);
        } finally {
            documento.close();
        }
        return archivo;
    }

    private static Paint nuevaPaint(int tamano, boolean negrita, int color) {
        Paint p = new Paint();
        p.setTextSize(tamano);
        p.setColor(color);
        p.setFakeBoldText(negrita);
        p.setAntiAlias(true);
        return p;
    }
}
