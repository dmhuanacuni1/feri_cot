package com.umsa.cotizador.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.ImagenSubida;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.repository.ProductoRepository;

import java.util.Collections;
import java.util.List;

/** Estado del catálogo de productos y publicaciones del vendedor (MVVM). */
public final class ProductoViewModel extends ViewModel {
    private final ProductoRepository repositorio;
    private final MutableLiveData<List<Publicacion>> publicaciones =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<Categoria>> categorias =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Publicacion> guardado = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);

    /** Inyecta el repositorio del catálogo; la UI no conoce PostgREST ni Storage. */
    public ProductoViewModel(ProductoRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Publicaciones del negocio seleccionado. */
    public LiveData<List<Publicacion>> getPublicaciones() {
        return publicaciones;
    }

    /** Categorías disponibles para el selector del formulario. */
    public LiveData<List<Categoria>> getCategorias() {
        return categorias;
    }

    /** Última publicación creada o editada correctamente. */
    public LiveData<Publicacion> getGuardado() {
        return guardado;
    }

    /** Mensaje de error listo para mostrar en la interfaz. */
    public LiveData<String> getError() {
        return error;
    }

    /** true mientras se ejecuta una operación de red. */
    public LiveData<Boolean> getCargando() {
        return cargando;
    }

    /** Carga las categorías disponibles para el formulario de productos. */
    public void cargarCategorias() {
        repositorio.listarCategorias(new Callback<List<Categoria>>() {
            @Override
            public void onExito(List<Categoria> dato) {
                categorias.setValue(dato == null ? Collections.emptyList() : dato);
            }

            @Override
            public void onError(String mensaje) {
                error.setValue(mensaje);
            }
        });
    }

    /** Carga las publicaciones pertenecientes al negocio indicado. */
    public void cargarPorNegocio(String idNegocio) {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.listarPorNegocio(idNegocio, new Callback<List<Publicacion>>() {
            @Override
            public void onExito(List<Publicacion> dato) {
                cargando.setValue(false);
                publicaciones.setValue(dato == null ? Collections.emptyList() : dato);
            }

            @Override
            public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Crea o edita una publicación según tenga o no identificador. */
    public void guardar(String idNegocio, String nombreCategoria, Publicacion publicacion,
                        List<ImagenSubida> imagenes) {
        cargando.setValue(true);
        error.setValue(null);
        if (publicacion == null || publicacion.getId().isEmpty()) {
            repositorio.crear(idNegocio, nombreCategoria, publicacion, imagenes,
                    new Callback<Publicacion>() {
                        @Override
                        public void onExito(Publicacion dato) {
                            cargando.setValue(false);
                            guardado.setValue(dato);
                            cargarPorNegocio(idNegocio);
                        }

                        @Override
                        public void onError(String mensaje) {
                            cargando.setValue(false);
                            error.setValue(mensaje);
                        }
                    });
            return;
        }
        repositorio.actualizar(nombreCategoria, publicacion, imagenes, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                cargando.setValue(false);
                guardado.setValue(publicacion);
                cargarPorNegocio(idNegocio);
            }

            @Override
            public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Elimina una publicación propia y recarga el catálogo del negocio. */
    public void eliminar(String idNegocio, String idPublicacion) {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.eliminar(idPublicacion, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                cargando.setValue(false);
                cargarPorNegocio(idNegocio);
            }

            @Override
            public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Reinicia el evento de guardado tras navegar de regreso al listado. */
    public void limpiarGuardado() {
        guardado.setValue(null);
    }

    /** true cuando el rol de la sesión permite gestionar productos. */
    public boolean puedeGestionar() {
        return repositorio.puedeGestionar();
    }
}
