package com.umsa.cotizador.app.utils;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;

import androidx.annotation.NonNull;

import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenAdmin;
import com.umsa.cotizador.app.util.Formato;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * Genera informes administrativos en PDF con estadísticas y listados de moderación
 * usando {@link PdfDocument} nativo (Módulo 10, R40–R44).
 */
public final class ReporteAdminPdfGenerator {
    private static final int ANCHO_A4 = 595;
    private static final int ALTO_A4 = 842;
    private static final int MARGEN_X = 40;
    private static final int LIMITE_Y = 770;

    private ReporteAdminPdfGenerator() {
        // Utilitario.
    }

    /**
     * Exporta el informe solicitado ({@link ResumenAdmin#TIPO_GENERAL}, negocios,
     * publicaciones o reportes) a un archivo PDF en el almacenamiento privado.
     */
    @NonNull
    public static File exportar(@NonNull Context context, @NonNull ResumenAdmin resumen,
                                @NonNull String tipoInforme) throws IOException {
        if (!ResumenAdmin.tipoValido(tipoInforme)) {
            throw new IllegalArgumentException("Tipo de informe no válido: " + tipoInforme);
        }
        File directorio = asegurarDirectorio(context);
        String sello = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        String sufijo = tipoInforme.toLowerCase(Locale.US);
        File archivo = new File(directorio, "reporte_uyustus_" + sufijo + "_" + sello + ".pdf");

        EscritorPdf escritor = new EscritorPdf();
        try {
            escritor.escribirEncabezado(tipoInforme);
            escribirMetricas(escritor, resumen);
            if (ResumenAdmin.TIPO_GENERAL.equals(tipoInforme)
                    || ResumenAdmin.TIPO_NEGOCIOS.equals(tipoInforme)) {
                escribirNegocios(escritor, resumen);
            }
            if (ResumenAdmin.TIPO_GENERAL.equals(tipoInforme)
                    || ResumenAdmin.TIPO_PUBLICACIONES.equals(tipoInforme)) {
                escribirPublicaciones(escritor, resumen);
            }
            if (ResumenAdmin.TIPO_GENERAL.equals(tipoInforme)
                    || ResumenAdmin.TIPO_REPORTES.equals(tipoInforme)) {
                escribirReportes(escritor, resumen);
            }
            escritor.cerrarYGuardar(archivo);
        } finally {
            escritor.liberar();
        }
        return archivo;
    }

    private static File asegurarDirectorio(Context context) throws IOException {
        File base = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (base == null) {
            base = context.getFilesDir();
        }
        File directorio = new File(base, "reportes");
        if (!directorio.exists() && !directorio.mkdirs()) {
            throw new IOException("No se pudo crear el directorio de reportes.");
        }
        return directorio;
    }

    private static void escribirMetricas(EscritorPdf escritor, ResumenAdmin resumen) {
        escritor.tituloSeccion("RESUMEN EJECUTIVO");
        escritor.linea("Usuarios (" + resumen.getTotalUsuarios() + "): "
                + resumen.getCompradores() + " compradores · "
                + resumen.getVendedores() + " vendedores · "
                + resumen.getAdministradores() + " admin · "
                + resumen.getUsuariosSuspendidos() + " suspendidos");
        escritor.linea("Negocios (" + resumen.getTotalNegocios() + "): "
                + resumen.getNegociosActivos() + " activos · "
                + resumen.getNegociosEnRevision() + " en revisión · "
                + resumen.getNegociosSuspendidos() + " suspendidos");
        escritor.linea("Publicaciones (" + resumen.getTotalPublicaciones() + "): "
                + resumen.getPublicacionesActivas() + " activas · "
                + resumen.getPublicacionesVerificadas() + " verificadas · "
                + resumen.getPublicacionesSuspendidas() + " suspendidas");
        escritor.linea("Reportes (" + resumen.getTotalReportes() + "): "
                + resumen.getReportesPendientes() + " pendientes · "
                + resumen.getReportesRevisados() + " revisados · "
                + resumen.getReportesDescartados() + " descartados");
        escritor.espacio(12);
    }

    private static void escribirNegocios(EscritorPdf escritor, ResumenAdmin resumen) {
        escritor.tituloSeccion("DETALLE DE NEGOCIOS");
        if (resumen.getNegocios().isEmpty()) {
            escritor.linea("Sin negocios registrados.");
            escritor.espacio(8);
            return;
        }
        for (Negocio n : resumen.getNegocios()) {
            String dir = n.getDireccion() == null || n.getDireccion().isEmpty()
                    ? "-" : n.getDireccion();
            escritor.linea(n.getNombre() + " [" + n.getEstado() + "] · " + dir);
        }
        escritor.espacio(8);
    }

    private static void escribirPublicaciones(EscritorPdf escritor, ResumenAdmin resumen) {
        escritor.tituloSeccion("DETALLE DE PUBLICACIONES Y VERACIDAD");
        if (resumen.getPublicaciones().isEmpty()) {
            escritor.linea("Sin publicaciones registradas.");
            escritor.espacio(8);
            return;
        }
        for (ResultadoBusqueda item : resumen.getPublicaciones()) {
            Publicacion pub = item.getPublicacion();
            String verif = pub.isVerificado() ? "Verificado" : "Sin verificar";
            escritor.linea(item.getNombreProducto() + " (" + item.getNombreNegocio() + ") · "
                    + Formato.dinero(item.getPrecio().doubleValue()) + " · "
                    + pub.getEstado() + " · " + verif);
        }
        escritor.espacio(8);
    }

    private static void escribirReportes(EscritorPdf escritor, ResumenAdmin resumen) {
        escritor.tituloSeccion("REPORTES DE COMPRADORES");
        if (resumen.getReportes().isEmpty()) {
            escritor.linea("Sin reportes registrados.");
            return;
        }
        for (Reporte r : resumen.getReportes()) {
            String puesto = r.getNombreNegocio().isEmpty() ? r.getId() : r.getNombreNegocio();
            escritor.linea(puesto + " [" + r.getEstado() + "] · " + r.getMotivo());
        }
    }

    /** Encapsula paginación automática y estilos tipográficos del documento A4. */
    private static final class EscritorPdf {
        private final PdfDocument documento = new PdfDocument();
        private final Paint paintTitulo = crearPaint(18, true, Color.rgb(8, 63, 59));
        private final Paint paintSeccion = crearPaint(12, true, Color.rgb(15, 118, 110));
        private final Paint paintNormal = crearPaint(10, false, Color.rgb(31, 41, 55));
        private PdfDocument.Page pagina;
        private Canvas canvas;
        private int y = 60;
        private boolean cerrada;

        EscritorPdf() {
            iniciarPagina();
        }

        void escribirEncabezado(String tipoInforme) {
            canvas.drawText("UYUSTUS COTIZADOR · ADMINISTRACIÓN", MARGEN_X, y, paintTitulo);
            y += 22;
            canvas.drawText("Informe: " + tipoInforme + "   |   Fecha: "
                    + new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.US).format(new Date()),
                    MARGEN_X, y, paintNormal);
            y += 28;
        }

        void tituloSeccion(String texto) {
            asegurarEspacio(36);
            canvas.drawText(texto, MARGEN_X, y, paintSeccion);
            y += 18;
        }

        void linea(String texto) {
            asegurarEspacio(20);
            String segura = texto.length() > 86 ? texto.substring(0, 83) + "..." : texto;
            canvas.drawText(segura, MARGEN_X, y, paintNormal);
            y += 16;
        }

        void espacio(int delta) {
            y += delta;
        }

        void cerrarYGuardar(File archivo) throws IOException {
            documento.finishPage(pagina);
            cerrada = true;
            try (FileOutputStream salida = new FileOutputStream(archivo)) {
                documento.writeTo(salida);
            }
        }

        void liberar() {
            if (!cerrada && pagina != null) {
                documento.finishPage(pagina);
            }
            documento.close();
        }

        private void asegurarEspacio(int necesario) {
            if (y + necesario > LIMITE_Y) {
                documento.finishPage(pagina);
                iniciarPagina();
            }
        }

        private void iniciarPagina() {
            int numero = documento.getPages().size() + 1;
            pagina = documento.startPage(
                    new PdfDocument.PageInfo.Builder(ANCHO_A4, ALTO_A4, numero).create());
            canvas = pagina.getCanvas();
            y = 60;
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
}
