package com.umsa.cotizador.app.data.model;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import java.math.BigDecimal;

/**
 * Negocio o puesto de la Feria Uyustus (R07–R11).
 * Las coordenadas usan BigDecimal para respetar los DECIMAL(10,8)/DECIMAL(11,8) de SQL.
 */
public final class Negocio {
    /** Estado inicial de un puesto recién registrado. */
    public static final String ESTADO_EN_REVISION = "En revisión";
    /** Estado de un puesto verificado y visible para todos. */
    public static final String ESTADO_ACTIVO = "Activo";
    /** Estado de un puesto suspendido por el administrador. */
    public static final String ESTADO_SUSPENDIDO = "Suspendido";

    @NonNull
    private final String id;
    @NonNull
    private final String idUsuario;
    @NonNull
    private final String nombre;
    @Nullable
    private final String descripcion;
    @NonNull
    private final BigDecimal latitud;
    @NonNull
    private final BigDecimal longitud;
    @Nullable
    private final String direccion;
    @NonNull
    private final String estado;
    @Nullable
    private final String creadoEn;

    /** Crea un negocio con todos sus campos. */
    public Negocio(@NonNull String id, @NonNull String idUsuario, @NonNull String nombre,
                   @Nullable String descripcion, @NonNull BigDecimal latitud,
                   @NonNull BigDecimal longitud, @Nullable String direccion,
                   @NonNull String estado, @Nullable String creadoEn) {
        this.id = id == null ? "" : id;
        this.idUsuario = idUsuario == null ? "" : idUsuario;
        this.nombre = nombre == null ? "" : nombre;
        this.descripcion = descripcion;
        this.latitud = latitud == null ? BigDecimal.ZERO : latitud;
        this.longitud = longitud == null ? BigDecimal.ZERO : longitud;
        this.direccion = direccion;
        this.estado = estado == null || estado.isEmpty() ? ESTADO_EN_REVISION : estado;
        this.creadoEn = creadoEn;
    }

    /** UUID del negocio; vacío cuando todavía no se guardó. */
    @NonNull
    public String getId() {
        return id;
    }

    /** UUID del vendedor propietario. */
    @NonNull
    public String getIdUsuario() {
        return idUsuario;
    }

    /** Nombre visible del puesto. */
    @NonNull
    public String getNombre() {
        return nombre;
    }

    /** Descripción opcional del puesto. */
    @Nullable
    public String getDescripcion() {
        return descripcion;
    }

    /** Latitud DECIMAL(10,8). */
    @NonNull
    public BigDecimal getLatitud() {
        return latitud;
    }

    /** Longitud DECIMAL(11,8). */
    @NonNull
    public BigDecimal getLongitud() {
        return longitud;
    }

    /** Referencia escrita: calle, pasillo y puesto. */
    @Nullable
    public String getDireccion() {
        return direccion;
    }

    /** Activo, Suspendido o En revisión. */
    @NonNull
    public String getEstado() {
        return estado;
    }

    /** Fecha de creación ya formateada para la interfaz; puede ser nula. */
    @Nullable
    public String getCreadoEn() {
        return creadoEn;
    }

    /** Latitud como double para el mapa OSM. */
    public double latitudDouble() {
        return latitud.doubleValue();
    }

    /** Longitud como double para el mapa OSM. */
    public double longitudDouble() {
        return longitud.doubleValue();
    }

    /** Indica si el estado es uno de los tres definidos en el enunciado. */
    public static boolean estadoValido(String estado) {
        return ESTADO_ACTIVO.equals(estado) || ESTADO_SUSPENDIDO.equals(estado)
                || ESTADO_EN_REVISION.equals(estado);
    }
}
