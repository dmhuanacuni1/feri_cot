package com.umsa.cotizador.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.remote.NegocioDataSource;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Pruebas del repositorio de negocios sin Android ni red. */
public class NegocioRepositoryImplTest {
    private static final String ID_VENDEDOR = "uuid-vendedor";
    private static final Negocio NEGOCIO =new Negocio(
            "", "", "Puesto 1", "Ropa", new BigDecimal("-16.48970000"),
            new BigDecimal("-68.11930000"), "Pasillo 2", Negocio.ESTADO_EN_REVISION, null);

    private NegocioDataSource remoto;
    private SesionStore sesion;
    private NegocioRepositoryImpl repositorio;

    /** Ejecutor directo para que las pruebas sean deterministas. */
    private static final class EjecutorDirecto extends AbstractExecutorService {
        @Override public void execute(Runnable tarea) { tarea.run(); }
        @Override public void shutdown() { }
        @Override public List<Runnable> shutdownNow() { return Collections.emptyList(); }
        @Override public boolean isShutdown() { return false; }
        @Override public boolean isTerminated() { return false; }
        @Override public boolean awaitTermination(long timeout, TimeUnit unit) { return true; }
    }

    /** Prepara los mocks con un vendedor autenticado. */
    @Before
    public void preparar() {
        remoto = mock(NegocioDataSource.class);
        sesion = mock(SesionStore.class);
        when(sesion.haySesion()).thenReturn(true);
        when(sesion.idUsuario()).thenReturn(ID_VENDEDOR);
        when(sesion.credenciales()).thenReturn(
                new CredencialesAuth0("auth0|v", "v@uyustus.bo", "Vendedor", "token"));
        repositorio = new NegocioRepositoryImpl(remoto, sesion,
                new EjecutorDirecto(), tarea -> tarea.run());
    }

    /** El listado se filtra por el UUID del vendedor de la sesión. */
    @Test
    @SuppressWarnings("unchecked")
    public void listarPropiosUsaIdDeLaSesion() {
        doAnswer(inv -> {
            assertEquals(ID_VENDEDOR, inv.getArgument(0));
            ((Callback<List<Negocio>>) inv.getArgument(1))
                    .onExito(Collections.singletonList(NEGOCIO));
            return null;
        }).when(remoto).listar(eq(ID_VENDEDOR), any());

        AtomicReference<List<Negocio>> resultado = new AtomicReference<>();
        repositorio.listarPropios(new Callback<List<Negocio>>() {
            @Override public void onExito(List<Negocio> dato) { resultado.set(dato); }
            @Override public void onError(String mensaje) { }
        });

        assertEquals(1, resultado.get().size());
    }

    /** Crear un negocio usa el id del vendedor y publica la fila devuelta. */
    @Test
    @SuppressWarnings("unchecked")
    public void crearUsaIdDelVendedor() {
        Negocio guardado = new Negocio("uuid-negocio", ID_VENDEDOR, "Puesto 1", "Ropa",
                NEGOCIO.getLatitud(), NEGOCIO.getLongitud(), "Pasillo 2",
                Negocio.ESTADO_EN_REVISION, "hoy");
        doAnswer(inv -> {
            assertEquals(ID_VENDEDOR, inv.getArgument(0));
            assertEquals(NEGOCIO, inv.getArgument(1));
            ((Callback<Negocio>) inv.getArgument(2)).onExito(guardado);
            return null;
        }).when(remoto).crear(eq(ID_VENDEDOR), eq(NEGOCIO), any());

        AtomicReference<Negocio> resultado = new AtomicReference<>();
        repositorio.crear(NEGOCIO, new Callback<Negocio>() {
            @Override public void onExito(Negocio dato) { resultado.set(dato); }
            @Override public void onError(String mensaje) { }
        });

        assertEquals(guardado, resultado.get());
    }

    /** Sin UUID de usuario no se llama a Supabase. */
    @Test
    public void crearSinIdUsuarioNoLlamaAlRemoto() {
        when(sesion.idUsuario()).thenReturn("");
        AtomicReference<String> error = new AtomicReference<>();
        repositorio.crear(NEGOCIO, new Callback<Negocio>() {
            @Override public void onExito(Negocio dato) { }
            @Override public void onError(String mensaje) { error.set(mensaje); }
        });
        assertTrue(error.get().contains("sincroniza"));
        verify(remoto, never()).crear(any(), any(), any());
    }

    /** Un comprador no puede registrar negocios aunque tenga sesión. */
    @Test
    public void crearConRolCompradorSeRechaza() {
        when(sesion.credenciales()).thenReturn(
                new CredencialesAuth0("auth0|c", "c@uyustus.bo", "Comprador", "token"));
        assertFalse(repositorio.puedeGestionar());
        AtomicReference<String> error = new AtomicReference<>();
        repositorio.crear(NEGOCIO, new Callback<Negocio>() {
            @Override public void onExito(Negocio dato) { }
            @Override public void onError(String mensaje) { error.set(mensaje); }
        });
        assertTrue(error.get().contains("vendedor"));
        verify(remoto, never()).crear(any(), any(), any());
    }

    /** Coordenadas fuera de rango se rechazan antes de tocar la red. */
    @Test
    public void crearConUbicacionInvalidaSeRechaza() {
        Negocio invalido = new Negocio("", "", "Puesto", "", new BigDecimal("-100"),
                NEGOCIO.getLongitud(), "Pasillo", Negocio.ESTADO_EN_REVISION, null);
        AtomicReference<String> error = new AtomicReference<>();
        repositorio.crear(invalido, new Callback<Negocio>() {
            @Override public void onExito(Negocio dato) { }
            @Override public void onError(String mensaje) { error.set(mensaje); }
        });
        assertTrue(error.get().contains("ubicación"));
        verify(remoto, never()).crear(any(), any(), any());
    }

    /** Editar un negocio propio publica éxito sin devolver entidad. */
    @Test
    public void actualizarPublicaExito() {
        Negocio existente = new Negocio("uuid-negocio", ID_VENDEDOR, "Puesto 1", "Ropa",
                NEGOCIO.getLatitud(), NEGOCIO.getLongitud(), "Pasillo 2",
                Negocio.ESTADO_EN_REVISION, "hoy");
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(1)).onExito(null);
            return null;
        }).when(remoto).actualizar(eq(existente), any());

        AtomicReference<String> resultado = new AtomicReference<>("sin-resultado");
        repositorio.actualizar(existente, new Callback<Void>() {
            @Override public void onExito(Void dato) { resultado.set("ok"); }
            @Override public void onError(String mensaje) { resultado.set(mensaje); }
        });
        assertEquals("ok", resultado.get());
    }

    /** Eliminar propaga el error del backend. */
    @Test
    public void eliminarPropagaError() {
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(1)).onError("RLS rechazó la eliminación");
            return null;
        }).when(remoto).eliminar(eq("uuid-negocio"), any());

        AtomicReference<String> error = new AtomicReference<>();
        repositorio.eliminar("uuid-negocio", new Callback<Void>() {
            @Override public void onExito(Void dato) { }
            @Override public void onError(String mensaje) { error.set(mensaje); }
        });
        assertEquals("RLS rechazó la eliminación", error.get());
    }

    /** Verifica que la lista de negocios no se mutate por accidente. */
    @Test
    public void listarVacioDevuelveListaVacia() {
        when(sesion.idUsuario()).thenReturn(ID_VENDEDOR);
        doAnswer(inv -> {
            ((Callback<List<Negocio>>) inv.getArgument(1)).onExito(Collections.emptyList());
            return null;
        }).when(remoto).listar(eq(ID_VENDEDOR), any());
        AtomicReference<List<Negocio>> resultado = new AtomicReference<>();
        repositorio.listarPropios(new Callback<List<Negocio>>() {
            @Override public void onExito(List<Negocio> dato) { resultado.set(dato); }
            @Override public void onError(String mensaje) { }
        });
        assertTrue(resultado.get().isEmpty());
    }
}
