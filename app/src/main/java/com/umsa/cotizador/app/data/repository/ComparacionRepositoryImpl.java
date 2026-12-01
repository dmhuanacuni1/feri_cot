package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenComparacion;
import com.umsa.cotizador.app.data.remote.ComparacionDataSource;
import com.umsa.cotizador.app.utils.ComparadorPrecios;
import com.umsa.cotizador.app.utils.Validaciones;

import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Repositorio de comparación de precios con inyección por constructor.
 * Calcula el resumen comparativo fuera del hilo UI y entrega el resultado en MainDispatcher.
 */
public final class ComparacionRepositoryImpl implements ComparacionRepository {
    private final ComparacionDataSource remoto;
    private final ExecutorService executor;
    private final MainDispatcher dispatcher;

    /** Crea el repositorio con todas sus dependencias inyectadas. */
    public ComparacionRepositoryImpl(ComparacionDataSource remoto, ExecutorService executor,
                                     MainDispatcher dispatcher) {
        this.remoto = remoto;
        this.executor = executor;
        this.dispatcher = dispatcher;
    }

    @Override
    public void comparar(String idProducto, String nombreProducto, String orden,
                         Callback<ResumenComparacion> callback) {
        if (!Validaciones.noVacio(idProducto) && !Validaciones.noVacio(nombreProducto)) {
            dispatcher.ejecutar(() -> callback.onError(
                    "Selecciona un producto para comparar precios."));
            return;
        }
        executor.execute(() -> remoto.compararProducto(idProducto, nombreProducto,
                new Callback<List<ResultadoBusqueda>>() {
                    @Override
                    public void onExito(List<ResultadoBusqueda> dato) {
                        ResumenComparacion resumen = ComparadorPrecios.resumir(
                                nombreProducto, dato, orden);
                        dispatcher.ejecutar(() -> callback.onExito(resumen));
                    }

                    @Override
                    public void onError(String mensaje) {
                        dispatcher.ejecutar(() -> callback.onError(mensaje));
                    }
                }));
    }
}
