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
    private final MutableLiveData<Boolean> hayMas = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> cargandoMas = new MutableLiveData<>(false);

    private String texto = "";
    private double minimo = 0;
    private double maximo = Double.MAX_VALUE;
    private String orden = OrdenadorPublicaciones.MENOR_A_MAYOR;

    private final List<Publicacion> acumulado = new ArrayList<>();
    private boolean cargando = false;
    private int generacion = 0;

    public CatalogoViewModel(@NonNull Application application) {
        super(application);
        repositorio = ProveedorRepositorio.catalogo(application);
    }

    public LiveData<List<Publicacion>> getResultados() { return resultados; }
    public LiveData<String> getError() { return error; }
    public LiveData<Boolean> getHayMas() { return hayMas; }
    public LiveData<Boolean> getCargandoMas() { return cargandoMas; }

    public void buscar(String texto, double minimo, double maximo) {
        this.texto = texto == null ? "" : texto.trim();
        this.minimo = minimo;
        this.maximo = maximo <= 0 ? Double.MAX_VALUE : maximo;
        final int gen = ++generacion;
        acumulado.clear();
        cargando = false;
        hayMas.postValue(false);
        repositorio.buscar(this.texto, this.minimo, this.maximo, orden,
                RepositorioCatalogo.PAGINA, 0, new Callback<List<Publicacion>>() {
                    @Override
                    public void onExito(List<Publicacion> dato) {
                        if (gen != generacion) return;
                        acumulado.clear();
                        acumulado.addAll(dato);
                        resultados.postValue(new ArrayList<>(acumulado));
                        hayMas.postValue(dato.size() >= RepositorioCatalogo.PAGINA);
                        error.postValue("");
                    }

                    @Override
                    public void onError(String mensaje) {
                        if (gen != generacion) return;
                        acumulado.clear();
                        resultados.postValue(new ArrayList<Publicacion>());
                        hayMas.postValue(false);
                        error.postValue(mensaje);
                    }
                });
    }

    /** Pide la siguiente página sin perder los resultados ya mostrados. */
    public void cargarMas() {
        if (cargando) return;
        cargando = true;
        cargandoMas.postValue(true);
        final int gen = generacion;
        final int desplazamiento = acumulado.size();
        repositorio.buscar(texto, minimo, maximo, orden, RepositorioCatalogo.PAGINA,
                desplazamiento, new Callback<List<Publicacion>>() {
                    @Override
                    public void onExito(List<Publicacion> dato) {
                        cargando = false;
                        cargandoMas.postValue(false);
                        if (gen != generacion) return;
                        for (Publicacion publicacion : dato) {
                            if (!contiene(publicacion.getId())) acumulado.add(publicacion);
                        }
                        resultados.postValue(new ArrayList<>(acumulado));
                        hayMas.postValue(dato.size() >= RepositorioCatalogo.PAGINA);
                    }

                    @Override
                    public void onError(String mensaje) {
                        cargando = false;
                        cargandoMas.postValue(false);
                        if (gen != generacion) return;
                        error.postValue(mensaje);
                    }
                });
    }

    private boolean contiene(String id) {
        for (Publicacion publicacion : acumulado) {
            if (publicacion.getId().equals(id)) return true;
        }
        return false;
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
