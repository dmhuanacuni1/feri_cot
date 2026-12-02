package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/** Reporte de veracidad enviado sobre un negocio o publicación (R34–R36). */
public final class Reporte {
    /** Estado inicial pendiente de revisión del administrador. */
    public static final String ESTADO_PENDIENTE = "Pendiente";
    /** Reporte revisado y atendido. */
    public static final String ESTADO_REVISADO = "Revisado";
    /** Reporte descartado tras verificación. */
    public static final String ESTADO_DESCARTADO = "Descartado";

    @NonNull
    private final String id;
    @Nullable
    private final String idUsuario;
    @Nullable
    private final String idNegocio;
    @NonNull
    private final String nombreNegocio;
    @Nullable
    private final String correoUsuario;
    @NonNull
    private final String motivo;
    @NonNull
    private final String estado;
    @Nullable
    private final String creadoEn;

    /** Crea un reporte con los metadatos del negocio y usuario denunciante. */
    public Reporte(@NonNull String id, @Nullable String idUsuario, @Nullable String idNegocio,
                   @NonNull String nombreNegocio, @Nullable String correoUsuario,
                   @NonNull String motivo, @NonNull String estado, @Nullable String creadoEn) {
        this.id = id == null ? "" : id;
        this.idUsuario = idUsuario;
        this.idNegocio = idNegocio;
        this.nombreNegocio = nombreNegocio == null ? "" : nombreNegocio;
        this.correoUsuario = correoUsuario;
        this.motivo = motivo == null ? "" : motivo;
        this.estado = estado == null || estado.isEmpty() ? ESTADO_PENDIENTE : estado;
        this.creadoEn = creadoEn;
    }

    /** UUID de public.reportes. */
    @NonNull
    public String getId() {
        return id;
    }

    /** UUID del usuario que reportó; puede ser nulo. */
    @Nullable
    public String getIdUsuario() {
        return idUsuario;
    }

    /** UUID del negocio reportado; puede ser nulo. */
    @Nullable
    public String getIdNegocio() {
        return idNegocio;
    }

    /** Nombre visible del negocio reportado. */
    @NonNull
    public String getNombreNegocio() {
        return nombreNegocio;
    }

    /** Correo del comprador denunciante; puede ser nulo. */
    @Nullable
    public String getCorreoUsuario() {
        return correoUsuario;
    }

    /** Motivo detallado del reporte. */
    @NonNull
    public String getMotivo() {
        return motivo;
    }

    /** Pendiente, Revisado o Descartado. */
    @NonNull
    public String getEstado() {
        return estado;
    }

    /** Fecha de creación formateada; puede ser nula. */
    @Nullable
    public String getCreadoEn() {
        return creadoEn;
    }

    /** Indica si el estado pertenece a los valores válidos del dominio. */
    public static boolean estadoValido(@Nullable String estado) {
        return ESTADO_PENDIENTE.equals(estado)
                || ESTADO_REVISADO.equals(estado)
                || ESTADO_DESCARTADO.equals(estado);
    }
}
