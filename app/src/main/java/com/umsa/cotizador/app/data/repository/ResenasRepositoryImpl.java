package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Comentario;
import com.umsa.cotizador.app.data.model.ResumenCalificaciones;
import com.umsa.cotizador.app.data.remote.ResenasDataSource;
import com.umsa.cotizador.app.utils.Validaciones;

import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Repositorio de calificaciones, comentarios y reportes con verificación de sesión
 * e inyección por constructor (Módulo 11).
 */
public final class ResenasRepositoryImpl implements ResenasRepository {
    private static final String REQUIERE_LOGIN =
            "Inicia sesión para calificar, comentar o reportar.";
    private static final int MAX_COMENTARIO = 500;
    private static final int MAX_MOTIVO = 500;

    private final ResenasDataSource remoto;
    private final SesionStore sesion;
    private final ExecutorService executor;
    private final MainDispatcher dispatcher;

    /** Crea el repositorio con todas sus dependencias inyectadas. */
    public ResenasRepositoryImpl(ResenasDataSource remoto, SesionStore sesion,
                                 ExecutorService executor, MainDispatcher dispatcher) {
        this.remoto = remoto;
        this.sesion = sesion;
        this.executor = executor;
        this.dispatcher = dispatcher;
    }

    @Override
    public void cargarResumenCalificaciones(String idProducto,
                                            Callback<ResumenCalificaciones> callback) {
        if (!Validaciones.noVacio(idProducto)) {
            fallar(callback, "Producto no identificado.");
            return;
        }
        String idUsuario = idUsuarioActual();
        executor.execute(() -> remoto.cargarResumenCalificaciones(
                idProducto, idUsuario, reenviar(callback)));
    }

    @Override
    public void calificar(String idProducto, int puntaje, Callback<Void> callback) {
        if (!estaAutenticado()) {
            fallar(callback, REQUIERE_LOGIN);
            return;
        }
        if (!Validaciones.noVacio(idProducto)) {
            fallar(callback, "Producto no identificado.");
            return;
        }
        if (puntaje < 1 || puntaje > 5) {
            fallar(callback, "Selecciona una calificación entre 1 y 5 estrellas.");
            return;
        }
        String idUsuario = sesion.idUsuario();
        executor.execute(() -> remoto.guardarCalificacion(
                idUsuario, idProducto, puntaje, reenviar(callback)));
    }

    @Override
    public void listarComentarios(String idProducto, Callback<List<Comentario>> callback) {
        if (!Validaciones.noVacio(idProducto)) {
            fallar(callback, "Producto no identificado.");
            return;
        }
        executor.execute(() -> remoto.listarComentarios(idProducto, reenviar(callback)));
    }

    @Override
    public void comentar(String idProducto, String idPublicacion, String texto, String tipo,
                         Callback<Void> callback) {
        if (!estaAutenticado()) {
            fallar(callback, REQUIERE_LOGIN);
            return;
        }
        if (!Validaciones.noVacio(idProducto)) {
            fallar(callback, "Producto no identificado.");
            return;
        }
        String limpio = texto == null ? "" : texto.trim();
        if (limpio.isEmpty() || limpio.length() > MAX_COMENTARIO) {
            fallar(callback, "Escribe un comentario de hasta 500 caracteres.");
            return;
        }
        if (!Comentario.tipoValido(tipo)) {
            fallar(callback, "Selecciona un tipo de comentario válido.");
            return;
        }
        String idUsuario = sesion.idUsuario();
        executor.execute(() -> remoto.crearComentario(
                idUsuario, idProducto, idPublicacion, limpio, tipo, reenviar(callback)));
    }

    @Override
    public void eliminarComentario(String idComentario, Callback<Void> callback) {
        if (!estaAutenticado()) {
            fallar(callback, REQUIERE_LOGIN);
            return;
        }
        if (!Validaciones.noVacio(idComentario)) {
            fallar(callback, "Comentario no identificado.");
            return;
        }
        executor.execute(() -> remoto.eliminarComentario(idComentario, reenviar(callback)));
    }

    @Override
    public void reportarPuesto(String idNegocio, String motivo, Callback<Void> callback) {
        if (!estaAutenticado()) {
            fallar(callback, REQUIERE_LOGIN);
            return;
        }
        if (!Validaciones.noVacio(idNegocio)) {
            fallar(callback, "Este puesto no tiene identificador para reportar.");
            return;
        }
        String limpio = motivo == null ? "" : motivo.trim();
        if (limpio.isEmpty() || limpio.length() > MAX_MOTIVO) {
            fallar(callback, "Describe el motivo del reporte (máximo 500 caracteres).");
            return;
        }
        String idUsuario = sesion.idUsuario();
        executor.execute(() -> remoto.enviarReporte(
                idUsuario, idNegocio, limpio, reenviar(callback)));
    }

    @Override
    public boolean estaAutenticado() {
        return sesion.haySesion() && Validaciones.noVacio(sesion.idUsuario());
    }

    @Override
    public String idUsuarioActual() {
        return estaAutenticado() ? sesion.idUsuario() : "";
    }

    private <T> Callback<T> reenviar(Callback<T> destino) {
        return new Callback<T>() {
            @Override
            public void onExito(T dato) {
                dispatcher.ejecutar(() -> destino.onExito(dato));
            }

            @Override
            public void onError(String mensaje) {
                fallar(destino, mensaje);
            }
        };
    }

    private <T> void fallar(Callback<T> callback, String mensaje) {
        dispatcher.ejecutar(() -> callback.onError(mensaje));
    }
}
