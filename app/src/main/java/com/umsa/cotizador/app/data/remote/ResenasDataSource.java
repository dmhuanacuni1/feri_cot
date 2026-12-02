package com.umsa.cotizador.app.data.remote;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Comentario;
import com.umsa.cotizador.app.data.model.ResumenCalificaciones;

import java.util.List;

/** Fuente remota para calificaciones, comentarios de compradores y reportes de puestos. */
public interface ResenasDataSource {
    /** Carga el resumen de calificaciones del producto y el voto propio si se envía usuario. */
    void cargarResumenCalificaciones(String idProducto, String idUsuarioOpcional,
                                     Callback<ResumenCalificaciones> callback);

    /** Registra o actualiza la calificación (1..5) de un comprador sobre un producto. */
    void guardarCalificacion(String idUsuario, String idProducto, int puntaje,
                             Callback<Void> callback);

    /** Lista los comentarios recientes asociados a un producto. */
    void listarComentarios(String idProducto, Callback<List<Comentario>> callback);

    /** Publica un nuevo comentario sobre precio, existencia o veracidad. */
    void crearComentario(String idUsuario, String idProducto, String idPublicacion,
                         String texto, String tipo, Callback<Void> callback);

    /** Elimina un comentario existente. */
    void eliminarComentario(String idComentario, Callback<Void> callback);

    /** Registra un reporte de veracidad contra un negocio para revisión del administrador. */
    void enviarReporte(String idUsuario, String idNegocio, String motivo,
                       Callback<Void> callback);
}
