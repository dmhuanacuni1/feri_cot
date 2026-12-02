package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Comentario;
import com.umsa.cotizador.app.data.model.ResumenCalificaciones;

import java.util.List;

/** Casos de uso de calificaciones, comentarios y reportes comunitarios (Módulo 11). */
public interface ResenasRepository {
    /** Carga el promedio de calificaciones y la valoración propia del usuario en sesión. */
    void cargarResumenCalificaciones(String idProducto, Callback<ResumenCalificaciones> callback);

    /** Registra o actualiza la calificación (1..5) del comprador autenticado. */
    void calificar(String idProducto, int puntaje, Callback<Void> callback);

    /** Lista los comentarios recientes de un producto. */
    void listarComentarios(String idProducto, Callback<List<Comentario>> callback);

    /** Publica un comentario del comprador autenticado sobre precio, existencia o veracidad. */
    void comentar(String idProducto, String idPublicacion, String texto, String tipo,
                  Callback<Void> callback);

    /** Elimina un comentario propio del comprador autenticado. */
    void eliminarComentario(String idComentario, Callback<Void> callback);

    /** Envía un reporte de veracidad contra un puesto al administrador. */
    void reportarPuesto(String idNegocio, String motivo, Callback<Void> callback);

    /** true cuando existe una sesión autenticada apta para calificar, comentar o reportar. */
    boolean estaAutenticado();

    /** UUID del usuario autenticado o cadena vacía si navega como anónimo. */
    String idUsuarioActual();
}
