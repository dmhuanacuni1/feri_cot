package com.umsa.cotizador.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.remote.BusquedaDataSource;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Pruebas unitarias del repositorio de búsqueda y filtros sin Android ni red. */
public class BusquedaRepositoryImplTest {
    private BusquedaDataSource remoto;
    private BusquedaRepositoryImpl repositorio;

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
        remoto = mock(BusquedaDataSource.class);
        repositorio = new BusquedaRepositoryImpl(remoto, new EjecutorDirecto(), Runnable::run);
    }

    /** Rechaza un rango de precios invertido sin llamar al backend. */
    @Test
    public void rangoInvertidoSeRechazaSinTocarRed() {
        FiltroBusqueda invalido = new FiltroBusqueda("taladro", null,
                new BigDecimal("500"), new BigDecimal("100"),
                FiltroBusqueda.ORDEN_PRECIO_ASC, 20, 0);

        AtomicReference<String> error = new AtomicReference<>();
        repositorio.buscar(invalido, new Callback<List<ResultadoBusqueda>>() {
            @Override
            public void onExito(List<ResultadoBusqueda> dato) {
            }

            @Override
            public void onError(String mensaje) {
                error.set(mensaje);
            }
        });

        assertTrue(error.get().contains("rango"));
        verify(remoto, never()).buscar(any(), any());
    }

    /** Ordena la respuesta remota e identifica la publicación más barata. */
    @Test
    @SuppressWarnings("unchecked")
    public void buscarOrdenaYMarcaMasBarato() {
        Negocio n1 = new Negocio("n1", "u1", "Puesto B", "", BigDecimal.ZERO, BigDecimal.ZERO,
                "Pasillo 1", Negocio.ESTADO_ACTIVO, null);
        Negocio n2 = new Negocio("n2", "u2", "Puesto A", "", BigDecimal.ZERO, BigDecimal.ZERO,
                "Pasillo 2", Negocio.ESTADO_ACTIVO, null);
        Producto p = new Producto("p1", "c1", "Ferretería", "Taladro", "800W", "Marca: B",
                Producto.ESTADO_ACTIVO, null);
        ResultadoBusqueda r1 = new ResultadoBusqueda(new Publicacion("pub1", "n1", "Puesto B", p,
                new BigDecimal("320.00"), 2, Publicacion.ESTADO_ACTIVA, false, null, null),
                n1, false);
        ResultadoBusqueda r2 = new ResultadoBusqueda(new Publicacion("pub2", "n2", "Puesto A", p,
                new BigDecimal("280.00"), 4, Publicacion.ESTADO_ACTIVA, false, null, null),
                n2, false);

        doAnswer(inv -> {
            ((Callback<List<ResultadoBusqueda>>) inv.getArgument(1))
                    .onExito(Arrays.asList(r1, r2));
            return null;
        }).when(remoto).buscar(any(), any());

        FiltroBusqueda filtro = new FiltroBusqueda("taladro", null, null, null,
                FiltroBusqueda.ORDEN_PRECIO_ASC, 20, 0);
        AtomicReference<List<ResultadoBusqueda>> salida = new AtomicReference<>();
        repositorio.buscar(filtro, new Callback<List<ResultadoBusqueda>>() {
            @Override
            public void onExito(List<ResultadoBusqueda> dato) {
                salida.set(dato);
            }

            @Override
            public void onError(String mensaje) {
            }
        });

        assertEquals(2, salida.get().size());
        assertEquals("Puesto A", salida.get().get(0).getNombreNegocio());
        assertTrue(salida.get().get(0).isMasBarata());
    }

    /** Lista las categorías disponibles desde el data source remoto. */
    @Test
    @SuppressWarnings("unchecked")
    public void listarCategoriasDevuelveCatalogo() {
        doAnswer(inv -> {
            ((Callback<List<Categoria>>) inv.getArgument(0))
                    .onExito(Collections.singletonList(new Categoria("c1", "Ferretería", "")));
            return null;
        }).when(remoto).listarCategorias(any());

        AtomicReference<List<Categoria>> salida = new AtomicReference<>();
        repositorio.listarCategorias(new Callback<List<Categoria>>() {
            @Override
            public void onExito(List<Categoria> dato) {
                salida.set(dato);
            }

            @Override
            public void onError(String mensaje) {
            }
        });

        assertEquals(1, salida.get().size());
        assertEquals("Ferretería", salida.get().get(0).getNombre());
    }
}
