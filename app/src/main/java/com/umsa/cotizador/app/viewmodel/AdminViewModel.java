package com.umsa.cotizador.app.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.ResumenAdmin;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.repository.AdminRepository;

import java.util.Collections;
import java.util.List;

/** Estado del panel de administración y veracidad (MVVM). */
public final class AdminViewModel extends ViewModel {
    private final AdminRepository repositorio;
    private final MutableLiveData<List<Negocio>> negocios =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<ResultadoBusqueda>> publicaciones =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<Usuario>> usuarios =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<List<Reporte>> reportes =
            new MutableLiveData<>(Collections.emptyList());
    private final MutableLiveData<ResumenAdmin> resumen = new MutableLiveData<>();
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<String> aviso = new MutableLiveData<>();

    /** Inyecta el repositorio administrativo; la UI no conoce PostgREST. */
    public AdminViewModel(AdminRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Lista de negocios supervisados. */
    public LiveData<List<Negocio>> getNegocios() {
        return negocios;
    }

    /** Lista de publicaciones supervisadas. */
    public LiveData<List<ResultadoBusqueda>> getPublicaciones() {
        return publicaciones;
    }

    /** Lista de usuarios registrados. */
    public LiveData<List<Usuario>> getUsuarios() {
        return usuarios;
    }

    /** Lista de reportes de veracidad. */
    public LiveData<List<Reporte>> getReportes() {
        return reportes;
    }

    /** Resumen estadístico consolidado de la plataforma. */
    public LiveData<ResumenAdmin> getResumen() {
        return resumen;
    }

    /** true mientras hay una operación administrativa en curso. */
    public LiveData<Boolean> getCargando() {
        return cargando;
    }

    /** Mensaje de error listo para mostrar en pantalla. */
    public LiveData<String> getError() {
        return error;
    }

    /** Mensaje de confirmación tras actualizar un registro. */
    public LiveData<String> getAviso() {
        return aviso;
    }

    /** true cuando la sesión activa pertenece a un Administrador. */
    public boolean esAdministrador() {
        return repositorio.esAdministrador();
    }

    /** Carga la lista completa de negocios. */
    public void cargarNegocios() {
        iniciarCarga();
        repositorio.listarNegocios(new Callback<List<Negocio>>() {
            @Override
            public void onExito(List<Negocio> dato) {
                cargando.setValue(false);
                negocios.setValue(dato == null ? Collections.emptyList() : dato);
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    /** Carga todas las publicaciones para verificación de veracidad. */
    public void cargarPublicaciones() {
        iniciarCarga();
        repositorio.listarPublicaciones(new Callback<List<ResultadoBusqueda>>() {
            @Override
            public void onExito(List<ResultadoBusqueda> dato) {
                cargando.setValue(false);
                publicaciones.setValue(dato == null ? Collections.emptyList() : dato);
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    /** Carga todos los usuarios registrados. */
    public void cargarUsuarios() {
        iniciarCarga();
        repositorio.listarUsuarios(new Callback<List<Usuario>>() {
            @Override
            public void onExito(List<Usuario> dato) {
                cargando.setValue(false);
                usuarios.setValue(dato == null ? Collections.emptyList() : dato);
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    /** Carga todos los reportes enviados por compradores. */
    public void cargarReportes() {
        iniciarCarga();
        repositorio.listarReportes(new Callback<List<Reporte>>() {
            @Override
            public void onExito(List<Reporte> dato) {
                cargando.setValue(false);
                reportes.setValue(dato == null ? Collections.emptyList() : dato);
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    /** Aprueba, suspende o deja en revisión un negocio y recarga la lista. */
    public void cambiarEstadoNegocio(String idNegocio, String nuevoEstado) {
        iniciarCarga();
        repositorio.cambiarEstadoNegocio(idNegocio, nuevoEstado, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                aviso.setValue("Negocio actualizado a " + nuevoEstado);
                cargarNegocios();
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    /** Actualiza verificación de veracidad o estado de una publicación. */
    public void actualizarPublicacion(String idPublicacion, boolean verificado,
                                      String nuevoEstado) {
        iniciarCarga();
        repositorio.actualizarPublicacion(idPublicacion, verificado, nuevoEstado,
                new Callback<Void>() {
                    @Override
                    public void onExito(Void dato) {
                        aviso.setValue("Publicación actualizada");
                        cargarPublicaciones();
                    }

                    @Override
                    public void onError(String mensaje) {
                        fallar(mensaje);
                    }
                });
    }

    /** Actualiza el rol y estado de un usuario. */
    public void actualizarUsuario(String idUsuario, String nuevoRol, String nuevoEstado) {
        iniciarCarga();
        repositorio.actualizarUsuario(idUsuario, nuevoRol, nuevoEstado, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                aviso.setValue("Usuario actualizado a " + nuevoRol + " (" + nuevoEstado + ")");
                cargarUsuarios();
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    /** Cambia el estado de un reporte de veracidad. */
    public void cambiarEstadoReporte(String idReporte, String nuevoEstado) {
        iniciarCarga();
        repositorio.cambiarEstadoReporte(idReporte, nuevoEstado, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                aviso.setValue("Reporte marcado como " + nuevoEstado);
                cargarReportes();
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    /** Carga métricas e información consolidada para informes PDF del administrador. */
    public void cargarResumen() {
        iniciarCarga();
        repositorio.obtenerResumenAdmin(new Callback<ResumenAdmin>() {
            @Override
            public void onExito(ResumenAdmin dato) {
                cargando.setValue(false);
                resumen.setValue(dato);
            }

            @Override
            public void onError(String mensaje) {
                fallar(mensaje);
            }
        });
    }

    private void iniciarCarga() {
        cargando.setValue(true);
        error.setValue(null);
    }

    private void fallar(String mensaje) {
        cargando.setValue(false);
        error.setValue(mensaje);
    }
}
