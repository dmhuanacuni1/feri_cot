package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.remote.BusquedaDataSource;
import com.umsa.cotizador.app.utils.OrdenadorBusqueda;
import com.umsa.cotizador.app.utils.Validaciones;

import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Repositorio de búsqueda y filtros con inyección por constructor.
 * Valida rangos de precios en segundo plano, ordena resultados y entrega en el hilo UI.
 */
public final class BusquedaRepositoryImpl implements BusquedaRepository {
    private final BusquedaDataSource remoto;
    private final ExecutorService executor;
    private final MainDispatcher dispatcher;

    /** Crea el repositorio con todas sus dependencias inyectadas. */
    public BusquedaRepositoryImpl(BusquedaDataSource remoto, ExecutorService executor,
                                  MainDispatcher dispatcher) {
        this.remoto = remoto;
        this.executor = executor;
        this.dispatcher = dispatcher;
    }

    @Override
    public void buscar(FiltroBusqueda filtro, Callback<List<ResultadoBusqueda>> callback) {
        if (filtro == null) {
            fallar(callback, "No se indicaron los criterios de búsqueda.");
            return;
        }
        if (!Validaciones.rangoPreciosValido(filtro.getPrecioMinimo(), filtro.getPrecioMaximo())) {
            fallar(callback, "El rango de precios no es válido.");
            return;
        }
        executor.execute(() -> remoto.buscar(filtro, new Callback<List<ResultadoBusqueda>>() {
            @Override
            public void onExito(List<ResultadoBusqueda> dato) {
                List<ResultadoBusqueda> ordenados = OrdenadorBusqueda.ordenarYMarcarMasBarato(
                        dato, filtro.getOrden());
                dispatcher.ejecutar(() -> callback.onExito(ordenados));
            }

            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        }));
    }

    @Override
    public void listarCategorias(Callback<List<Categoria>> callback) {
        executor.execute(() -> remoto.listarCategorias(new Callback<List<Categoria>>() {
            @Override
            public void onExito(List<Categoria> dato) {
                dispatcher.ejecutar(() -> callback.onExito(dato));
            }

            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        }));
    }

    /** Publica errores en el hilo principal sin importar el origen del callback. */
    private <T> void fallar(Callback<T> callback, String mensaje) {
        dispatcher.ejecutar(() -> callback.onError(mensaje));
    }
}
