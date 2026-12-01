package com.umsa.cotizador.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.ItemListaDeseos;
import com.umsa.cotizador.app.data.model.ListaDeseos;
import com.umsa.cotizador.app.data.model.Producto;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.remote.ListaDeseosDataSource;

import org.junit.Before;
import org.junit.Test;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/** Pruebas unitarias del repositorio de Lista de Deseos sin Android ni red. */
public class ListaDeseosRepositoryImplTest {
    private static final String ID_SESION = "sesion-anonima-123";
    private static final String ID_USUARIO = "uuid-comprador";
    private static final Publicacion PUBLICACION = new Publicacion(
            "pub-1", "neg-1", "Puesto 1",
            new Producto("prod-1", "cat-1", "Ferretería", "Taladro", "", "",
                    Producto.ESTADO_ACTIVO, null),
            new BigDecimal("250.00"), 3, Publicacion.ESTADO_ACTIVA, false, null, null);

    private ListaDeseosDataSource remoto;
    private ListaDeseosLocalStore local;
    private SesionStore sesion;
    private RecordatorioScheduler recordatorio;
    private ListaDeseosRepositoryImpl repositorio;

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

    /** Prepara mocks con comprador anónimo inicial. */
    @Before
    public void preparar() {
        remoto = mock(ListaDeseosDataSource.class);
        local = mock(ListaDeseosLocalStore.class);
        sesion = mock(SesionStore.class);
        recordatorio = mock(RecordatorioScheduler.class);
        when(local.obtenerOGenerarIdSesion()).thenReturn(ID_SESION);
        when(local.leerItems()).thenReturn(Collections.emptyList());
        when(sesion.haySesion()).thenReturn(false);
        when(sesion.idUsuario()).thenReturn("");
        repositorio = new ListaDeseosRepositoryImpl(remoto, local, sesion, recordatorio,
                new EjecutorDirecto(), Runnable::run);
    }

    /** Comprador anónimo agrega un ítem localmente con id_usuario nulo e id_sesion. */
    @Test
    public void agregarAnonimoGuardaLocalConIdSesion() {
        AtomicReference<ListaDeseos> resultado = new AtomicReference<>();
        repositorio.agregar(PUBLICACION, new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                resultado.set(dato);
            }

            @Override
            public void onError(String mensaje) {
            }
        });

        assertNull(resultado.get().getIdUsuario());
        assertEquals(ID_SESION, resultado.get().getIdSesion());
        assertEquals(1, resultado.get().getItems().size());
        assertEquals(new BigDecimal("250.00"), resultado.get().getTotalEstimado());
        verify(local).guardarItems(any());
        verify(remoto, never()).guardar(any(), any(), any(), any(), any());
    }

    /** Al autenticarse, asocia los ítems de la sesión anónima con la cuenta del usuario. */
    @Test
    @SuppressWarnings("unchecked")
    public void cargarAutenticadoFusionaYAsociaSesionAnonima() {
        ItemListaDeseos itemLocal = new ItemListaDeseos(
                "pub-1", "Taladro", "Puesto 1", new BigDecimal("250.00"), 2);
        when(sesion.haySesion()).thenReturn(true);
        when(sesion.idUsuario()).thenReturn(ID_USUARIO);
        when(local.leerItems()).thenReturn(Collections.singletonList(itemLocal));

        doAnswer(inv -> {
            ((Callback<ListaDeseos>) inv.getArgument(1)).onExito(new ListaDeseos(
                    "", ID_USUARIO, null, ListaDeseos.ESTADO_ABIERTA,
                    Collections.emptyList(), BigDecimal.ZERO));
            return null;
        }).when(remoto).cargarAbierta(eq(ID_USUARIO), any());
        doAnswer(inv -> {
            ((Callback<ListaDeseos>) inv.getArgument(4)).onExito(new ListaDeseos(
                    "lista-uuid", ID_USUARIO, ID_SESION, ListaDeseos.ESTADO_ABIERTA,
                    Collections.singletonList(itemLocal), new BigDecimal("500.00")));
            return null;
        }).when(remoto).guardar(eq(ID_USUARIO), eq(ID_SESION),
                eq(ListaDeseos.ESTADO_ABIERTA), any(), any());

        AtomicReference<ListaDeseos> resultado = new AtomicReference<>();
        repositorio.cargar(new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                resultado.set(dato);
            }

            @Override
            public void onError(String mensaje) {
            }
        });

        assertEquals("lista-uuid", resultado.get().getId());
        assertEquals(ID_USUARIO, resultado.get().getIdUsuario());
        verify(remoto).guardar(eq(ID_USUARIO), eq(ID_SESION),
                eq(ListaDeseos.ESTADO_ABIERTA), any(), any());
    }

    /** Primera cotización anónima programa el recordatorio de 24 horas. */
    @Test
    public void primeraCotizacionAnonimaPrograma24Horas() {
        ItemListaDeseos item = new ItemListaDeseos(
                "pub-1", "Taladro", "Puesto 1", new BigDecimal("250.00"), 1);
        when(local.leerItems()).thenReturn(Collections.singletonList(item));
        when(local.tienePrimeraCotizacion()).thenReturn(false);
        when(local.getConteoCotizaciones()).thenReturn(0);
        when(local.registrarCotizacionAnonima()).thenReturn(1);

        AtomicReference<ListaDeseos> resultado = new AtomicReference<>();
        repositorio.generarCotizacion(new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                resultado.set(dato);
            }

            @Override
            public void onError(String mensaje) {
            }
        });

        assertEquals(ListaDeseos.ESTADO_COTIZADA, resultado.get().getEstado());
        verify(recordatorio).programar24Horas();
        verify(recordatorio, never()).notificarLimiteAlcanzado();
    }

    /** Al llegar a la 3ª cotización anónima dispara notificación; al intentar la 4ª exige login. */
    @Test
    public void limiteTresCotizacionesDisparaNotificacionYExigeLogin() {
        ItemListaDeseos item = new ItemListaDeseos(
                "pub-1", "Taladro", "Puesto 1", new BigDecimal("250.00"), 1);
        when(local.leerItems()).thenReturn(Collections.singletonList(item));
        when(local.tienePrimeraCotizacion()).thenReturn(true);
        when(local.getConteoCotizaciones()).thenReturn(2);
        when(local.registrarCotizacionAnonima()).thenReturn(3);

        AtomicReference<ListaDeseos> tercera = new AtomicReference<>();
        repositorio.generarCotizacion(new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
                tercera.set(dato);
            }

            @Override
            public void onError(String mensaje) {
            }
        });
        assertEquals(ListaDeseos.ESTADO_COTIZADA, tercera.get().getEstado());
        verify(recordatorio).notificarLimiteAlcanzado();

        when(local.getConteoCotizaciones()).thenReturn(3);
        AtomicReference<String> errorCuarta = new AtomicReference<>();
        repositorio.generarCotizacion(new Callback<ListaDeseos>() {
            @Override
            public void onExito(ListaDeseos dato) {
            }

            @Override
            public void onError(String mensaje) {
                errorCuarta.set(mensaje);
            }
        });
        assertTrue(errorCuarta.get().startsWith(ListaDeseosRepository.ERROR_LIMITE_ANONIMO));
    }
}
