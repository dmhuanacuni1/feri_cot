package com.umsa.cotizador.app.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.MarcadorPuesto;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.repository.MapaRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/** Pruebas del ViewModel del mapa de puestos con LiveData sincrónico. */
public class MapaViewModelTest {
    @Rule
    public InstantTaskExecutorRule executor = new InstantTaskExecutorRule();

    private MapaRepository repositorio;
    private MapaViewModel viewModel;

    /** Prepara el repositorio simulado y el ViewModel. */
    @Before
    public void preparar() {
        repositorio = mock(MapaRepository.class);
        viewModel = new MapaViewModel(repositorio);
    }

    /** Cargar puestos publica los marcadores y apaga el indicador de carga. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarPuestosPublicaMarcadores() {
        Negocio negocio = new Negocio("n1", "u1", "Puesto 27", "",
                new BigDecimal("-16.4897"), new BigDecimal("-68.1193"), "Pasillo 1",
                Negocio.ESTADO_ACTIVO, null);
        Producto producto = new Producto("prod-1", "c1", "Ferretería", "Taladro", "", "",
                Producto.ESTADO_ACTIVO, null);
        Publicacion pub = new Publicacion("pub-1", "n1", "Puesto 27", producto,
                new BigDecimal("299.00"), 3, Publicacion.ESTADO_ACTIVA, false, null, null);
        MarcadorPuesto marcador = new MarcadorPuesto(pub, negocio);

        doAnswer(inv -> {
            ((Callback<List<MarcadorPuesto>>) inv.getArgument(2))
                    .onExito(Collections.singletonList(marcador));
            return null;
        }).when(repositorio).cargarMarcadores(eq("prod-1"), eq("Taladro"), any());

        viewModel.cargarPuestos("prod-1", "Taladro");

        assertEquals(1, viewModel.getMarcadores().getValue().size());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** Los errores del repositorio llegan al LiveData de error. */
    @Test
    @SuppressWarnings("unchecked")
    public void errorSePublicaEnLaUi() {
        doAnswer(inv -> {
            ((Callback<List<MarcadorPuesto>>) inv.getArgument(2)).onError("sin conexión");
            return null;
        }).when(repositorio).cargarMarcadores(any(), any(), any());

        viewModel.cargarPuestos("prod-1", "Taladro");

        assertEquals("sin conexión", viewModel.getError().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }
}
