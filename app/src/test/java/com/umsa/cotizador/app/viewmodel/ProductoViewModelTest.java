package com.umsa.cotizador.app.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.repository.ProductoRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/** Pruebas del ViewModel del catálogo de productos con LiveData sincrónico. */
public class ProductoViewModelTest {
    @Rule
    public InstantTaskExecutorRule executor = new InstantTaskExecutorRule();

    private static final String ID_NEGOCIO = "uuid-negocio";
    private static final Producto PRODUCTO_GUARDADO = new Producto(
            "uuid-prod", "uuid-cat", "Ferretería", "Taladro", "800W", "Potencia: 800W",
            Producto.ESTADO_ACTIVO, "hoy");
    private static final Publicacion PUBLICACION_GUARDADA = new Publicacion(
            "uuid-pub", ID_NEGOCIO, "Puesto 1", PRODUCTO_GUARDADO,
            new BigDecimal("299.00"), 4, Publicacion.ESTADO_ACTIVA, false, "hoy",
            Collections.emptyList());
    private static final Publicacion PUBLICACION_NUEVA = new Publicacion(
            "", ID_NEGOCIO, "Puesto 1",
            new Producto("", "", "Ferretería", "Taladro", "800W", "Potencia: 800W",
                    Producto.ESTADO_ACTIVO, null),
            new BigDecimal("299.00"), 4, Publicacion.ESTADO_ACTIVA, false, null,
            Collections.emptyList());

    private ProductoRepository repositorio;
    private ProductoViewModel viewModel;

    /** Prepara el repositorio simulado y el ViewModel. */
    @Before
    public void preparar() {
        repositorio = mock(ProductoRepository.class);
        viewModel = new ProductoViewModel(repositorio);
    }

    /** Cargar por negocio publica las publicaciones y apaga el indicador de carga. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarPorNegocioPublicaLista() {
        doAnswer(inv -> {
            ((Callback<List<Publicacion>>) inv.getArgument(1))
                    .onExito(Collections.singletonList(PUBLICACION_GUARDADA));
            return null;
        }).when(repositorio).listarPorNegocio(eq(ID_NEGOCIO), any());

        viewModel.cargarPorNegocio(ID_NEGOCIO);

        assertEquals(1, viewModel.getPublicaciones().getValue().size());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** Cargar categorías publica el catálogo de categorías disponibles. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarCategoriasPublicaLista() {
        doAnswer(inv -> {
            ((Callback<List<Categoria>>) inv.getArgument(0)).onExito(
                    Collections.singletonList(new Categoria("uuid-cat", "Ferretería", "")));
            return null;
        }).when(repositorio).listarCategorias(any());

        viewModel.cargarCategorias();

        assertEquals(1, viewModel.getCategorias().getValue().size());
    }

    /** Guardar sin identificador llama crear, publica guardado y recarga el catálogo. */
    @Test
    @SuppressWarnings("unchecked")
    public void guardarSinIdCreaYRecarga() {
        doAnswer(inv -> {
            ((Callback<Publicacion>) inv.getArgument(4)).onExito(PUBLICACION_GUARDADA);
            return null;
        }).when(repositorio).crear(eq(ID_NEGOCIO), eq("Ferretería"), any(), any(), any());
        doAnswer(inv -> {
            ((Callback<List<Publicacion>>) inv.getArgument(1))
                    .onExito(Collections.singletonList(PUBLICACION_GUARDADA));
            return null;
        }).when(repositorio).listarPorNegocio(eq(ID_NEGOCIO), any());

        viewModel.guardar(ID_NEGOCIO, "Ferretería", PUBLICACION_NUEVA, Collections.emptyList());

        assertEquals(PUBLICACION_GUARDADA, viewModel.getGuardado().getValue());
        assertEquals(1, viewModel.getPublicaciones().getValue().size());
        verify(repositorio).crear(eq(ID_NEGOCIO), eq("Ferretería"), any(), any(), any());
    }

    /** Guardar con identificador llama actualizar y publica la entidad editada. */
    @Test
    @SuppressWarnings("unchecked")
    public void guardarConIdActualizaYRecarga() {
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(3)).onExito(null);
            return null;
        }).when(repositorio).actualizar(eq("Ferretería"), eq(PUBLICACION_GUARDADA), any(), any());
        doAnswer(inv -> {
            ((Callback<List<Publicacion>>) inv.getArgument(1)).onExito(Collections.emptyList());
            return null;
        }).when(repositorio).listarPorNegocio(eq(ID_NEGOCIO), any());

        viewModel.guardar(ID_NEGOCIO, "Ferretería", PUBLICACION_GUARDADA, Collections.emptyList());

        verify(repositorio).actualizar(eq("Ferretería"), eq(PUBLICACION_GUARDADA), any(), any());
        assertEquals(PUBLICACION_GUARDADA, viewModel.getGuardado().getValue());
        viewModel.limpiarGuardado();
        assertNull(viewModel.getGuardado().getValue());
    }

    /** Eliminar llama al repositorio y vuelve a cargar las publicaciones del negocio. */
    @Test
    @SuppressWarnings("unchecked")
    public void eliminarRecargaCatalogo() {
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(1)).onExito(null);
            return null;
        }).when(repositorio).eliminar(eq("uuid-pub"), any());
        doAnswer(inv -> {
            ((Callback<List<Publicacion>>) inv.getArgument(1)).onExito(Collections.emptyList());
            return null;
        }).when(repositorio).listarPorNegocio(eq(ID_NEGOCIO), any());

        viewModel.eliminar(ID_NEGOCIO, "uuid-pub");

        verify(repositorio).eliminar(eq("uuid-pub"), any());
        verify(repositorio).listarPorNegocio(eq(ID_NEGOCIO), any());
        assertTrue(viewModel.getPublicaciones().getValue().isEmpty());
    }

    /** Los errores del repositorio se publican en el LiveData de error. */
    @Test
    @SuppressWarnings("unchecked")
    public void errorSePublicaEnLaUi() {
        doAnswer(inv -> {
            ((Callback<List<Publicacion>>) inv.getArgument(1)).onError("sin conexión");
            return null;
        }).when(repositorio).listarPorNegocio(eq(ID_NEGOCIO), any());

        viewModel.cargarPorNegocio(ID_NEGOCIO);

        assertEquals("sin conexión", viewModel.getError().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** El permiso de gestión delega en el repositorio. */
    @Test
    public void puedeGestionarDelega() {
        when(repositorio.puedeGestionar()).thenReturn(true);
        assertTrue(viewModel.puedeGestionar());
        when(repositorio.puedeGestionar()).thenReturn(false);
        assertFalse(viewModel.puedeGestionar());
    }
}
