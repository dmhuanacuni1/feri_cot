package com.umsa.cotizador.app.data.repository;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResumenAdmin;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.remote.AdminDataSource;

import org.junit.Before;
import org.junit.Test;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.AbstractExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/** Pruebas unitarias de RBAC y moderación administrativa sin Android ni red. */
public class AdminRepositoryImplTest {
    private static final String ID_ADMIN = "uuid-admin-1";
    private AdminDataSource remoto;
    private SesionStore sesion;
    private AdminRepositoryImpl repositorio;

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

    /** Configura un repositorio con sesión activa de Administrador por defecto. */
    @Before
    public void preparar() {
        remoto = mock(AdminDataSource.class);
        sesion = mock(SesionStore.class);
        when(sesion.haySesion()).thenReturn(true);
        when(sesion.idUsuario()).thenReturn(ID_ADMIN);
        when(sesion.credenciales()).thenReturn(
                new CredencialesAuth0("auth0|admin", "admin@uyustus.bo",
                        Rol.ADMINISTRADOR, "token"));
        repositorio = new AdminRepositoryImpl(
                remoto, sesion, new EjecutorDirecto(), tarea -> tarea.run());
    }

    /** Usuarios sin rol Administrador son rechazados localmente antes de tocar la red. */
    @Test
    public void noAdministradorEsRechazadoSinLlamarRed() {
        when(sesion.credenciales()).thenReturn(
                new CredencialesAuth0("auth0|comp", "c@uyustus.bo", Rol.COMPRADOR, "token"));
        assertFalse(repositorio.esAdministrador());

        AtomicReference<String> error = new AtomicReference<>();
        repositorio.cambiarEstadoNegocio("neg-1", Negocio.ESTADO_ACTIVO, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
            }

            @Override
            public void onError(String mensaje) {
                error.set(mensaje);
            }
        });

        assertEquals("Acceso reservado al rol Administrador.", error.get());
        verify(remoto, never()).actualizarEstadoNegocio(any(), any(), any());
    }

    /** Un administrador no puede degradar ni suspender su propia cuenta activa. */
    @Test
    public void noPuedeQuitarsePropioRolNiSuspenderse() {
        AtomicReference<String> errorRol = new AtomicReference<>();
        repositorio.actualizarUsuario(ID_ADMIN, Rol.VENDEDOR, "Activo", new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
            }

            @Override
            public void onError(String mensaje) {
                errorRol.set(mensaje);
            }
        });
        assertEquals("No puedes quitarte tu propio rol ni suspenderte.", errorRol.get());

        AtomicReference<String> errorEstado = new AtomicReference<>();
        repositorio.actualizarUsuario(ID_ADMIN, Rol.ADMINISTRADOR, "Suspendido",
                new Callback<Void>() {
                    @Override
                    public void onExito(Void dato) {
                    }

                    @Override
                    public void onError(String mensaje) {
                        errorEstado.set(mensaje);
                    }
                });
        assertEquals("No puedes quitarte tu propio rol ni suspenderte.", errorEstado.get());
        verify(remoto, never()).actualizarUsuario(any(), any(), any(), any());
    }

    /** Valida dominios permitidos antes de enviar cambios de estado al backend. */
    @Test
    public void validacionesDeEstadoRechazanValoresInvalidos() {
        AtomicReference<String> errorNeg = new AtomicReference<>();
        repositorio.cambiarEstadoNegocio("neg-1", "Desconocido", capturarError(errorNeg));
        assertEquals("Estado de negocio no válido.", errorNeg.get());

        AtomicReference<String> errorPub = new AtomicReference<>();
        repositorio.actualizarPublicacion("pub-1", true, "Borrador", capturarError(errorPub));
        assertEquals("Estado de publicación no válido.", errorPub.get());

        AtomicReference<String> errorRep = new AtomicReference<>();
        repositorio.cambiarEstadoReporte("rep-1", "Archivado", capturarError(errorRep));
        assertEquals("Estado de reporte no válido.", errorRep.get());

        AtomicReference<String> errorUsr = new AtomicReference<>();
        repositorio.actualizarUsuario("u-2", "SuperUser", "Activo", capturarError(errorUsr));
        assertEquals("Selecciona un usuario y un rol válido.", errorUsr.get());

        verify(remoto, never()).actualizarEstadoNegocio(any(), any(), any());
        verify(remoto, never()).actualizarPublicacion(any(), anyBoolean(), any(), any());
        verify(remoto, never()).actualizarEstadoReporte(any(), any(), any());
        verify(remoto, never()).actualizarUsuario(any(), any(), any(), any());
    }

    /** Operaciones válidas de un Administrador se delegan al data source remoto. */
    @Test
    @SuppressWarnings("unchecked")
    public void accionesDeAdministradorDeleganAlRemoto() {
        assertTrue(repositorio.esAdministrador());
        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(2)).onExito(null);
            return null;
        }).when(remoto).actualizarEstadoNegocio(eq("neg-1"), eq(Negocio.ESTADO_ACTIVO), any());

        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(3)).onExito(null);
            return null;
        }).when(remoto).actualizarPublicacion(
                eq("pub-1"), eq(true), eq(Publicacion.ESTADO_ACTIVA), any());

        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(3)).onExito(null);
            return null;
        }).when(remoto).actualizarUsuario(eq("u-2"), eq(Rol.VENDEDOR), eq("Suspendido"), any());

        doAnswer(inv -> {
            ((Callback<Void>) inv.getArgument(2)).onExito(null);
            return null;
        }).when(remoto).actualizarEstadoReporte(eq("rep-1"), eq(Reporte.ESTADO_REVISADO), any());

        AtomicBoolean okNeg = new AtomicBoolean();
        AtomicBoolean okPub = new AtomicBoolean();
        AtomicBoolean okUsr = new AtomicBoolean();
        AtomicBoolean okRep = new AtomicBoolean();

        repositorio.cambiarEstadoNegocio("neg-1", Negocio.ESTADO_ACTIVO, marcarExito(okNeg));
        repositorio.actualizarPublicacion("pub-1", true, Publicacion.ESTADO_ACTIVA,
                marcarExito(okPub));
        repositorio.actualizarUsuario("u-2", Rol.VENDEDOR, "Suspendido", marcarExito(okUsr));
        repositorio.cambiarEstadoReporte("rep-1", Reporte.ESTADO_REVISADO, marcarExito(okRep));

        assertTrue(okNeg.get());
        assertTrue(okPub.get());
        assertTrue(okUsr.get());
        assertTrue(okRep.get());
    }

    /** El listado de reportes devuelve los datos del origen remoto sin alterar. */
    @Test
    @SuppressWarnings("unchecked")
    public void listarReportesDevuelveDatosRemotos() {
        Reporte reporte = new Reporte("rep-1", "u-3", "neg-1", "Puesto 27",
                "c@uyustus.bo", "Precio desactualizado", Reporte.ESTADO_PENDIENTE, "2026-12-01");
        doAnswer(inv -> {
            ((Callback<List<Reporte>>) inv.getArgument(0))
                    .onExito(Collections.singletonList(reporte));
            return null;
        }).when(remoto).listarReportes(any());

        AtomicReference<List<Reporte>> recibido = new AtomicReference<>();
        AtomicReference<String> error = new AtomicReference<>();
        repositorio.listarReportes(new Callback<List<Reporte>>() {
            @Override
            public void onExito(List<Reporte> dato) {
                recibido.set(dato);
            }

            @Override
            public void onError(String mensaje) {
                error.set(mensaje);
            }
        });

        assertNull(error.get());
        assertEquals(1, recibido.get().size());
        assertEquals("rep-1", recibido.get().get(0).getId());
    }

    /** El resumen administrativo consolida usuarios, negocios, publicaciones y reportes. */
    @Test
    @SuppressWarnings("unchecked")
    public void obtenerResumenAdminConsolidaMetricas() {
        doAnswer(inv -> {
            ((Callback<List<Usuario>>) inv.getArgument(0)).onExito(
                    Collections.singletonList(new Usuario("u-1", "a|1", "c@u.bo",
                            Rol.COMPRADOR, "Activo")));
            return null;
        }).when(remoto).listarUsuarios(any());
        doAnswer(inv -> {
            ((Callback<List<Negocio>>) inv.getArgument(0)).onExito(Collections.emptyList());
            return null;
        }).when(remoto).listarNegocios(any());
        doAnswer(inv -> {
            ((Callback<List<?>>) inv.getArgument(0)).onExito(Collections.emptyList());
            return null;
        }).when(remoto).listarPublicaciones(any());
        doAnswer(inv -> {
            ((Callback<List<Reporte>>) inv.getArgument(0)).onExito(
                    Collections.singletonList(new Reporte("rep-1", "u-1", "n-1",
                            "Puesto 1", "c@u.bo", "Motivo", Reporte.ESTADO_PENDIENTE, null)));
            return null;
        }).when(remoto).listarReportes(any());

        AtomicReference<ResumenAdmin> resumen = new AtomicReference<>();
        AtomicReference<String> error = new AtomicReference<>();
        repositorio.obtenerResumenAdmin(new Callback<ResumenAdmin>() {
            @Override
            public void onExito(ResumenAdmin dato) {
                resumen.set(dato);
            }

            @Override
            public void onError(String mensaje) {
                error.set(mensaje);
            }
        });

        assertNull(error.get());
        assertEquals(1, resumen.get().getTotalUsuarios());
        assertEquals(1, resumen.get().getCompradores());
        assertEquals(1, resumen.get().getReportesPendientes());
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
