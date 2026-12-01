package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.MarcadorPuesto;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.remote.MapaDataSource;
import com.umsa.cotizador.app.utils.MapaBoundsCalculator;
import com.umsa.cotizador.app.utils.Validaciones;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Repositorio de ubicaciones en el mapa con inyección por constructor.
 * Filtra puestos con coordenadas válidas y entrega los marcadores en MainDispatcher.
 */
public final class MapaRepositoryImpl implements MapaRepository {
    private final MapaDataSource remoto;
    private final ExecutorService executor;
    private final MainDispatcher dispatcher;

    /** Crea el repositorio con todas sus dependencias inyectadas. */
    public MapaRepositoryImpl(MapaDataSource remoto, ExecutorService executor,
                              MainDispatcher dispatcher) {
        this.remoto = remoto;
        this.executor = executor;
        this.dispatcher = dispatcher;
    }

    @Override
    public void cargarMarcadores(String idProducto, String nombreProducto,
                                 Callback<List<MarcadorPuesto>> callback) {
        if (!Validaciones.noVacio(idProducto) && !Validaciones.noVacio(nombreProducto)) {
            dispatcher.ejecutar(() -> callback.onError(
                    "Selecciona un producto para ubicar los puestos en el mapa."));
            return;
        }
        executor.execute(() -> remoto.obtenerPuestosConProducto(idProducto, nombreProducto,
                new Callback<List<ResultadoBusqueda>>() {
                    @Override
                    public void onExito(List<ResultadoBusqueda> dato) {
                        List<MarcadorPuesto> marcadores = filtrarValidos(dato);
                        dispatcher.ejecutar(() -> callback.onExito(marcadores));
                    }

                    @Override
                    public void onError(String mensaje) {
                        dispatcher.ejecutar(() -> callback.onError(mensaje));
                    }
                }));
    }

    private List<MarcadorPuesto> filtrarValidos(List<ResultadoBusqueda> resultados) {
        List<MarcadorPuesto> marcadores = new ArrayList<>();
        if (resultados == null) {
            return marcadores;
        }
        for (ResultadoBusqueda item : resultados) {
            Negocio negocio = item.getNegocio();
            if (MapaBoundsCalculator.coordenadaMostrable(
                    negocio.getLatitud(), negocio.getLongitud())) {
                marcadores.add(new MarcadorPuesto(item.getPublicacion(), negocio));
            }
        }
        return marcadores;
    }
}
