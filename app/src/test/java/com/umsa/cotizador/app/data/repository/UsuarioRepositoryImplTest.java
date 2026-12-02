package com.umsa.cotizador.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.remote.AutenticacionDataSource;
import com.umsa.cotizador.app.data.remote.UsuarioDataSource;

import org.junit.Before;
import org.junit.Test;

import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** Pruebas del repositorio de usuarios sin depender de Android ni de la red. */
public class UsuarioRepositoryImplTest {
    private static final CredencialesAuth0 CREDENCIALES =
            new CredencialesAuth0("auth0|1", "ana@uyustus.bo", "Comprador", "id-token");
    private static final Usuario USUARIO =
            new Usuario("uuid-1", "auth0|1", "ana@uyustus.bo", "Vendedor", "Activo");

    private AutenticacionDataSource autenticacion;
    private UsuarioDataSource usuariosRemoto;
    private SesionStore sesion;
    private UsuarioRepositoryImpl repositorio;

    /** Ejecutor sin hilos para que las pruebas sean deterministas. */
    private static final class EjecutorDirecto extends AbstractExecutorService {
        @Override public void execute(Runnable tarea) { tarea.run(); }
        @Override public void shutdown() { }
        @Override public java.util.List<Runnable> shutdownNow() { return java.util.Collections.emptyList(); }
        @Override public boolean isShutdown() { return false; }
        @Override public boolean isTerminated() { return false; }
        @Override public boolean awaitTermination(long timeout, TimeUnit unit) { return true; }
    }

    /** Prepara los mocks y el repositorio con dispatcher directo. */
    @Before
    @SuppressWarnings("unchecked")
    public void preparar() {
        autenticacion = mock(AutenticacionDataSource.class);
        usuariosRemoto = mock(UsuarioDataSource.class);
        sesion = mock(SesionStore.class);
        repositorio = new UsuarioRepositoryImpl(autenticacion, usuariosRemoto, sesion,
                new EjecutorDirecto(), tarea -> tarea.run());
    }

    /** El login guarda la sesión y guarda el rol que viene de la base. */
    @Test
    @SuppressWarnings("unchecked")
    public void inicioSesionSincronizaRol() {
        doAnswer(inv -> {
            ((Callback<CredencialesAuth0>) inv.getArgument(1)).onExito(CREDENCIALES);
            return null;
        }).when(autenticacion).iniciarSesion(isNull(), any());
        doAnswer(inv -> {
            ((Callback<Usuario>) inv.getArgument(1)).onExito(USUARIO);
            return null;
        }).when(usuariosRemoto).sincronizar(eq(CREDENCIALES), any());

        AtomicReference<Usuario> resultado = new AtomicReference<>();
        repositorio.iniciarSesion(null, new Callback<Usuario>() {
            @Override public void onExito(Usuario dato) { resultado.set(dato); }
            @Override public void onError(String mensaje) { }
        });

        assertEquals(USUARIO, resultado.get());
        verify(sesion).guardar(CREDENCIALES);
        verify(sesion).actualizarPerfil("uuid-1", "Vendedor");
    }

    /** Un error de Auth0 no debe sincronizar ni guardar sesión. */
    @Test
    @SuppressWarnings("unchecked")
    public void errorDeAuth0SePropaga() {
        doAnswer(inv -> {
            ((Callback<CredencialesAuth0>) inv.getArgument(1)).onError("credenciales inválidas");
            return null;
        }).when(autenticacion).iniciarSesion(isNull(), any());

        AtomicReference<String> error = new AtomicReference<>();
        repositorio.iniciarSesion(null, new Callback<Usuario>() {
            @Override public void onExito(Usuario dato) { }
            @Override public void onError(String mensaje) { error.set(mensaje); }
        });

        assertEquals("credenciales inválidas", error.get());
        verify(usuariosRemoto, never()).sincronizar(any(), any());
        verify(sesion, never()).guardar(any());
    }

    /** Sin sesión local no se llama a Supabase. */
    @Test
    public void restaurarSinSesionAvisaError() {
        when(sesion.haySesion()).thenReturn(false);
        AtomicReference<String> error = new AtomicReference<>();
        repositorio.restaurarSesion(new Callback<Usuario>() {
            @Override public void onExito(Usuario dato) { }
            @Override public void onError(String mensaje) { error.set(mensaje); }
        });
        assertEquals("No hay sesión iniciada.", error.get());
        verify(usuariosRemoto, never()).sincronizar(any(), any());
    }

    /** Cerrar sesión borra la sesión local y avisa cuando terminó. */
    @Test
    public void cerrarSesionLimpiaAlmacen() {
        doAnswer(inv -> {
            ((Runnable) inv.getArgument(1)).run();
            return null;
        }).when(autenticacion).cerrarSesion(isNull(), any());
        AtomicBoolean termino = new AtomicBoolean(false);
        repositorio.cerrarSesion(null, () -> termino.set(true));
        assertTrue(termino.get());
        verify(sesion).cerrar();
    }

    /** La disponibilidad de Auth0 se delega al proveedor. */
    @Test
    public void proveedorDisponibleDelega() {
        when(autenticacion.estaDisponible()).thenReturn(true);
        assertTrue(repositorio.proveedorDisponible());
        when(autenticacion.estaDisponible()).thenReturn(false);
        assertFalse(repositorio.proveedorDisponible());
        when(sesion.credenciales()).thenReturn(new CredencialesAuth0("", "", "Comprador", ""));
        assertEquals("Comprador", repositorio.rolActual());
    }

    /** El login directo con rol Vendedor o Comprador envía el rol solicitado al backend. */
    @Test
    @SuppressWarnings("unchecked")
    public void registroDirectoAsignaRolSolicitado() {
        CredencialesAuth0 credComprador = new CredencialesAuth0(
                "auth0|sub-1", "vend@uyustus.bo", "Comprador", "jwt-token");
        doAnswer(inv -> {
            ((Callback<CredencialesAuth0>) inv.getArgument(1)).onExito(credComprador);
            return null;
        }).when(autenticacion).iniciarSesion(isNull(), any());
        doAnswer(inv -> {
            ((Callback<Usuario>) inv.getArgument(2)).onExito(USUARIO);
            return null;
        }).when(usuariosRemoto).sincronizar(any(), eq("Vendedor"), any());

        AtomicReference<Usuario> resultado = new AtomicReference<>();
        repositorio.iniciarSesion(null, "Vendedor", new Callback<Usuario>() {
            @Override public void onExito(Usuario dato) { resultado.set(dato); }
            @Override public void onError(String mensaje) { }
        });

        assertEquals("Vendedor", resultado.get().getRol());
        verify(sesion).actualizarPerfil("uuid-1", "Vendedor");

        AtomicReference<String> errorAdmin = new AtomicReference<>();
        when(sesion.haySesion()).thenReturn(true);
        repositorio.seleccionarRolDirecto("Administrador", new Callback<Usuario>() {
            @Override public void onExito(Usuario dato) { }
            @Override public void onError(String mensaje) { errorAdmin.set(mensaje); }
        });
        assertEquals("Rol directo no permitido.", errorAdmin.get());
    }

    /** Valida el formato de correo y actualiza las credenciales guardadas al guardar. */
    @Test
    @SuppressWarnings("unchecked")
    public void actualizarCorreoValidaYPersiste() {
        when(sesion.haySesion()).thenReturn(true);
        when(sesion.idUsuario()).thenReturn("uuid-1");
        when(sesion.credenciales()).thenReturn(CREDENCIALES);

        AtomicReference<String> errFormato = new AtomicReference<>();
        repositorio.actualizarCorreo("invalido", new Callback<Usuario>() {
            @Override public void onExito(Usuario dato) { }
            @Override public void onError(String mensaje) { errFormato.set(mensaje); }
        });
        assertEquals("Ingresa un correo electrónico válido.", errFormato.get());
        verify(usuariosRemoto, never()).actualizarCorreo(any(), any(), any());

        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(2)).onExito(null);
            return null;
        }).when(usuariosRemoto).actualizarCorreo(eq("uuid-1"), eq("nuevo@uyustus.bo"), any());

        AtomicReference<Usuario> resultado = new AtomicReference<>();
        repositorio.actualizarCorreo("  nuevo@uyustus.bo ", new Callback<Usuario>() {
            @Override public void onExito(Usuario dato) { resultado.set(dato); }
            @Override public void onError(String mensaje) { }
        });
        assertEquals("nuevo@uyustus.bo", resultado.get().getCorreo());
        verify(sesion).guardar(any());
    }
}
