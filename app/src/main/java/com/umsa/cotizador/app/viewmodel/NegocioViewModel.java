package com.umsa.cotizador.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.repository.NegocioRepository;

import java.util.Collections;
import java.util.List;

/** Estado de negocios y puestos para la interfaz del vendedor (MVVM). */
public final class NegocioViewModel extends ViewModel {
    private final NegocioRepository repositorio;
    private final MutableLiveData<List<Negocio>> negocios = new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Negocio> guardado = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);

    /** Inyecta el repositorio; la UI no conoce PostgREST ni Auth0. */
    public NegocioViewModel(NegocioRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Negocios propios del vendedor. */
    public LiveData<List<Negocio>> getNegocios() {
        return negocios;
    }

    /** Último negocio creado o editado correctamente. */
    public LiveData<Negocio> getGuardado() {
        return guardado;
    }

    /** Mensaje de error listo para mostrar. */
    public LiveData<String> getError() {
        return error;
    }

    /** true mientras se espera una operación de red. */
    public LiveData<Boolean> getCargando() {
        return cargando;
    }

    /** Carga los negocios del vendedor con sesión activa. */
    public void cargarPropios() {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.listarPropios(new Callback<List<Negocio>>() {
            @Override public void onExito(List<Negocio> dato) {
                cargando.setValue(false);
                negocios.setValue(dato == null ? Collections.emptyList() : dato);
            }
            @Override public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Crea o edita un negocio según tenga o no identificador. */
    public void guardar(Negocio negocio) {
        cargando.setValue(true);
        error.setValue(null);
        Callback<Negocio> alGuardar = new Callback<Negocio>() {
            @Override public void onExito(Negocio dato) {
                cargando.setValue(false);
                guardado.setValue(dato);
                cargarPropios();
            }
            @Override public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        };
        if (negocio == null || negocio.getId().isEmpty()) {
            repositorio.crear(negocio, alGuardar);
        } else {
            repositorio.actualizar(negocio, new Callback<Void>() {
                @Override public void onExito(Void dato) {
                    cargando.setValue(false);
                    guardado.setValue(negocio);
                    cargarPropios();
                }
                @Override public void onError(String mensaje) {
                    cargando.setValue(false);
                    error.setValue(mensaje);
                }
            });
        }
    }

    /** Elimina un negocio propio y vuelve a cargar el listado. */
    public void eliminar(String idNegocio) {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.eliminar(idNegocio, new Callback<Void>() {
            @Override public void onExito(Void dato) {
                cargando.setValue(false);
                cargarPropios();
            }
            @Override public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Reinicia el evento de guardado tras navegar de regreso al listado. */
    public void limpiarGuardado() {
        guardado.setValue(null);
    }

    /** true cuando el rol de la sesión permite registrar negocios. */
    public boolean puedeGestionar() {
        return repositorio.puedeGestionar();
    }
}
