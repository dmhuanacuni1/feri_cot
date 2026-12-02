package com.umsa.cotizador.app.data.repository;

import android.app.Activity;

import androidx.annotation.Nullable;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.remote.AutenticacionDataSource;
import com.umsa.cotizador.app.data.remote.UsuarioDataSource;
import com.umsa.cotizador.app.utils.Validaciones;

import java.util.concurrent.ExecutorService;

/**
 * Repositorio de usuarios con inyección por constructor.
 * La autenticación y la consulta a Supabase suceden fuera del hilo principal;
 * los callbacks se entregan al hilo de la interfaz mediante MainDispatcher.
 */
public final class UsuarioRepositoryImpl implements UsuarioRepository {
    private final AutenticacionDataSource autenticacion;
    private final UsuarioDataSource usuariosRemoto;
    private final SesionStore sesion;
    private final ExecutorService executor;
    private final MainDispatcher dispatcher;

    /** Crea el repositorio con todas sus dependencias inyectadas. */
    public UsuarioRepositoryImpl(AutenticacionDataSource autenticacion,
                                 UsuarioDataSource usuariosRemoto,
                                 SesionStore sesion,
                                 ExecutorService executor,
                                 MainDispatcher dispatcher) {
        this.autenticacion = autenticacion;
        this.usuariosRemoto = usuariosRemoto;
        this.sesion = sesion;
        this.executor = executor;
        this.dispatcher = dispatcher;
    }

    @Override
    public void iniciarSesion(Activity actividad, Callback<Usuario> callback) {
        iniciarSesion(actividad, null, callback);
    }

    @Override
    public void iniciarSesion(Activity actividad, @Nullable String rolSolicitado,
                              Callback<Usuario> callback) {
        autenticacion.iniciarSesion(actividad, new Callback<CredencialesAuth0>() {
            @Override
            public void onExito(CredencialesAuth0 credenciales) {
                CredencialesAuth0 conRol = aplicarRolEnCredenciales(credenciales, rolSolicitado);
                sesion.guardar(conRol);
                sincronizar(conRol, rolSolicitado, callback);
            }

            @Override
            public void onError(String mensaje) {
                dispatcher.ejecutar(() -> callback.onError(mensaje));
            }
        });
    }

    @Override
    public void restaurarSesion(Callback<Usuario> callback) {
        if (!sesion.haySesion()) {
            dispatcher.ejecutar(() -> callback.onError("No hay sesión iniciada."));
            return;
        }
        sincronizar(sesion.credenciales(), null, callback);
    }

    @Override
    public void seleccionarRolDirecto(String rolSolicitado, Callback<Usuario> callback) {
        if (!sesion.haySesion()) {
            dispatcher.ejecutar(() -> callback.onError("No hay sesión iniciada."));
            return;
        }
        if (!Rol.COMPRADOR.equals(rolSolicitado) && !Rol.VENDEDOR.equals(rolSolicitado)) {
            dispatcher.ejecutar(() -> callback.onError("Rol directo no permitido."));
            return;
        }
        String idPrevio = sesion.idUsuario();
        CredencialesAuth0 conRol = aplicarRolEnCredenciales(sesion.credenciales(), rolSolicitado);
        sesion.guardar(conRol);
        if (Validaciones.noVacio(idPrevio)) {
            sesion.actualizarPerfil(idPrevio, rolSolicitado);
        }
        sincronizar(conRol, rolSolicitado, callback);
    }

    @Override
    public void actualizarCorreo(String correo, Callback<Usuario> callback) {
        if (!sesion.haySesion() || !Validaciones.noVacio(sesion.idUsuario())) {
            dispatcher.ejecutar(() -> callback.onError("Sincroniza tu sesión primero."));
            return;
        }
        String limpio = correo == null ? "" : correo.trim();
        if (!Validaciones.correoValido(limpio)) {
            dispatcher.ejecutar(() -> callback.onError("Ingresa un correo electrónico válido."));
            return;
        }
        String idUsuario = sesion.idUsuario();
        CredencialesAuth0 actuales = sesion.credenciales();
        executor.execute(() -> usuariosRemoto.actualizarCorreo(idUsuario, limpio,
                new Callback<Void>() {
                    @Override
                    public void onExito(Void dato) {
                        CredencialesAuth0 nuevas = new CredencialesAuth0(
                                actuales.getSub(), limpio, actuales.getRolClaim(),
                                actuales.getIdToken());
                        sesion.guardar(nuevas);
                        sesion.actualizarPerfil(idUsuario, actuales.getRolClaim());
                        Usuario actualizado = new Usuario(
                                idUsuario, actuales.getSub(), limpio,
                                actuales.getRolClaim(), "Activo");
                        dispatcher.ejecutar(() -> callback.onExito(actualizado));
                    }

                    @Override
                    public void onError(String mensaje) {
                        dispatcher.ejecutar(() -> callback.onError(mensaje));
                    }
                }));
    }

    @Override
    public void cerrarSesion(Activity actividad, Runnable alTerminar) {
        autenticacion.cerrarSesion(actividad, () -> {
            sesion.cerrar();
            dispatcher.ejecutar(alTerminar);
        });
    }

    @Override
    public boolean proveedorDisponible() {
        return autenticacion.estaDisponible();
    }

    @Override
    public boolean haySesion() {
        return sesion.haySesion();
    }

    @Override
    public String rolActual() {
        return sesion.credenciales().getRolClaim();
    }

    private CredencialesAuth0 aplicarRolEnCredenciales(CredencialesAuth0 base,
                                                        @Nullable String rolSolicitado) {
        if (!Rol.COMPRADOR.equals(rolSolicitado) && !Rol.VENDEDOR.equals(rolSolicitado)) {
            return base;
        }
        return new CredencialesAuth0(base.getSub(), base.getCorreo(),
                rolSolicitado, base.getIdToken());
    }

    private void sincronizar(CredencialesAuth0 credenciales, @Nullable String rolSolicitado,
                             Callback<Usuario> callback) {
        Callback<Usuario> puente = new Callback<Usuario>() {
            @Override
            public void onExito(Usuario usuario) {
                sesion.actualizarPerfil(usuario.getId(), usuario.getRol());
                dispatcher.ejecutar(() -> callback.onExito(usuario));
            }

            @Override
            public void onError(String mensaje) {
                dispatcher.ejecutar(() -> callback.onError(mensaje));
            }
        };
        if (rolSolicitado == null) {
            executor.execute(() -> usuariosRemoto.sincronizar(credenciales, puente));
        } else {
            executor.execute(() -> usuariosRemoto.sincronizar(credenciales, rolSolicitado, puente));
        }
    }
}
