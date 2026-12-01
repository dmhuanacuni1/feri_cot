package com.umsa.cotizador.app.viewmodel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import androidx.arch.core.executor.testing.InstantTaskExecutorRule;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.repository.UsuarioRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.concurrent.atomic.AtomicBoolean;

/** Pruebas del ViewModel de usuarios usando InstantTaskExecutorRule para LiveData. */
public class UsuarioViewModelTest {
    @Rule
    public InstantTaskExecutorRule executor = new InstantTaskExecutorRule();

    private static final Usuario USUARIO =
            new Usuario("uuid-1", "auth0|1", "ana@uyustus.bo", "Vendedor", "Activo");

    private UsuarioRepository repositorio;
    private UsuarioViewModel viewModel;

    /** Prepara el repositorio simulado y el ViewModel. */
    @Before
    public void preparar() {
        repositorio = mock(UsuarioRepository.class);
        viewModel = new UsuarioViewModel(repositorio);
    }

    /** El perfil sincronizado se publica y el indicador de carga se apaga. */
    @Test
    @SuppressWarnings("unchecked")
    public void inicioSesionPublicaPerfil() {
        doAnswer(inv -> {
            ((Callback<Usuario>) inv.getArgument(1)).onExito(USUARIO);
            return null;
        }).when(repositorio).iniciarSesion(isNull(), any());

        viewModel.iniciarSesion(null);

        assertEquals(USUARIO, viewModel.getUsuario().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
        assertNull(viewModel.getError().getValue());
    }

    /** Los fallos del repositorio llegan al LiveData de error. */
    @Test
    @SuppressWarnings("unchecked")
    public void errorSeMuestraEnLaUi() {
        doAnswer(inv -> {
            ((Callback<Usuario>) inv.getArgument(1)).onError("sin conexión");
            return null;
        }).when(repositorio).iniciarSesion(isNull(), any());

        viewModel.iniciarSesion(null);

        assertEquals("sin conexión", viewModel.getError().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
        assertNull(viewModel.getUsuario().getValue());
    }

    /** Sin sesión guardada no se intenta sincronizar. */
    @Test
    public void restaurarSinSesionNoLlamaAlRepositorio() {
        when(repositorio.haySesion()).thenReturn(false);
        viewModel.restaurarSesion();
        verify(repositorio, never()).restaurarSesion(any());
        assertNull(viewModel.getUsuario().getValue());
    }

    /** La sesión guardada se restaura y publica el perfil. */
    @Test
    @SuppressWarnings("unchecked")
    public void restaurarConSesionPublicaPerfil() {
        when(repositorio.haySesion()).thenReturn(true);
        doAnswer(inv -> {
            ((Callback<Usuario>) inv.getArgument(0)).onExito(USUARIO);
            return null;
        }).when(repositorio).restaurarSesion(any());

        viewModel.restaurarSesion();

        assertEquals(USUARIO, viewModel.getUsuario().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** Cerrar sesión limpia el perfil y avisa a la UI. */
    @Test
    public void cerrarSesionLimpiaPerfil() {
        doAnswer(inv -> {
            ((Runnable) inv.getArgument(1)).run();
            return null;
        }).when(repositorio).cerrarSesion(isNull(), any());

        AtomicBoolean notificado = new AtomicBoolean(false);
        viewModel.cerrarSesion(null, () -> notificado.set(true));

        assertTrue(notificado.get());
        assertNull(viewModel.getUsuario().getValue());
    }

    /** Los flags de sesión y proveedor se delegan al repositorio. */
    @Test
    public void estadoDeProveedorSeDelega() {
        when(repositorio.proveedorDisponible()).thenReturn(true);
        when(repositorio.haySesion()).thenReturn(false);
        assertTrue(viewModel.proveedorDisponible());
        assertFalse(viewModel.haySesion());
    }

    /** Activar vendedor y actualizar correo publican el usuario nuevo y aviso en la UI. */
    @Test
    @SuppressWarnings("unchecked")
    public void activarVendedorYActualizarCorreoPublicanAviso() {
        Usuario vendedor = new Usuario("uuid-1", "auth0|1", "nuevo@uyustus.bo",
                "Vendedor", "Activo");
        doAnswer(inv -> {
            ((Callback<Usuario>) inv.getArgument(0)).onExito(vendedor);
            return null;
        }).when(repositorio).activarVendedor(any());
        doAnswer(inv -> {
            ((Callback<Usuario>) inv.getArgument(1)).onExito(vendedor);
            return null;
        }).when(repositorio).actualizarCorreo(eq("nuevo@uyustus.bo"), any());

        viewModel.activarVendedor();
        assertEquals("Cuenta activada como Vendedor", viewModel.getAviso().getValue());
        assertEquals("Vendedor", viewModel.getUsuario().getValue().getRol());

        viewModel.actualizarCorreo("nuevo@uyustus.bo");
        assertEquals("Correo de contacto actualizado", viewModel.getAviso().getValue());
        assertEquals("nuevo@uyustus.bo", viewModel.getUsuario().getValue().getCorreo());
    }
}
