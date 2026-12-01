package com.umsa.cotizador.app.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenAdmin;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.repository.AdminRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

/** Pruebas unitarias del ViewModel administrativo con LiveData sincrónico. */
public class AdminViewModelTest {
    @Rule
    public InstantTaskExecutorRule executor = new InstantTaskExecutorRule();

    private AdminRepository repositorio;
    private AdminViewModel viewModel;

    /** Prepara el repositorio simulado y el ViewModel. */
    @Before
    public void preparar() {
        repositorio = mock(AdminRepository.class);
        viewModel = new AdminViewModel(repositorio);
    }

    /** Cargar negocios publica la lista y apaga el indicador de carga. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarNegociosPublicaListaYApagaCarga() {
        Negocio negocio = new Negocio("n1", "u1", "Puesto 27", "Accesorios",
                BigDecimal.ZERO, BigDecimal.ZERO, "Pasillo 1",
                Negocio.ESTADO_EN_REVISION, "2026-12-01");
        doAnswer(inv -> {
            ((Callback<List<Negocio>>) inv.getArgument(0))
                    .onExito(Collections.singletonList(negocio));
            return null;
        }).when(repositorio).listarNegocios(any());

        viewModel.cargarNegocios();

        assertEquals(1, viewModel.getNegocios().getValue().size());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** Cargar publicaciones, usuarios y reportes actualiza sus respectivos LiveData. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarSeccionesRestantesPublicaListas() {
        Negocio negocio = new Negocio("n1", "u1", "Puesto 27", "",
                BigDecimal.ZERO, BigDecimal.ZERO, "Pasillo 1", Negocio.ESTADO_ACTIVO, null);
        Producto producto = new Producto("p1", "c1", "Herramientas", "Taladro", "", "",
                Producto.ESTADO_ACTIVO, null);
        Publicacion pub = new Publicacion("pub-1", "n1", "Puesto 27", producto,
                new BigDecimal("250.00"), 4, Publicacion.ESTADO_ACTIVA, false, null, null);
        ResultadoBusqueda res = new ResultadoBusqueda(pub, negocio, false);
        Usuario usuario = new Usuario("u2", "auth0|2", "vendedor@uyustus.bo",
                Rol.VENDEDOR, "Activo");
        Reporte reporte = new Reporte("r1", "u3", "n1", "Puesto 27",
                "comp@uyustus.bo", "Stock agotado", Reporte.ESTADO_PENDIENTE, null);

        doAnswer(inv -> {
            ((Callback<List<ResultadoBusqueda>>) inv.getArgument(0))
                    .onExito(Collections.singletonList(res));
            return null;
        }).when(repositorio).listarPublicaciones(any());
        doAnswer(inv -> {
            ((Callback<List<Usuario>>) inv.getArgument(0))
                    .onExito(Collections.singletonList(usuario));
            return null;
        }).when(repositorio).listarUsuarios(any());
        doAnswer(inv -> {
            ((Callback<List<Reporte>>) inv.getArgument(0))
                    .onExito(Collections.singletonList(reporte));
            return null;
        }).when(repositorio).listarReportes(any());

        viewModel.cargarPublicaciones();
        viewModel.cargarUsuarios();
        viewModel.cargarReportes();

        assertEquals(1, viewModel.getPublicaciones().getValue().size());
        assertEquals(1, viewModel.getUsuarios().getValue().size());
        assertEquals(1, viewModel.getReportes().getValue().size());
    }

    /** Las acciones de moderación emiten aviso y recargan la sección afectada. */
    @Test
    @SuppressWarnings("unchecked")
    public void accionesDeModeracionPublicanAvisoYRecargan() {
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(2)).onExito(null);
            return null;
        }).when(repositorio).cambiarEstadoNegocio(eq("n1"), eq(Negocio.ESTADO_ACTIVO), any());
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(3)).onExito(null);
            return null;
        }).when(repositorio).actualizarPublicacion(
                eq("pub-1"), eq(true), eq(Publicacion.ESTADO_ACTIVA), any());
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(3)).onExito(null);
            return null;
        }).when(repositorio).actualizarUsuario(eq("u2"), eq(Rol.ADMINISTRADOR), eq("Activo"), any());
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(2)).onExito(null);
            return null;
        }).when(repositorio).cambiarEstadoReporte(eq("r1"), eq(Reporte.ESTADO_REVISADO), any());

        viewModel.cambiarEstadoNegocio("n1", Negocio.ESTADO_ACTIVO);
        assertEquals("Negocio actualizado a Activo", viewModel.getAviso().getValue());
        verify(repositorio).listarNegocios(any());

        viewModel.actualizarPublicacion("pub-1", true, Publicacion.ESTADO_ACTIVA);
        assertEquals("Publicación actualizada", viewModel.getAviso().getValue());
        verify(repositorio).listarPublicaciones(any());

        viewModel.actualizarUsuario("u2", Rol.ADMINISTRADOR, "Activo");
        assertEquals("Usuario actualizado a Administrador (Activo)",
                viewModel.getAviso().getValue());
        verify(repositorio).listarUsuarios(any());

        viewModel.cambiarEstadoReporte("r1", Reporte.ESTADO_REVISADO);
        assertEquals("Reporte marcado como Revisado", viewModel.getAviso().getValue());
        verify(repositorio).listarReportes(any());
    }

    /** Los errores del repositorio llegan al LiveData de error y apagan carga. */
    @Test
    @SuppressWarnings("unchecked")
    public void errorSePublicaEnLaUi() {
        when(repositorio.esAdministrador()).thenReturn(true);
        assertTrue(viewModel.esAdministrador());

        doAnswer(inv -> {
            ((Callback<List<Reporte>>) inv.getArgument(0)).onError("sin permisos");
            return null;
        }).when(repositorio).listarReportes(any());

        viewModel.cargarReportes();

        assertEquals("sin permisos", viewModel.getError().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** Cargar resumen publica el ResumenAdmin consolidado en la UI. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarResumenPublicaMetricas() {
        ResumenAdmin resumen = new ResumenAdmin(
                4, 2, 1, 1, 0,
                2, 1, 1, 0,
                5, 4, 2, 1,
                3, 1, 1, 1,
                Collections.emptyList(), Collections.emptyList(),
                Collections.emptyList(), Collections.emptyList());
        doAnswer(inv -> {
            ((Callback<ResumenAdmin>) inv.getArgument(0)).onExito(resumen);
            return null;
        }).when(repositorio).obtenerResumenAdmin(any());

        viewModel.cargarResumen();

        assertEquals(resumen, viewModel.getResumen().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }
}
