package com.umsa.cotizador.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.MarcadorPuesto;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.remote.MapaDataSource;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Pruebas unitarias del repositorio del mapa sin Android ni red. */
public class MapaRepositoryImplTest {
    private MapaDataSource remoto;
    private MapaRepositoryImpl repositorio;

    /** Ejecutor sincrónico para pruebas deterministas. */
    private static final class EjecutorDirecto extends AbstractExecutorService {
        @Override
        public void execute(Runnable tarea) {
            tarea.run();
        }

        @Override
        public void shutdown() {
        }

        @Override
        public List<Runnable> shutdownNow() {
            return Collections.emptyList();
        }

        @Override
        public boolean isShutdown() {
            return false;
        }

        @Override
        public boolean isTerminated() {
            return false;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return true;
        }
    }

    /** Prepara el data source simulado y el repositorio. */
    @Before
    public void preparar() {
        remoto = mock(MapaDataSource.class);
        repositorio = new MapaRepositoryImpl(remoto, new EjecutorDirecto(), Runnable::run);
    }

    /** Rechaza cargar marcadores sin identificador ni nombre de producto. */
    @Test
    public void cargarSinProductoSeRechazaSinTocarRed() {
        AtomicReference<String> error = new AtomicReference<>();
        repositorio.cargarMarcadores("", "", new Callback<List<MarcadorPuesto>>() {
            @Override
            public void onExito(List<MarcadorPuesto> dato) {
            }

            @Override
            public void onError(String mensaje) {
                error.set(mensaje);
            }
        });

        assertTrue(error.get().contains("Selecciona"));
        verify(remoto, never()).obtenerPuestosConProducto(any(), any(), any());
    }

    /** Filtra puestos con coordenadas (0,0) o inválidas y conserva solo marcadores válidos. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarMarcadoresFiltraCoordenadasInvalidas() {
        Producto producto = new Producto("prod-1", "c1", "Ferretería", "Taladro", "", "",
                Producto.ESTADO_ACTIVO, null);
        Negocio valido = new Negocio("n1", "u1", "Puesto 27", "",
                new BigDecimal("-16.48970000"), new BigDecimal("-68.11930000"),
                "Pasillo 1", Negocio.ESTADO_ACTIVO, null);
        Negocio origenCero = new Negocio("n2", "u2", "Puesto Sin Mapa", "",
                BigDecimal.ZERO, BigDecimal.ZERO, "Pasillo 2", Negocio.ESTADO_ACTIVO, null);
        ResultadoBusqueda rValido = new ResultadoBusqueda(new Publicacion("p1", "n1", "Puesto 27",
                producto, new BigDecimal("299.00"), 3, Publicacion.ESTADO_ACTIVA, false, null, null),
                valido, true);
        ResultadoBusqueda rInvalido = new ResultadoBusqueda(new Publicacion("p2", "n2",
                "Puesto Sin Mapa", producto, new BigDecimal("310.00"), 2, Publicacion.ESTADO_ACTIVA,
                false, null, null), origenCero, false);

        doAnswer(inv -> {
            ((Callback<List<ResultadoBusqueda>>) inv.getArgument(2))
                    .onExito(Arrays.asList(rValido, rInvalido));
            return null;
        }).when(remoto).obtenerPuestosConProducto(eq("prod-1"), eq("Taladro"), any());

        AtomicReference<List<MarcadorPuesto>> salida = new AtomicReference<>();
        repositorio.cargarMarcadores("prod-1", "Taladro", new Callback<List<MarcadorPuesto>>() {
            @Override
            public void onExito(List<MarcadorPuesto> dato) {
                salida.set(dato);
            }

            @Override
            public void onError(String mensaje) {
            }
        });

        assertEquals(1, salida.get().size());
        assertEquals("Puesto 27", salida.get().get(0).getNombreNegocio());
    }

    /** Propaga los errores del backend sin alterar el mensaje. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarMarcadoresPropagaError() {
        doAnswer(inv -> {
            ((Callback<List<ResultadoBusqueda>>) inv.getArgument(2)).onError("sin conexión");
            return null;
        }).when(remoto).obtenerPuestosConProducto(eq("prod-1"), eq(""), any());

        AtomicReference<String> error = new AtomicReference<>();
        repositorio.cargarMarcadores("prod-1", "", new Callback<List<MarcadorPuesto>>() {
            @Override
            public void onExito(List<MarcadorPuesto> dato) {
            }

            @Override
            public void onError(String mensaje) {
                error.set(mensaje);
            }
        });

        assertEquals("sin conexión", error.get());
    }
}
