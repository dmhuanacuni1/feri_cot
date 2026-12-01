package com.umsa.cotizador.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Comentario;
import com.umsa.cotizador.app.data.model.ResumenCalificaciones;
import com.umsa.cotizador.app.data.repository.ResenasRepository;

import java.util.Collections;
import java.util.List;

/** Estado de calificaciones, comentarios y reportes por producto/puesto (MVVM). */
public final class ResenasViewModel extends ViewModel {
    private final ResenasRepository repositorio;
    private final MutableLiveData<ResumenCalificaciones> resumen = new MutableLiveData<>();
    private final MutableLiveData<List<Comentario>> comentarios =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<String> aviso = new MutableLiveData<>();

    /** Inyecta el repositorio de reseñas y reportes comunitarios. */
    public ResenasViewModel(ResenasRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Resumen agregado de estrellas y calificación propia. */
    public LiveData<ResumenCalificaciones> getResumenCalificaciones() {
        return resumen;
    }

    /** Comentarios visibles para el producto actual. */
    public LiveData<List<Comentario>> getComentarios() {
        return comentarios;
    }

    /** true mientras hay una petición en curso. */
    public LiveData<Boolean> getCargando() {
        return cargando;
    }

    /** Mensaje de error listo para mostrar en pantalla. */
    public LiveData<String> getError() {
        return error;
    }

    /** Mensaje de confirmación tras guardar valoración, comentario o reporte. */
    public LiveData<String> getAviso() {
        return aviso;
    }

    /** true cuando el comprador inició sesión. */
    public boolean estaAutenticado() {
        return repositorio.estaAutenticado();
    }

    /** UUID del usuario autenticado o vacío si es anónimo. */
    public String getIdUsuarioActual() {
        return repositorio.idUsuarioActual();
    }

    /** Carga calificaciones y comentarios del producto indicado. */
    public void cargar(String idProducto) {
        iniciarCarga();
        repositorio.cargarResumenCalificaciones(idProducto,
                new Callback<ResumenCalificaciones>() {
                    @Override
                    public void onExito(ResumenCalificaciones dato) {
                        resumen.setValue(dato);
                        cargarComentarios(idProducto);
                    }

                    @Override
                    public void onError(String mensaje) {
                        cargarComentarios(idProducto);
                        error.setValue(mensaje);
                    }
                });
    }

    /** Guarda la calificación (1..5) y recarga el resumen y comentarios. */
    public void calificar(String idProducto, int puntaje) {
        iniciarCarga();
        repositorio.calificar(idProducto, puntaje, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                aviso.setValue("Calificación guardada");
                cargar(idProducto);
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    /** Guarda calificación y opcionalmente publica un comentario si el texto no está vacío. */
    public void guardarValoracionYComentario(String idProducto, String idPublicacion,
                                             int puntaje, String texto, String tipo) {
        iniciarCarga();
        String limpio = texto == null ? "" : texto.trim();
        repositorio.calificar(idProducto, puntaje, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                if (limpio.isEmpty()) {
                    aviso.setValue("Calificación guardada");
                    cargar(idProducto);
                    return;
                }
                repositorio.comentar(idProducto, idPublicacion, limpio, tipo,
                        new Callback<Void>() {
                            @Override
                            public void onExito(Void ignorado) {
                                aviso.setValue("Calificación y comentario guardados");
                                cargar(idProducto);
                            }

                            @Override
                            public void onError(String mensaje) {
                                fallar(mensaje);
                            }
                        });
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    /** Elimina un comentario propio y recarga el listado. */
    public void eliminarComentario(String idProducto, String idComentario) {
        iniciarCarga();
        repositorio.eliminarComentario(idComentario, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                aviso.setValue("Comentario eliminado");
                cargar(idProducto);
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    /** Envía un reporte de veracidad contra el puesto al administrador. */
    public void reportarPuesto(String idNegocio, String motivo) {
        iniciarCarga();
        repositorio.reportarPuesto(idNegocio, motivo, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                cargando.setValue(false);
                aviso.setValue("Reporte enviado al administrador");
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    private void cargarComentarios(String idProducto) {
        repositorio.listarComentarios(idProducto, new Callback<List<Comentario>>() {
            @Override
            public void onExito(List<Comentario> dato) {
                cargando.setValue(false);
                comentarios.setValue(dato == null ? Collections.emptyList() : dato);
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    private void iniciarCarga() {
        cargando.setValue(true);
        error.setValue(null);
    }

    private void fallar(String mensaje) {
        cargando.setValue(false);
        error.setValue(mensaje);
    }
}
