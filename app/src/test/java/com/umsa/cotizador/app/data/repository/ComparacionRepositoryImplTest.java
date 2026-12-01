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
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenComparacion;
import com.umsa.cotizador.app.data.remote.ComparacionDataSource;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Pruebas unitarias del repositorio de comparación de precios sin Android ni red. */
public class ComparacionRepositoryImplTest {
    private ComparacionDataSource remoto;
    private ComparacionRepositoryImpl repositorio;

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
        remoto = mock(ComparacionDataSource.class);
        repositorio = new ComparacionRepositoryImpl(remoto, new EjecutorDirecto(), Runnable::run);
    }

    /** Rechaza comparar cuando no se envía ni id ni nombre del producto. */
    @Test
    public void compararSinProductoSeRechazaSinTocarRed() {
        AtomicReference<String> error = new AtomicReference<>();
        repositorio.comparar("", "", FiltroBusqueda.ORDEN_PRECIO_ASC,
                new Callback<ResumenComparacion>() {
                    @Override
                    public void onExito(ResumenComparacion dato) {
                    }

                    @Override
                    public void onError(String mensaje) {
                        error.set(mensaje);
                    }
                });

        assertTrue(error.get().contains("Selecciona"));
        verify(remoto, never()).compararProducto(any(), any(), any());
    }

    /** Construye el resumen comparativo ordenado con ahorro calculado. */
    @Test
    @SuppressWarnings("unchecked")
    public void compararCalculaResumenYAhorro() {
        Negocio n1 = new Negocio("n1", "u1", "Puesto B", "", BigDecimal.ZERO, BigDecimal.ZERO,
                "Pasillo 1", Negocio.ESTADO_ACTIVO, null);
        Negocio n2 = new Negocio("n2", "u2", "Puesto A", "", BigDecimal.ZERO, BigDecimal.ZERO,
                "Pasillo 2", Negocio.ESTADO_ACTIVO, null);
        Producto prod = new Producto("prod-1", "c1", "Ferretería", "Taladro", "800W", "800W",
                Producto.ESTADO_ACTIVO, null);
        ResultadoBusqueda o1 = new ResultadoBusqueda(new Publicacion("p1", "n1", "Puesto B", prod,
                new BigDecimal("350.00"), 2, Publicacion.ESTADO_ACTIVA, false, null, null),
                n1, false);
        ResultadoBusqueda o2 = new ResultadoBusqueda(new Publicacion("p2", "n2", "Puesto A", prod,
                new BigDecimal("290.00"), 4, Publicacion.ESTADO_ACTIVA, false, null, null),
                n2, false);

        doAnswer(inv -> {
            ((Callback<List<ResultadoBusqueda>>) inv.getArgument(2)).onExito(Arrays.asList(o1, o2));
            return null;
        }).when(remoto).compararProducto(eq("prod-1"), eq("Taladro"), any());

        AtomicReference<ResumenComparacion> salida = new AtomicReference<>();
        repositorio.comparar("prod-1", "Taladro", FiltroBusqueda.ORDEN_PRECIO_ASC,
                new Callback<ResumenComparacion>() {
                    @Override
                    public void onExito(ResumenComparacion dato) {
                        salida.set(dato);
                    }

                    @Override
                    public void onError(String mensaje) {
                    }
                });

        assertEquals(2, salida.get().getTotalPuestos());
        assertEquals(new BigDecimal("290.00"), salida.get().getPrecioMinimo());
        assertEquals(new BigDecimal("60.00"), salida.get().getAhorroMaximo());
        assertTrue(salida.get().getOfertas().get(0).isMasBarata());
    }

    /** Propaga los errores del backend sin alterar el mensaje. */
    @Test
    @SuppressWarnings("unchecked")
    public void compararPropagaErrorRemoto() {
        doAnswer(inv -> {
            ((Callback<List<ResultadoBusqueda>>) inv.getArgument(2)).onError("sin conexión");
            return null;
        }).when(remoto).compararProducto(eq("prod-1"), eq(""), any());

        AtomicReference<String> error = new AtomicReference<>();
        repositorio.comparar("prod-1", "", FiltroBusqueda.ORDEN_PRECIO_ASC,
                new Callback<ResumenComparacion>() {
                    @Override
                    public void onExito(ResumenComparacion dato) {
                    }

                    @Override
                    public void onError(String mensaje) {
                        error.set(mensaje);
                    }
                });

        assertEquals("sin conexión", error.get());
    }
}
