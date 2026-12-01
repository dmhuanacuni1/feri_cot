package com.umsa.cotizador.app.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ResumenComparacion;
import com.umsa.cotizador.app.data.repository.ComparacionRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;

/** Pruebas del ViewModel de comparación de precios con LiveData sincrónico. */
public class ComparacionViewModelTest {
    @Rule
    public InstantTaskExecutorRule executor = new InstantTaskExecutorRule();

    private ComparacionRepository repositorio;
    private ComparacionViewModel viewModel;

    /** Prepara el repositorio simulado y el ViewModel. */
    @Before
    public void preparar() {
        repositorio = mock(ComparacionRepository.class);
        viewModel = new ComparacionViewModel(repositorio);
    }

    /** Comparar publica el resumen y apaga el indicador de carga. */
    @Test
    @SuppressWarnings("unchecked")
    public void compararPublicaResumen() {
        ResumenComparacion esperado = new ResumenComparacion(
                "Taladro", Collections.emptyList(),
                new BigDecimal("299.00"), new BigDecimal("340.00"), new BigDecimal("41.00"));
        doAnswer(inv -> {
            ((Callback<ResumenComparacion>) inv.getArgument(3)).onExito(esperado);
            return null;
        }).when(repositorio).comparar(eq("prod-1"), eq("Taladro"),
                eq(FiltroBusqueda.ORDEN_PRECIO_ASC), any());

        viewModel.comparar("prod-1", "Taladro");

        assertEquals(esperado, viewModel.getResumen().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** Cambiar el orden vuelve a consultar usando el nuevo criterio. */
    @Test
    @SuppressWarnings("unchecked")
    public void cambiarOrdenReconsulta() {
        ResumenComparacion esperado = new ResumenComparacion(
                "Taladro", Collections.emptyList(),
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
        doAnswer(inv -> {
            ((Callback<ResumenComparacion>) inv.getArgument(3)).onExito(esperado);
            return null;
        }).when(repositorio).comparar(any(), any(), any(), any());

        viewModel.comparar("prod-1", "Taladro");
        viewModel.cambiarOrden(FiltroBusqueda.ORDEN_PRECIO_DESC);

        assertEquals(FiltroBusqueda.ORDEN_PRECIO_DESC, viewModel.getOrdenActual().getValue());
        verify(repositorio).comparar(eq("prod-1"), eq("Taladro"),
                eq(FiltroBusqueda.ORDEN_PRECIO_DESC), any());
    }

    /** Los errores del repositorio se publican en el LiveData de error. */
    @Test
    @SuppressWarnings("unchecked")
    public void errorSePublicaEnLaUi() {
        doAnswer(inv -> {
            ((Callback<ResumenComparacion>) inv.getArgument(3)).onError("sin conexión");
            return null;
        }).when(repositorio).comparar(any(), any(), any(), any());

        viewModel.comparar("prod-1", "Taladro");

        assertEquals("sin conexión", viewModel.getError().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }
}
