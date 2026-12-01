package com.umsa.cotizador.app.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.repository.NegocioRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/** Pruebas del ViewModel de negocios con LiveData sincrónico. */
public class NegocioViewModelTest {
    @Rule
    public InstantTaskExecutorRule executor = new InstantTaskExecutorRule();

    private static final Negocio NEGOCIO = new Negocio(
            "uuid-negocio", "uuid-vendedor", "Puesto 1", "Ropa",
            new BigDecimal("-16.48970000"), new BigDecimal("-68.11930000"),
            "Pasillo 2", Negocio.ESTADO_EN_REVISION, "hoy");
    private static final Negocio NUEVO = new Negocio(
            "", "", "Puesto 1", "Ropa",
            new BigDecimal("-16.48970000"), new BigDecimal("-68.11930000"),
            "Pasillo 2", Negocio.ESTADO_EN_REVISION, null);

    private NegocioRepository repositorio;
    private NegocioViewModel viewModel;

    /** Prepara el repositorio simulado y el ViewModel. */
    @Before
    public void preparar() {
        repositorio = mock(NegocioRepository.class);
        viewModel = new NegocioViewModel(repositorio);
    }

    /** Cargar los negocios publica la lista y apaga el indicador de carga. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarPropiosPublicaLista() {
        doAnswer(inv -> {
            ((Callback<List<Negocio>>) inv.getArgument(0))
                    .onExito(Collections.singletonList(NEGOCIO));
            return null;
        }).when(repositorio).listarPropios(any());

        viewModel.cargarPropios();

        assertEquals(1, viewModel.getNegocios().getValue().size());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** Crear un negocio publica la entidad guardada y recarga el listado. */
    @Test
    @SuppressWarnings("unchecked")
    public void guardarPublicaNegocioCreado() {
        doAnswer(inv -> {
            ((Callback<Negocio>) inv.getArgument(1)).onExito(NEGOCIO);
            return null;
        }).when(repositorio).crear(any(), any());
        doAnswer(inv -> {
            ((Callback<List<Negocio>>) inv.getArgument(0)).onExito(Collections.emptyList());
            return null;
        }).when(repositorio).listarPropios(any());

        viewModel.guardar(NUEVO);

        assertEquals(NEGOCIO, viewModel.getGuardado().getValue());
        assertTrue(viewModel.getNegocios().getValue().isEmpty());
        verify(repositorio).crear(any(), any());
    }

    /** Un negocio con identificador se edita en lugar de crearse. */
    @Test
    @SuppressWarnings("unchecked")
    public void guardarConIdLlamaActualizar() {
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(1)).onExito(null);
            return null;
        }).when(repositorio).actualizar(any(), any());
        doAnswer(inv -> {
            ((Callback<List<Negocio>>) inv.getArgument(0)).onExito(Collections.emptyList());
            return null;
        }).when(repositorio).listarPropios(any());

        viewModel.guardar(NEGOCIO);

        verify(repositorio).actualizar(any(), any());
        assertEquals(NEGOCIO, viewModel.getGuardado().getValue());
        viewModel.limpiarGuardado();
        assertNull(viewModel.getGuardado().getValue());
    }

    /** Los errores del repositorio llegan al LiveData de error. */
    @Test
    @SuppressWarnings("unchecked")
    public void errorSePublicaEnLaUi() {
        doAnswer(inv -> {
            ((Callback<List<Negocio>>) inv.getArgument(0)).onError("sin conexión");
            return null;
        }).when(repositorio).listarPropios(any());

        viewModel.cargarPropios();

        assertEquals("sin conexión", viewModel.getError().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
        assertNotNull(viewModel.getNegocios().getValue());
    }

    /** Eliminar un negocio llama al repositorio y vuelve a cargar el listado. */
    @Test
    @SuppressWarnings("unchecked")
    public void eliminarRecargaElListado() {
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(1)).onExito(null);
            return null;
        }).when(repositorio).eliminar(any(), any());
        doAnswer(inv -> {
            ((Callback<List<Negocio>>) inv.getArgument(0)).onExito(Collections.emptyList());
            return null;
        }).when(repositorio).listarPropios(any());

        viewModel.eliminar("uuid-negocio");

        verify(repositorio).eliminar(any(), any());
        verify(repositorio).listarPropios(any());
        assertTrue(viewModel.getNegocios().getValue().isEmpty());
    }

    /** El permiso de gestión y la sesión se delegan al repositorio. */
    @Test
    public void puedeGestionarDelega() {
        when(repositorio.puedeGestionar()).thenReturn(true);
        assertTrue(viewModel.puedeGestionar());
        when(repositorio.puedeGestionar()).thenReturn(false);
        assertFalse(viewModel.puedeGestionar());
    }
}
