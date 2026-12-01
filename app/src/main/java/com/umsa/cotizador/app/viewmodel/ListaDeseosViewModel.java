package com.umsa.cotizador.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.ListaDeseos;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.repository.ListaDeseosRepository;

import java.math.BigDecimal;
import java.util.Collections;

/** Estado de Lista de Deseos y generación de cotizaciones en PDF (MVVM). */
public final class ListaDeseosViewModel extends ViewModel {
    private final ListaDeseosRepository repositorio;
    private final MutableLiveData<ListaDeseos> lista = new MutableLiveData<>(
            new ListaDeseos("", null, null, ListaDeseos.ESTADO_ABIERTA,
                    Collections.emptyList(), BigDecimal.ZERO));
    private final MutableLiveData<ListaDeseos> cotizacionLista = new MutableLiveData<>();
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<Boolean> requiereLogin = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> agregado = new MutableLiveData<>(false);

    /** Inyecta el repositorio de lista de deseos; la UI no conoce SharedPreferences ni RPCs. */
    public ListaDeseosViewModel(ListaDeseosRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Estado actual de la lista de deseos con ítems y total estimado. */
    public LiveData<ListaDeseos> getLista() {
        return lista;
    }

    /** Evento emitido cuando la cotización está lista para exportarse a PDF. */
    public LiveData<ListaDeseos> getCotizacionLista() {
        return cotizacionLista;
    }

    /** true mientras se carga o sincroniza la lista. */
    public LiveData<Boolean> getCargando() {
        return cargando;
    }

    /** Mensaje de error o validación listo para mostrar. */
    public LiveData<String> getError() {
        return error;
    }

    /** true cuando el usuario anónimo alcanzó las 3 cotizaciones y debe autenticarse. */
    public LiveData<Boolean> getRequiereLogin() {
        return requiereLogin;
    }

    /** Evento emitido tras agregar un producto desde búsqueda o comparación. */
    public LiveData<Boolean> getAgregado() {
        return agregado;
    }

    /** Carga la lista local o sincronizada si existe sesión activa. */
    public void cargar() {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.cargar(new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                cargando.setValue(false);
                if (dato != null) {
                    lista.setValue(dato);
                }
            }

            @Override
            public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Agrega una publicación a la lista de deseos. */
    public void agregar(Publicacion publicacion) {
        error.setValue(null);
        repositorio.agregar(publicacion, new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                if (dato != null) {
                    lista.setValue(dato);
                }
                agregado.setValue(true);
            }

            @Override
            public void onError(String mensaje) {
                error.setValue(mensaje);
            }
        });
    }

    /** Cambia la cantidad de un ítem existente. */
    public void cambiarCantidad(String idPublicacion, int delta) {
        error.setValue(null);
        repositorio.cambiarCantidad(idPublicacion, delta, new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                if (dato != null) {
                    lista.setValue(dato);
                }
            }

            @Override
            public void onError(String mensaje) {
                error.setValue(mensaje);
            }
        });
    }

    /** Elimina un ítem de la lista de deseos. */
    public void eliminar(String idPublicacion) {
        error.setValue(null);
        repositorio.eliminar(idPublicacion, new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                if (dato != null) {
                    lista.setValue(dato);
                }
            }

            @Override
            public void onError(String mensaje) {
                error.setValue(mensaje);
            }
        });
    }

    /** Vacía la lista de deseos actual. */
    public void vaciar() {
        error.setValue(null);
        repositorio.vaciar(new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                if (dato != null) {
                    lista.setValue(dato);
                }
            }

            @Override
            public void onError(String mensaje) {
                error.setValue(mensaje);
            }
        });
    }

    /** Registra una cotización y emite el evento de exportación PDF si procede. */
    public void generarCotizacion() {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.generarCotizacion(new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                cargando.setValue(false);
                cotizacionLista.setValue(dato);
            }

            @Override
            public void onError(String mensaje) {
                cargando.setValue(false);
                if (mensaje != null && mensaje.startsWith(ListaDeseosRepository.ERROR_LIMITE_ANONIMO)) {
                    requiereLogin.setValue(true);
                    error.setValue(mensaje.substring(
                            ListaDeseosRepository.ERROR_LIMITE_ANONIMO.length()));
                } else {
                    error.setValue(mensaje);
                }
            }
        });
    }

    /** Limpia eventos puntuales tras ser consumidos por la vista. */
    public void limpiarEventos() {
        cotizacionLista.setValue(null);
        requiereLogin.setValue(false);
        agregado.setValue(false);
    }

    /** Cantidad de cotizaciones anónimas registradas. */
    public int getCotizacionesAnonimas() {
        return repositorio.getCotizacionesAnonimas();
    }

    /** true cuando el usuario tiene sesión activa en Auth0. */
    public boolean esUsuarioAutenticado() {
        return repositorio.esUsuarioAutenticado();
    }
}
