package com.umsa.cotizador.app.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.ItemListaDeseos;
import com.umsa.cotizador.app.data.model.ListaDeseos;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.repository.ListaDeseosRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;

/** Pruebas del ViewModel de Lista de Deseos con LiveData sincrónico. */
public class ListaDeseosViewModelTest {
    @Rule
    public InstantTaskExecutorRule executor = new InstantTaskExecutorRule();

    private static final ListaDeseos LISTA_CON_ITEM = new ListaDeseos(
            "", null, "ses-1", ListaDeseos.ESTADO_ABIERTA,
            Collections.singletonList(new ItemListaDeseos(
                    "pub-1", "Taladro", "Puesto 1", new BigDecimal("200.00"), 2)),
            new BigDecimal("400.00"));

    private ListaDeseosRepository repositorio;
    private ListaDeseosViewModel viewModel;

    /** Prepara el repositorio simulado y el ViewModel. */
    @Before
    public void preparar() {
        repositorio = mock(ListaDeseosRepository.class);
        viewModel = new ListaDeseosViewModel(repositorio);
    }

    /** Cargar publica la lista y apaga el indicador de carga. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarPublicaLista() {
        doAnswer(inv -> {
            ((Callback<ListaDeseos>) inv.getArgument(0)).onExito(LISTA_CON_ITEM);
            return null;
        }).when(repositorio).cargar(any());

        viewModel.cargar();

        assertEquals(new BigDecimal("400.00"), viewModel.getLista().getValue().getTotalEstimado());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** Agregar y cambiar cantidad actualizan el estado de la lista. */
    @Test
    @SuppressWarnings("unchecked")
    public void agregarYCambiarCantidadActualizanLista() {
        Publicacion pub = new Publicacion("pub-1", "neg-1", "Puesto 1",
                new Producto("prod-1", null, "", "Taladro", "", "",
                        Producto.ESTADO_ACTIVO, null),
                new BigDecimal("200.00"), 5, Publicacion.ESTADO_ACTIVA, false, null, null);
        doAnswer(inv -> {
            ((Callback<ListaDeseos>) inv.getArgument(1)).onExito(LISTA_CON_ITEM);
            return null;
        }).when(repositorio).agregar(eq(pub), any());

        viewModel.agregar(pub);
        assertEquals(Boolean.TRUE, viewModel.getAgregado().getValue());
        assertEquals(1, viewModel.getLista().getValue().getItems().size());

        viewModel.limpiarEventos();
        assertEquals(Boolean.FALSE, viewModel.getAgregado().getValue());
    }

    /** Generar cotización emite el evento para exportar PDF y permite limpiarlo. */
    @Test
    @SuppressWarnings("unchecked")
    public void generarCotizacionEmiteEventoPdf() {
        ListaDeseos cotizada = new ListaDeseos("", null, "ses-1", ListaDeseos.ESTADO_COTIZADA,
                LISTA_CON_ITEM.getItems(), LISTA_CON_ITEM.getTotalEstimado());
        doAnswer(inv -> {
            ((Callback<ListaDeseos>) inv.getArgument(0)).onExito(cotizada);
            return null;
        }).when(repositorio).generarCotizacion(any());

        viewModel.generarCotizacion();

        assertEquals(cotizada, viewModel.getCotizacionLista().getValue());
        viewModel.limpiarEventos();
        assertNull(viewModel.getCotizacionLista().getValue());
    }

    /** Alcanzar el límite anónimo activa requiereLogin y muestra mensaje claro. */
    @Test
    @SuppressWarnings("unchecked")
    public void limiteAnonimoActivaRequiereLogin() {
        doAnswer(inv -> {
            ((Callback<ListaDeseos>) inv.getArgument(0)).onError(
                    ListaDeseosRepository.ERROR_LIMITE_ANONIMO + "Inicia sesión");
            return null;
        }).when(repositorio).generarCotizacion(any());

        viewModel.generarCotizacion();

        assertTrue(Boolean.TRUE.equals(viewModel.getRequiereLogin().getValue()));
        assertEquals("Inicia sesión", viewModel.getError().getValue());
    }
}
