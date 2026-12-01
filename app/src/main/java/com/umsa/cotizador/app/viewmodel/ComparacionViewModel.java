package com.umsa.cotizador.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ResumenComparacion;
import com.umsa.cotizador.app.data.repository.ComparacionRepository;

import java.math.BigDecimal;
import java.util.Collections;

/** Estado de comparación de precios entre puestos activos (MVVM). */
public final class ComparacionViewModel extends ViewModel {
    private final ComparacionRepository repositorio;
    private final MutableLiveData<ResumenComparacion> resumen = new MutableLiveData<>(
            new ResumenComparacion("", Collections.emptyList(),
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO));
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<String> ordenActual =
            new MutableLiveData<>(FiltroBusqueda.ORDEN_PRECIO_ASC);

    private String idProductoActual = "";
    private String nombreProductoActual = "";
    private String ordenSeleccionado = FiltroBusqueda.ORDEN_PRECIO_ASC;

    /** Inyecta el repositorio de comparación; la UI no conoce PostgREST. */
    public ComparacionViewModel(ComparacionRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Resumen comparativo con ofertas ordenadas y métricas de ahorro. */
    public LiveData<ResumenComparacion> getResumen() {
        return resumen;
    }

    /** true mientras se consultan las ofertas del producto. */
    public LiveData<Boolean> getCargando() {
        return cargando;
    }

    /** Mensaje de error listo para mostrar en la interfaz. */
    public LiveData<String> getError() {
        return error;
    }

    /** Orden vigente ({@code asc} o {@code desc}). */
    public LiveData<String> getOrdenActual() {
        return ordenActual;
    }

    /** Carga la comparativa de precios para el producto indicado. */
    public void comparar(String idProducto, String nombreProducto) {
        this.idProductoActual = idProducto == null ? "" : idProducto.trim();
        this.nombreProductoActual = nombreProducto == null ? "" : nombreProducto.trim();
        consultar();
    }

    /** Cambia el criterio de ordenamiento y actualiza el listado comparativo. */
    public void cambiarOrden(String nuevoOrden) {
        String normalizado = FiltroBusqueda.ORDEN_PRECIO_DESC.equals(nuevoOrden)
                ? FiltroBusqueda.ORDEN_PRECIO_DESC : FiltroBusqueda.ORDEN_PRECIO_ASC;
        if (normalizado.equals(ordenSeleccionado)) {
            return;
        }
        ordenSeleccionado = normalizado;
        ordenActual.setValue(ordenSeleccionado);
        consultar();
    }

    private void consultar() {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.comparar(idProductoActual, nombreProductoActual, ordenSeleccionado,
                new Callback<ResumenComparacion>() {
                    @Override
                    public void onExito(ResumenComparacion dato) {
                        cargando.setValue(false);
                        if (dato != null) {
                            resumen.setValue(dato);
                        }
                    }

                    @Override
                    public void onError(String mensaje) {
                        cargando.setValue(false);
                        error.setValue(mensaje);
                    }
                });
    }
}
