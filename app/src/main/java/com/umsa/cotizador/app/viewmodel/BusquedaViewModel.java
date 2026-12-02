package com.umsa.cotizador.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.repository.BusquedaRepository;
import com.umsa.cotizador.app.utils.OrdenadorBusqueda;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Estado de búsqueda, filtros opcionales y ordenamiento por precio (MVVM). */
public final class BusquedaViewModel extends ViewModel {
    private final BusquedaRepository repositorio;
    private final MutableLiveData<List<ResultadoBusqueda>> resultados =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<Categoria>> categorias =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> cargandoMas = new MutableLiveData<>(false);
    private final MutableLiveData<Boolean> hayMas = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<String> ordenActual =
            new MutableLiveData<>(FiltroBusqueda.ORDEN_PRECIO_ASC);

    private final List<ResultadoBusqueda> acumulado = new ArrayList<>();
    private String textoActual = "";
    private String idCategoriaActual;
    private BigDecimal minimoActual;
    private BigDecimal maximoActual;
    private String ordenSeleccionado = FiltroBusqueda.ORDEN_PRECIO_ASC;
    private int generacion;

    /** Inyecta el repositorio de búsqueda; la UI no conoce PostgREST. */
    public BusquedaViewModel(BusquedaRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Resultados ordenados con la opción más barata marcada. */
    public LiveData<List<ResultadoBusqueda>> getResultados() {
        return resultados;
    }

    /** Categorías disponibles para el filtro opcional. */
    public LiveData<List<Categoria>> getCategorias() {
        return categorias;
    }

    /** true mientras se ejecuta una búsqueda inicial. */
    public LiveData<Boolean> getCargando() {
        return cargando;
    }

    /** true mientras se solicita la siguiente página. */
    public LiveData<Boolean> getCargandoMas() {
        return cargandoMas;
    }

    /** true cuando podría haber más páginas disponibles. */
    public LiveData<Boolean> getHayMas() {
        return hayMas;
    }

    /** Mensaje de error listo para mostrar en pantalla. */
    public LiveData<String> getError() {
        return error;
    }

    /** Orden vigente ({@code asc} o {@code desc}). */
    public LiveData<String> getOrdenActual() {
        return ordenActual;
    }

    /** Carga el catálogo de categorías para el selector de filtro. */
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

    /** Ejecuta una búsqueda desde la primera página con los filtros indicados. */
    public void buscar(String texto, String idCategoria, BigDecimal minimo, BigDecimal maximo,
                       String orden) {
        this.textoActual = texto == null ? "" : texto.trim();
        this.idCategoriaActual = idCategoria == null || idCategoria.trim().isEmpty()
                ? null : idCategoria.trim();
        this.minimoActual = minimo;
        this.maximoActual = maximo;
        this.ordenSeleccionado = FiltroBusqueda.ORDEN_PRECIO_DESC.equals(orden)
                ? FiltroBusqueda.ORDEN_PRECIO_DESC : FiltroBusqueda.ORDEN_PRECIO_ASC;
        ordenActual.setValue(ordenSeleccionado);

        final int gen = ++generacion;
        acumulado.clear();
        cargando.setValue(true);
        cargandoMas.setValue(false);
        hayMas.setValue(false);
        error.setValue(null);

        FiltroBusqueda filtro = new FiltroBusqueda(
                textoActual, idCategoriaActual, minimoActual, maximoActual,
                ordenSeleccionado, FiltroBusqueda.LIMITE_DEFECTO, 0);
        repositorio.buscar(filtro, new Callback<List<ResultadoBusqueda>>() {
            @Override
            public void onExito(List<ResultadoBusqueda> dato) {
                if (gen != generacion) {
                    return;
                }
                cargando.setValue(false);
                acumulado.clear();
                if (dato != null) {
                    acumulado.addAll(dato);
                }
                resultados.setValue(new ArrayList<>(acumulado));
                hayMas.setValue(dato != null && dato.size() >= FiltroBusqueda.LIMITE_DEFECTO);
            }

            @Override
            public void onError(String mensaje) {
                if (gen != generacion) {
                    return;
                }
                cargando.setValue(false);
                acumulado.clear();
                resultados.setValue(Collections.emptyList());
                hayMas.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Cambia el orden de precio y vuelve a consultar desde el inicio. */
    public void cambiarOrden(String nuevoOrden) {
        String normalizado = FiltroBusqueda.ORDEN_PRECIO_DESC.equals(nuevoOrden)
                ? FiltroBusqueda.ORDEN_PRECIO_DESC : FiltroBusqueda.ORDEN_PRECIO_ASC;
        if (normalizado.equals(ordenSeleccionado) && !acumulado.isEmpty()) {
            return;
        }
        buscar(textoActual, idCategoriaActual, minimoActual, maximoActual, normalizado);
    }

    /** Solicita la siguiente página manteniendo el orden y resaltando la opción más barata. */
    public void cargarMas() {
        if (Boolean.TRUE.equals(cargando.getValue())
                || Boolean.TRUE.equals(cargandoMas.getValue())) {
            return;
        }
        final int gen = generacion;
        cargandoMas.setValue(true);
        error.setValue(null);

        FiltroBusqueda filtro = new FiltroBusqueda(
                textoActual, idCategoriaActual, minimoActual, maximoActual,
                ordenSeleccionado, FiltroBusqueda.LIMITE_DEFECTO, acumulado.size());
        repositorio.buscar(filtro, new Callback<List<ResultadoBusqueda>>() {
            @Override
            public void onExito(List<ResultadoBusqueda> dato) {
                if (gen != generacion) {
                    return;
                }
                cargandoMas.setValue(false);
                if (dato != null) {
                    for (ResultadoBusqueda item : dato) {
                        if (!contienePublicacion(item.getPublicacion().getId())) {
                            acumulado.add(item);
                        }
                    }
                }
                List<ResultadoBusqueda> reordenados = OrdenadorBusqueda.ordenarYMarcarMasBarato(
                        acumulado, ordenSeleccionado);
                acumulado.clear();
                acumulado.addAll(reordenados);
                resultados.setValue(new ArrayList<>(acumulado));
                hayMas.setValue(dato != null && dato.size() >= FiltroBusqueda.LIMITE_DEFECTO);
            }

            @Override
            public void onError(String mensaje) {
                if (gen != generacion) {
                    return;
                }
                cargandoMas.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Verifica si la publicación ya fue acumulada en páginas previas. */
    private boolean contienePublicacion(String idPublicacion) {
        for (ResultadoBusqueda item : acumulado) {
            if (item.getPublicacion().getId().equals(idPublicacion)) {
                return true;
            }
        }
        return false;
    }
}
