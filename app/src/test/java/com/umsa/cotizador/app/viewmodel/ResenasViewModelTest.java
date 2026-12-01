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
import com.umsa.cotizador.app.data.model.Comentario;
import com.umsa.cotizador.app.data.model.ResumenCalificaciones;
import com.umsa.cotizador.app.data.repository.ResenasRepository;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;

import java.util.Collections;
import java.util.List;

/** Pruebas unitarias del ViewModel de reseñas y reportes con LiveData sincrónico. */
public class ResenasViewModelTest {
    @Rule
    public InstantTaskExecutorRule executor = new InstantTaskExecutorRule();

    private ResenasRepository repositorio;
    private ResenasViewModel viewModel;

    /** Prepara el repositorio simulado y el ViewModel. */
    @Before
    public void preparar() {
        repositorio = mock(ResenasRepository.class);
        viewModel = new ResenasViewModel(repositorio);
    }

    /** Cargar un producto publica su resumen de votos y listado de comentarios. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarPublicaResumenYComentarios() {
        ResumenCalificaciones resumen = new ResumenCalificaciones(4.0, 3, 4);
        Comentario comentario = new Comentario("c1", "u1", "prod-1", "pub-1",
                "Buen precio", Comentario.TIPO_PRECIO, "2026-12-01");

        doAnswer(inv -> {
            ((Callback<ResumenCalificaciones>) inv.getArgument(1)).onExito(resumen);
            return null;
        }).when(repositorio).cargarResumenCalificaciones(eq("prod-1"), any());
        doAnswer(inv -> {
            ((Callback<List<Comentario>>) inv.getArgument(1))
                    .onExito(Collections.singletonList(comentario));
            return null;
        }).when(repositorio).listarComentarios(eq("prod-1"), any());

        viewModel.cargar("prod-1");

        assertEquals(resumen, viewModel.getResumenCalificaciones().getValue());
        assertEquals(1, viewModel.getComentarios().getValue().size());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** Guardar valoración y comentario emite aviso y recarga el producto. */
    @Test
    @SuppressWarnings("unchecked")
    public void guardarValoracionYComentarioRecargaYPublicaAviso() {
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(2)).onExito(null);
            return null;
        }).when(repositorio).calificar(eq("prod-1"), eq(5), any());
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(4)).onExito(null);
            return null;
        }).when(repositorio).comentar(eq("prod-1"), eq("pub-1"),
                eq("Stock real"), eq(Comentario.TIPO_EXISTENCIA), any());

        viewModel.guardarValoracionYComentario(
                "prod-1", "pub-1", 5, "Stock real", Comentario.TIPO_EXISTENCIA);

        assertEquals("Calificación y comentario guardados", viewModel.getAviso().getValue());
        verify(repositorio).cargarResumenCalificaciones(eq("prod-1"), any());
    }

    /** Reportar puesto emite confirmación y apaga la carga. */
    @Test
    @SuppressWarnings("unchecked")
    public void reportarPuestoPublicaAviso() {
        when(repositorio.estaAutenticado()).thenReturn(true);
        assertTrue(viewModel.estaAutenticado());

        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(2)).onExito(null);
            return null;
        }).when(repositorio).reportarPuesto(eq("neg-1"), eq("No atiende"), any());

        viewModel.reportarPuesto("neg-1", "No atiende");

        assertEquals("Reporte enviado al administrador", viewModel.getAviso().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }

    /** Los errores del repositorio se publican en getError(). */
    @Test
    @SuppressWarnings("unchecked")
    public void errorAlEliminarComentarioSePublicaEnLaUi() {
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(1)).onError("sin permiso");
            return null;
        }).when(repositorio).eliminarComentario(eq("c1"), any());

        viewModel.eliminarComentario("prod-1", "c1");

        assertEquals("sin permiso", viewModel.getError().getValue());
        assertEquals(Boolean.FALSE, viewModel.getCargando().getValue());
    }
}
