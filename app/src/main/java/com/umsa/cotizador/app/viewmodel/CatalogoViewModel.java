package com.umsa.cotizador.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.ProveedorRepositorio;
import com.umsa.cotizador.app.data.RepositorioCatalogo;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.util.OrdenadorPublicaciones;

import java.util.ArrayList;
import java.util.List;

/** MVVM: expone LiveData al Activity y delega el origen de datos al repositorio. */
public final class CatalogoViewModel extends AndroidViewModel {
    private final RepositorioCatalogo repositorio;
    private final MutableLiveData<List<Publicacion>> resultados = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<String> error = new MutableLiveData<>("");

    private String texto = "";
    private double minimo = 0;
    private double maximo = Double.MAX_VALUE;
    private String orden = OrdenadorPublicaciones.MENOR_A_MAYOR;

    public CatalogoViewModel(@NonNull Application application) {
        super(application);
        repositorio = ProveedorRepositorio.catalogo(application);
    }

    public LiveData<List<Publicacion>> getResultados() { return resultados; }
    public LiveData<String> getError() { return error; }

    public void buscar(String texto, double minimo, double maximo) {
        this.texto = texto == null ? "" : texto.trim();
        this.minimo = minimo;
        this.maximo = maximo <= 0 ? Double.MAX_VALUE : maximo;
        repositorio.buscar(this.texto, this.minimo, this.maximo, orden,
                new Callback<List<Publicacion>>() {
                    @Override
                    public void onExito(List<Publicacion> dato) {
                        resultados.postValue(dato);
                        error.postValue("");
                    }

                    @Override
                    public void onError(String mensaje) {
                        resultados.postValue(new ArrayList<Publicacion>());
                        error.postValue(mensaje);
                    }
                });
    }

    public void cambiarOrden(String nuevoOrden) {
        this.orden = nuevoOrden;
        buscar(texto, minimo, maximo);
    }

    public String getOrden() { return orden; }

    public void publicacionesDeProducto(String idProducto, Callback<List<Publicacion>> callback) {
        repositorio.publicacionesDeProducto(idProducto, callback);
    }
}
