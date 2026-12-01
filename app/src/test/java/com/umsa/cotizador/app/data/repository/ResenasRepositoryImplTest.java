package com.umsa.cotizador.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Comentario;
import com.umsa.cotizador.app.data.model.ResumenCalificaciones;
import com.umsa.cotizador.app.data.remote.ResenasDataSource;

import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** Pruebas unitarias del repositorio de reseñas y reportes sin Android ni red. */
public class ResenasRepositoryImplTest {
    private static final String ID_USUARIO = "uuid-comp-1";
    private ResenasDataSource remoto;
    private SesionStore sesion;
    private ResenasRepositoryImpl repositorio;

    /** Ejecutor sincrónico para pruebas deterministas. */
    private static final class EjecutorDirecto extends AbstractExecutorService {
        @Override
        public void execute(Runnable tarea) {
            tarea.run();
        }

        @Override
        public void shutdown() {
        }

        @Override
        public List<Runnable> shutdownNow() {
            return Collections.emptyList();
        }

        @Override
        public boolean isShutdown() {
            return false;
        }

        @Override
        public boolean isTerminated() {
            return false;
        }

        @Override
        public boolean awaitTermination(long timeout, TimeUnit unit) {
            return true;
        }
    }

    /** Prepara sesión autenticada de comprador por defecto. */
    @Before
    public void preparar() {
        remoto = mock(ResenasDataSource.class);
        sesion = mock(SesionStore.class);
        when(sesion.haySesion()).thenReturn(true);
        when(sesion.idUsuario()).thenReturn(ID_USUARIO);
        repositorio = new ResenasRepositoryImpl(
                remoto, sesion, new EjecutorDirecto(), tarea -> tarea.run());
    }

    /** Compradores anónimos pueden leer reseñas pero no calificar, comentar ni reportar. */
    @Test
    public void anonimoPuedeLeerPeroNoEscribir() {
        when(sesion.haySesion()).thenReturn(false);
        assertFalse(repositorio.estaAutenticado());

        AtomicReference<String> errCal = new AtomicReference<>();
        AtomicReference<String> errCom = new AtomicReference<>();
        AtomicReference<String> errRep = new AtomicReference<>();

        repositorio.calificar("prod-1", 5, capturarError(errCal));
        repositorio.comentar("prod-1", "pub-1", "Buen precio", Comentario.TIPO_PRECIO,
                capturarError(errCom));
        repositorio.reportarPuesto("neg-1", "Puesto cerrado", capturarError(errRep));

        assertEquals("Inicia sesión para calificar, comentar o reportar.", errCal.get());
        assertEquals("Inicia sesión para calificar, comentar o reportar.", errCom.get());
        assertEquals("Inicia sesión para calificar, comentar o reportar.", errRep.get());
        verify(remoto, never()).guardarCalificacion(any(), any(), anyInt(), any());
        verify(remoto, never()).crearComentario(any(), any(), any(), any(), any(), any());
        verify(remoto, never()).enviarReporte(any(), any(), any(), any());
    }

    /** Valida rango 1..5, categoría de comentario y campos no vacíos. */
    @Test
    public void validacionesDeDominioRechazanDatosInvalidos() {
        AtomicReference<String> errEstrellas = new AtomicReference<>();
        repositorio.calificar("prod-1", 0, capturarError(errEstrellas));
        assertEquals("Selecciona una calificación entre 1 y 5 estrellas.", errEstrellas.get());

        AtomicReference<String> errTipo = new AtomicReference<>();
        repositorio.comentar("prod-1", "pub-1", "Texto", "INVALIDO", capturarError(errTipo));
        assertEquals("Selecciona un tipo de comentario válido.", errTipo.get());

        AtomicReference<String> errTexto = new AtomicReference<>();
        repositorio.comentar("prod-1", "pub-1", "   ", Comentario.TIPO_PRECIO,
                capturarError(errTexto));
        assertEquals("Escribe un comentario de hasta 500 caracteres.", errTexto.get());

        AtomicReference<String> errMotivo = new AtomicReference<>();
        repositorio.reportarPuesto("neg-1", " ", capturarError(errMotivo));
        assertEquals("Describe el motivo del reporte (máximo 500 caracteres).", errMotivo.get());

        verify(remoto, never()).guardarCalificacion(any(), any(), anyInt(), any());
        verify(remoto, never()).crearComentario(any(), any(), any(), any(), any(), any());
        verify(remoto, never()).enviarReporte(any(), any(), any(), any());
    }

    /** Lectura de calificaciones y acciones válidas delegan al origen remoto. */
    @Test
    @SuppressWarnings("unchecked")
    public void accionesValidasDeleganAlRemoto() {
        assertTrue(repositorio.estaAutenticado());
        ResumenCalificaciones esperado = new ResumenCalificaciones(4.5, 2, 5);
        doAnswer(inv -> {
            ((Callback<ResumenCalificaciones>) inv.getArgument(2)).onExito(esperado);
            return null;
        }).when(remoto).cargarResumenCalificaciones(eq("prod-1"), eq(ID_USUARIO), any());
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(3)).onExito(null);
            return null;
        }).when(remoto).guardarCalificacion(eq(ID_USUARIO), eq("prod-1"), eq(5), any());
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(5)).onExito(null);
            return null;
        }).when(remoto).crearComentario(eq(ID_USUARIO), eq("prod-1"), eq("pub-1"),
                eq("Precio real"), eq(Comentario.TIPO_PRECIO), any());
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(3)).onExito(null);
            return null;
        }).when(remoto).enviarReporte(eq(ID_USUARIO), eq("neg-1"), eq("Precio falso"), any());

        AtomicReference<ResumenCalificaciones> resRef = new AtomicReference<>();
        AtomicReference<String> err = new AtomicReference<>();
        repositorio.cargarResumenCalificaciones("prod-1",
                new Callback<ResumenCalificaciones>() {
                    @Override
                    public void onExito(ResumenCalificaciones dato) {
                        resRef.set(dato);
                    }

                    @Override
                    public void onError(String mensaje) {
                        err.set(mensaje);
                    }
                });
        assertNull(err.get());
        assertEquals(4.5, resRef.get().getPromedio(), 0.01);

        AtomicBoolean okCal = new AtomicBoolean();
        AtomicBoolean okCom = new AtomicBoolean();
        AtomicBoolean okRep = new AtomicBoolean();
        repositorio.calificar("prod-1", 5, marcarExito(okCal));
        repositorio.comentar("prod-1", "pub-1", "  Precio real  ", Comentario.TIPO_PRECIO,
                marcarExito(okCom));
        repositorio.reportarPuesto("neg-1", " Precio falso ", marcarExito(okRep));

        assertTrue(okCal.get());
        assertTrue(okCom.get());
        assertTrue(okRep.get());
    }

    private Callback<Void> capturarError(AtomicReference<String> destino) {
        return new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
            }

            @Override
            public void onError(String mensaje) {
                destino.set(mensaje);
            }
        };
    }

    private Callback<Void> marcarExito(AtomicBoolean bandera) {
        return new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                bandera.set(true);
            }

            @Override
            public void onError(String mensaje) {
            }
        };
    }
}
