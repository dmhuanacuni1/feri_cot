package com.umsa.cotizador.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.MarcadorPuesto;
import com.umsa.cotizador.app.data.repository.MapaRepository;

import java.util.Collections;
import java.util.List;

/** Estado de marcadores geográficos para el mapa de puestos (MVVM). */
public final class MapaViewModel extends ViewModel {
    private final MapaRepository repositorio;
    private final MutableLiveData<List<MarcadorPuesto>> marcadores =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();

    /** Inyecta el repositorio del mapa; la UI no conoce PostgREST. */
    public MapaViewModel(MapaRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Lista de puestos activos con coordenadas válidas que ofrecen el producto. */
    public LiveData<List<MarcadorPuesto>> getMarcadores() {
        return marcadores;
    }

    /** true mientras se consultan los puestos del producto. */
    public LiveData<Boolean> getCargando() {
        return cargando;
    }

    /** Mensaje de error listo para mostrar en pantalla. */
    public LiveData<String> getError() {
        return error;
    }

    /** Carga los marcadores de los negocios que tienen el producto indicado. */
    public void cargarPuestos(String idProducto, String nombreProducto) {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.cargarMarcadores(idProducto, nombreProducto,
                new Callback<List<MarcadorPuesto>>() {
                    @Override
                    public void onExito(List<MarcadorPuesto> dato) {
                        cargando.setValue(false);
                        marcadores.setValue(dato == null ? Collections.emptyList() : dato);
                    }

                    @Override
                    public void onError(String mensaje) {
                        cargando.setValue(false);
                        error.setValue(mensaje);
                    }
                });
    }
}
