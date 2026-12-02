package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;

import java.util.Collections;
import java.util.List;

/**
 * Resumen estadístico y operativo de la plataforma para reportes PDF del
 * administrador (Módulo 10, R40–R44).
 */
public final class ResumenAdmin {
    /** Tipo de informe que incluye todas las métricas y secciones. */
    public static final String TIPO_GENERAL = "GENERAL";
    /** Tipo de informe centrado en negocios y puestos. */
    public static final String TIPO_NEGOCIOS = "NEGOCIOS";
    /** Tipo de informe centrado en publicaciones y veracidad de precios. */
    public static final String TIPO_PUBLICACIONES = "PUBLICACIONES";
    /** Tipo de informe centrado en reportes de compradores. */
    public static final String TIPO_REPORTES = "REPORTES";

    private final int totalUsuarios;
    private final int compradores;
    private final int vendedores;
    private final int administradores;
    private final int usuariosSuspendidos;
    private final int totalNegocios;
    private final int negociosActivos;
    private final int negociosEnRevision;
    private final int negociosSuspendidos;
    private final int totalPublicaciones;
    private final int publicacionesActivas;
    private final int publicacionesVerificadas;
    private final int publicacionesSuspendidas;
    private final int totalReportes;
    private final int reportesPendientes;
    private final int reportesRevisados;
    private final int reportesDescartados;
    @NonNull
    private final List<Negocio> negocios;
    @NonNull
    private final List<ResultadoBusqueda> publicaciones;
    @NonNull
    private final List<Usuario> usuarios;
    @NonNull
    private final List<Reporte> reportes;

    /** Construye un resumen administrativo inmutable a partir de contadores y listas. */
    public ResumenAdmin(int totalUsuarios, int compradores, int vendedores,
                        int administradores, int usuariosSuspendidos,
                        int totalNegocios, int negociosActivos,
                        int negociosEnRevision, int negociosSuspendidos,
                        int totalPublicaciones, int publicacionesActivas,
                        int publicacionesVerificadas, int publicacionesSuspendidas,
                        int totalReportes, int reportesPendientes,
                        int reportesRevisados, int reportesDescartados,
                        @NonNull List<Negocio> negocios,
                        @NonNull List<ResultadoBusqueda> publicaciones,
                        @NonNull List<Usuario> usuarios,
                        @NonNull List<Reporte> reportes) {
        this.totalUsuarios = totalUsuarios;
        this.compradores = compradores;
        this.vendedores = vendedores;
        this.administradores = administradores;
        this.usuariosSuspendidos = usuariosSuspendidos;
        this.totalNegocios = totalNegocios;
        this.negociosActivos = negociosActivos;
        this.negociosEnRevision = negociosEnRevision;
        this.negociosSuspendidos = negociosSuspendidos;
        this.totalPublicaciones = totalPublicaciones;
        this.publicacionesActivas = publicacionesActivas;
        this.publicacionesVerificadas = publicacionesVerificadas;
        this.publicacionesSuspendidas = publicacionesSuspendidas;
        this.totalReportes = totalReportes;
        this.reportesPendientes = reportesPendientes;
        this.reportesRevisados = reportesRevisados;
        this.reportesDescartados = reportesDescartados;
        this.negocios = Collections.unmodifiableList(negocios);
        this.publicaciones = Collections.unmodifiableList(publicaciones);
        this.usuarios = Collections.unmodifiableList(usuarios);
        this.reportes = Collections.unmodifiableList(reportes);
    }

    /** Total de cuentas registradas. */
    public int getTotalUsuarios() {
        return totalUsuarios;
    }

    /** Cantidad de usuarios con rol Comprador. */
    public int getCompradores() {
        return compradores;
    }

    /** Cantidad de usuarios con rol Vendedor. */
    public int getVendedores() {
        return vendedores;
    }

    /** Cantidad de usuarios con rol Administrador. */
    public int getAdministradores() {
        return administradores;
    }

    /** Cantidad de usuarios en estado Suspendido. */
    public int getUsuariosSuspendidos() {
        return usuariosSuspendidos;
    }

    /** Total de negocios registrados. */
    public int getTotalNegocios() {
        return totalNegocios;
    }

    /** Negocios aprobados y visibles en búsquedas y mapa. */
    public int getNegociosActivos() {
        return negociosActivos;
    }

    /** Negocios pendientes de revisión. */
    public int getNegociosEnRevision() {
        return negociosEnRevision;
    }

    /** Negocios suspendidos por administración. */
    public int getNegociosSuspendidos() {
        return negociosSuspendidos;
    }

    /** Total de publicaciones registradas. */
    public int getTotalPublicaciones() {
        return totalPublicaciones;
    }

    /** Publicaciones en estado Activa. */
    public int getPublicacionesActivas() {
        return publicacionesActivas;
    }

    /** Publicaciones marcadas con insignia de veracidad. */
    public int getPublicacionesVerificadas() {
        return publicacionesVerificadas;
    }

    /** Publicaciones suspendidas. */
    public int getPublicacionesSuspendidas() {
        return publicacionesSuspendidas;
    }

    /** Total de reportes de compradores. */
    public int getTotalReportes() {
        return totalReportes;
    }

    /** Reportes pendientes de atención. */
    public int getReportesPendientes() {
        return reportesPendientes;
    }

    /** Reportes atendidos y revisados. */
    public int getReportesRevisados() {
        return reportesRevisados;
    }

    /** Reportes descartados. */
    public int getReportesDescartados() {
        return reportesDescartados;
    }

    /** Listado inmutable de negocios incluidos en el informe. */
    @NonNull
    public List<Negocio> getNegocios() {
        return negocios;
    }

    /** Listado inmutable de publicaciones incluidas en el informe. */
    @NonNull
    public List<ResultadoBusqueda> getPublicaciones() {
        return publicaciones;
    }

    /** Listado inmutable de usuarios incluidos en el informe. */
    @NonNull
    public List<Usuario> getUsuarios() {
        return usuarios;
    }

    /** Listado inmutable de reportes incluidos en el informe. */
    @NonNull
    public List<Reporte> getReportes() {
        return reportes;
    }

    /** Verifica si el tipo de informe pertenece al dominio permitido. */
    public static boolean tipoValido(String tipo) {
        return TIPO_GENERAL.equals(tipo)
                || TIPO_NEGOCIOS.equals(tipo)
                || TIPO_PUBLICACIONES.equals(tipo)
                || TIPO_REPORTES.equals(tipo);
    }
}
