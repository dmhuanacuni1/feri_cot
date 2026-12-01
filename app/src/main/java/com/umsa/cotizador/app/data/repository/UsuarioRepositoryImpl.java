package com.umsa.cotizador.app.data.repository;

import android.app.Activity;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.remote.AutenticacionDataSource;
import com.umsa.cotizador.app.data.remote.UsuarioDataSource;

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
        autenticacion.iniciarSesion(actividad, new Callback<CredencialesAuth0>() {
            @Override
            public void onExito(CredencialesAuth0 credenciales) {
                sesion.guardar(credenciales);
                sincronizar(credenciales, callback);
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
        sincronizar(sesion.credenciales(), callback);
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

    /** Ejecuta el upsert en segundo plano y actualiza la sesión con el rol de la base. */
    private void sincronizar(CredencialesAuth0 credenciales, Callback<Usuario> callback) {
        executor.execute(() -> usuariosRemoto.sincronizar(credenciales, new Callback<Usuario>() {
            @Override
            public void onExito(Usuario usuario) {
                sesion.actualizarPerfil(usuario.getId(), usuario.getRol());
                dispatcher.ejecutar(() -> callback.onExito(usuario));
            }

            @Override
            public void onError(String mensaje) {
                dispatcher.ejecutar(() -> callback.onError(mensaje));
            }
        }));
    }
}
