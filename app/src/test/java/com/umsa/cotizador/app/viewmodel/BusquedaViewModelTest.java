package com.umsa.cotizador.app.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.repository.BusquedaRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Pruebas del ViewModel de búsqueda y filtros con LiveData sincrónico. */
public class BusquedaViewModelTest {
    @Rule
    public InstantTaskExecutorRule executor = new InstantTaskExecutorRule();

    private BusquedaRepository repositorio;
    private BusquedaViewModel viewModel;

    private static ResultadoBusqueda resultado(String idPub, String negocioNombre, String precio) {
        Negocio negocio = new Negocio("neg-" + idPub, "usr", negocioNombre, "",
                BigDecimal.ZERO, BigDecimal.ZERO, "Pasillo 1", Negocio.ESTADO_ACTIVO, null);
        Producto producto = new Producto("prod-1", "cat-1", "Ferretería", "Taladro",
                "800W", "Potencia: 800W", Producto.ESTADO_ACTIVO, null);
        Publicacion pub = new Publicacion(idPub, negocio.getId(), negocioNombre, producto,
                new BigDecimal(precio), 3, Publicacion.ESTADO_ACTIVA, false, null, null);
        return new ResultadoBusqueda(pub, negocio, true);
    }

    /** Prepara el repositorio simulado y el ViewModel. */
    @Before
    public void preparar() {
        repositorio = mock(BusquedaRepository.class);
        viewModel = new BusquedaViewModel(repositorio);
    }

    /** Buscar publica los resultados y apaga el indicador de carga. */
    @Test
    @SuppressWarnings("unchecked")
    public void buscarPublicaResultados() {
        doAnswer(inv -> {
            ((Callback<List<ResultadoBusqueda>>) inv.getArgument(1))
                    .onExito(Collections.singletonList(resultado("p1", "Puesto 1", "299.00")));
            return null;
        }).when(repositorio).buscar(any(), any());

        viewModel.buscar("taladro", null, null, null, FiltroBusqueda.ORDEN_PRECIO_ASC);

        assertEquals(1, viewModel.getResultados().getValue().size());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
        assertFalse(Boolean.TRUE.equals(viewModel.getHayMas().getValue()));
    }

    /** Cambiar orden vuelve a consultar manteniendo los filtros actuales. */
    @Test
    @SuppressWarnings("unchecked")
    public void cambiarOrdenReconsultaConNuevoCriterio() {
        doAnswer(inv -> {
            ((Callback<List<ResultadoBusqueda>>) inv.getArgument(1))
                    .onExito(Collections.singletonList(resultado("p1", "Puesto 1", "299.00")));
            return null;
        }).when(repositorio).buscar(any(), any());

        viewModel.buscar("taladro", "cat-1", new BigDecimal("100"), new BigDecimal("500"),
                FiltroBusqueda.ORDEN_PRECIO_ASC);
        viewModel.cambiarOrden(FiltroBusqueda.ORDEN_PRECIO_DESC);

        assertEquals(FiltroBusqueda.ORDEN_PRECIO_DESC, viewModel.getOrdenActual().getValue());
        verify(repositorio, times(2)).buscar(any(), any());
    }

    /** Paginar acumula sin duplicados y recalcula la opción más barata. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarMasAcumulaYRecalculaMasBarato() {
        List<ResultadoBusqueda> pagina1 = new ArrayList<>();
        for (int i = 0; i < FiltroBusqueda.LIMITE_DEFECTO; i++) {
            pagina1.add(resultado("pub-" + i, "Puesto " + i, "350.00"));
        }
        List<ResultadoBusqueda> pagina2 = Collections.singletonList(
                resultado("pub-barato", "Puesto Barato", "199.00"));

        doAnswer(inv -> {
            FiltroBusqueda filtro = inv.getArgument(0);
            ((Callback<List<ResultadoBusqueda>>) inv.getArgument(1))
                    .onExito(filtro.getDesplazamiento() == 0 ? pagina1 : pagina2);
            return null;
        }).when(repositorio).buscar(any(), any());

        viewModel.buscar("", null, null, null, FiltroBusqueda.ORDEN_PRECIO_ASC);
        assertTrue(Boolean.TRUE.equals(viewModel.getHayMas().getValue()));

        viewModel.cargarMas();
        List<ResultadoBusqueda> total = viewModel.getResultados().getValue();
        assertEquals(FiltroBusqueda.LIMITE_DEFECTO + 1, total.size());
        assertEquals("Puesto Barato", total.get(0).getNombreNegocio());
        assertTrue(total.get(0).isMasBarata());
        assertFalse(Boolean.TRUE.equals(viewModel.getHayMas().getValue()));
    }

    /** Cargar categorías publica la lista recibida. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarCategoriasPublicaLista() {
        doAnswer(inv -> {
            ((Callback<List<Categoria>>) inv.getArgument(0))
                    .onExito(Collections.singletonList(new Categoria("c1", "Ropa", "")));
            return null;
        }).when(repositorio).listarCategorias(any());

        viewModel.cargarCategorias();

        assertEquals(1, viewModel.getCategorias().getValue().size());
    }

    /** Los errores del repositorio llegan al LiveData de error. */
    @Test
    @SuppressWarnings("unchecked")
    public void errorSePublicaEnLaUi() {
        doAnswer(inv -> {
            ((Callback<List<ResultadoBusqueda>>) inv.getArgument(1)).onError("timeout");
            return null;
        }).when(repositorio).buscar(any(), any());

        viewModel.buscar("taladro", null, null, null, FiltroBusqueda.ORDEN_PRECIO_ASC);

        assertEquals("timeout", viewModel.getError().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
        assertTrue(viewModel.getResultados().getValue().isEmpty());
    }
}
