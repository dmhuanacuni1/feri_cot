package com.umsa.cotizador.app.data.repository;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenAdmin;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.remote.AdminDataSource;
import com.umsa.cotizador.app.utils.ResumenAdminCalculator;
import com.umsa.cotizador.app.utils.Validaciones;

import java.util.List;
import java.util.concurrent.ExecutorService;

/**
 * Repositorio de administración con inyección por constructor y verificación RBAC.
 */
public final class AdminRepositoryImpl implements AdminRepository {
    private static final String SIN_PERMISO = "Acceso reservado al rol Administrador.";
    private static final String ESTADO_ACTIVO = "Activo";
    private static final String ESTADO_SUSPENDIDO = "Suspendido";

    private final AdminDataSource remoto;
    private final SesionStore sesion;
    private final ExecutorService executor;
    private final MainDispatcher dispatcher;

    /** Crea el repositorio con todas sus dependencias inyectadas. */
    public AdminRepositoryImpl(AdminDataSource remoto, SesionStore sesion,
                               ExecutorService executor, MainDispatcher dispatcher) {
        this.remoto = remoto;
        this.sesion = sesion;
        this.executor = executor;
        this.dispatcher = dispatcher;
    }

    @Override
    public void listarUsuarios(Callback<List<Usuario>> callback) {
        if (!esAdministrador()) {
            fallar(callback, SIN_PERMISO);
            return;
        }
        executor.execute(() -> remoto.listarUsuarios(reenviar(callback)));
    }

    @Override
    public void actualizarUsuario(String idUsuario, String nuevoRol, String nuevoEstado,
                                  Callback<Void> callback) {
        if (!esAdministrador()) {
            fallar(callback, SIN_PERMISO);
            return;
        }
        if (!Validaciones.noVacio(idUsuario) || !Rol.esValido(nuevoRol)) {
            fallar(callback, "Selecciona un usuario y un rol válido.");
            return;
        }
        if (!ESTADO_ACTIVO.equals(nuevoEstado) && !ESTADO_SUSPENDIDO.equals(nuevoEstado)) {
            fallar(callback, "El estado del usuario debe ser Activo o Suspendido.");
            return;
        }
        if (idUsuario.equals(sesion.idUsuario())
                && (!Rol.ADMINISTRADOR.equals(nuevoRol) || !ESTADO_ACTIVO.equals(nuevoEstado))) {
            fallar(callback, "No puedes quitarte tu propio rol ni suspenderte.");
            return;
        }
        executor.execute(() -> remoto.actualizarUsuario(
                idUsuario, nuevoRol, nuevoEstado, reenviar(callback)));
    }

    @Override
    public void listarNegocios(Callback<List<Negocio>> callback) {
        if (!esAdministrador()) {
            fallar(callback, SIN_PERMISO);
            return;
        }
        executor.execute(() -> remoto.listarNegocios(reenviar(callback)));
    }

    @Override
    public void cambiarEstadoNegocio(String idNegocio, String nuevoEstado,
                                     Callback<Void> callback) {
        if (!esAdministrador()) {
            fallar(callback, SIN_PERMISO);
            return;
        }
        if (!Validaciones.noVacio(idNegocio) || !Negocio.estadoValido(nuevoEstado)) {
            fallar(callback, "Estado de negocio no válido.");
            return;
        }
        executor.execute(() -> remoto.actualizarEstadoNegocio(
                idNegocio, nuevoEstado, reenviar(callback)));
    }

    @Override
    public void listarPublicaciones(Callback<List<ResultadoBusqueda>> callback) {
        if (!esAdministrador()) {
            fallar(callback, SIN_PERMISO);
            return;
        }
        executor.execute(() -> remoto.listarPublicaciones(reenviar(callback)));
    }

    @Override
    public void actualizarPublicacion(String idPublicacion, boolean verificado, String nuevoEstado,
                                      Callback<Void> callback) {
        if (!esAdministrador()) {
            fallar(callback, SIN_PERMISO);
            return;
        }
        if (!Validaciones.noVacio(idPublicacion) || !Publicacion.estadoValido(nuevoEstado)) {
            fallar(callback, "Estado de publicación no válido.");
            return;
        }
        executor.execute(() -> remoto.actualizarPublicacion(
                idPublicacion, verificado, nuevoEstado, reenviar(callback)));
    }

    @Override
    public void listarReportes(Callback<List<Reporte>> callback) {
        if (!esAdministrador()) {
            fallar(callback, SIN_PERMISO);
            return;
        }
        executor.execute(() -> remoto.listarReportes(reenviar(callback)));
    }

    @Override
    public void cambiarEstadoReporte(String idReporte, String nuevoEstado,
                                     Callback<Void> callback) {
        if (!esAdministrador()) {
            fallar(callback, SIN_PERMISO);
            return;
        }
        if (!Validaciones.noVacio(idReporte) || !Reporte.estadoValido(nuevoEstado)) {
            fallar(callback, "Estado de reporte no válido.");
            return;
        }
        executor.execute(() -> remoto.actualizarEstadoReporte(
                idReporte, nuevoEstado, reenviar(callback)));
    }

    @Override
    public boolean esAdministrador() {
        if (!sesion.haySesion()) {
            return false;
        }
        CredencialesAuth0 credenciales = sesion.credenciales();
        return credenciales != null && Rol.ADMINISTRADOR.equals(credenciales.getRolClaim());
    }

    @Override
    public void obtenerResumenAdmin(Callback<ResumenAdmin> callback) {
        if (!esAdministrador()) {
            fallar(callback, SIN_PERMISO);
            return;
        }
        executor.execute(() -> cargarResumenSecuencial(callback));
    }

    private void cargarResumenSecuencial(Callback<ResumenAdmin> callback) {
        remoto.listarUsuarios(new Callback<List<Usuario>>() {
            @Override
            public void onExito(List<Usuario> usuarios) {
                remoto.listarNegocios(new Callback<List<Negocio>>() {
                    @Override
                    public void onExito(List<Negocio> negocios) {
                        cargarPublicacionesYReportes(usuarios, negocios, callback);
                    }

                    @Override
                    public void onError(String mensaje) {
                        fallar(callback, mensaje);
                    }
                });
            }

            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        });
    }

    private void cargarPublicacionesYReportes(List<Usuario> usuarios,
                                              List<Negocio> negocios,
                                              Callback<ResumenAdmin> callback) {
        remoto.listarPublicaciones(new Callback<List<ResultadoBusqueda>>() {
            @Override
            public void onExito(List<ResultadoBusqueda> publicaciones) {
                remoto.listarReportes(new Callback<List<Reporte>>() {
                    @Override
                    public void onExito(List<Reporte> reportes) {
                        ResumenAdmin resumen = ResumenAdminCalculator.calcular(
                                usuarios, negocios, publicaciones, reportes);
                        dispatcher.ejecutar(() -> callback.onExito(resumen));
                    }

                    @Override
                    public void onError(String mensaje) {
                        fallar(callback, mensaje);
                    }
                });
            }

            @Override
            public void onError(String mensaje) {
                fallar(callback, mensaje);
            }
        });
    }

    private <T> Callback<T> reenviar(Callback<T> destino) {
        return new Callback<T>() {
            @Override
            public void onExito(T dato) {
                dispatcher.ejecutar(() -> destino.onExito(dato));
            }

            @Override
            public void onError(String mensaje) {
                fallar(destino, mensaje);
            }
        };
    }

    private <T> void fallar(Callback<T> callback, String mensaje) {
        dispatcher.ejecutar(() -> callback.onError(mensaje));
    }
}
