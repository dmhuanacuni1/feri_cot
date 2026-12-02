package com.umsa.cotizador.app.viewmodel;

import android.app.Activity;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.repository.UsuarioRepository;

/** Expone el estado de la sesión, perfil y rol directo a la UI de autenticación (MVVM). */
public final class UsuarioViewModel extends ViewModel {
    private final UsuarioRepository repositorio;
    private final MutableLiveData<Usuario> usuario = new MutableLiveData<>();
    private final MutableLiveData<String> error = new MutableLiveData<>();
    private final MutableLiveData<String> aviso = new MutableLiveData<>();
    private final MutableLiveData<Boolean> cargando = new MutableLiveData<>(false);

    /** Inyecta el repositorio; la UI no conoce Auth0 ni Supabase. */
    public UsuarioViewModel(UsuarioRepository repositorio) {
        this.repositorio = repositorio;
    }

    /** Perfil sincronizado; null mientras no hay sesión válida. */
    public LiveData<Usuario> getUsuario() {
        return usuario;
    }

    /** Mensaje de error listo para mostrar en pantalla. */
    public LiveData<String> getError() {
        return error;
    }

    /** Mensaje de confirmación tras actualizar perfil o rol. */
    public LiveData<String> getAviso() {
        return aviso;
    }

    /** true mientras se espera a Auth0 o a Supabase. */
    public LiveData<Boolean> getCargando() {
        return cargando;
    }

    /** Inicia Universal Login y sincroniza el perfil. */
    public void iniciarSesion(Activity actividad) {
        iniciarSesion(actividad, null);
    }

    /** Inicia Universal Login asignando directamente el rol solicitado (Comprador o Vendedor). */
    public void iniciarSesion(Activity actividad, @Nullable String rolSolicitado) {
        cargando.setValue(true);
        error.setValue(null);
        Callback<Usuario> cb = new Callback<Usuario>() {
            @Override
            public void onExito(Usuario dato) {
                cargando.setValue(false);
                usuario.setValue(dato);
            }

            @Override
            public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        };
        if (rolSolicitado == null) {
            repositorio.iniciarSesion(actividad, cb);
        } else {
            repositorio.iniciarSesion(actividad, rolSolicitado, cb);
        }
    }

    /** Recupera la sesión guardada al abrir la app. */
    public void restaurarSesion() {
        if (!repositorio.haySesion()) {
            return;
        }
        cargando.setValue(true);
        repositorio.restaurarSesion(new Callback<Usuario>() {
            @Override
            public void onExito(Usuario dato) {
                cargando.setValue(false);
                usuario.setValue(dato);
            }

            @Override
            public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Cambia directamente la sesión activa al rol indicado (Comprador o Vendedor). */
    public void seleccionarRolDirecto(String rolSolicitado) {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.seleccionarRolDirecto(rolSolicitado, new Callback<Usuario>() {
            @Override
            public void onExito(Usuario dato) {
                cargando.setValue(false);
                usuario.setValue(dato);
            }

            @Override
            public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Actualiza el correo electrónico de contacto del usuario autenticado. */
    public void actualizarCorreo(String nuevoCorreo) {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.actualizarCorreo(nuevoCorreo, new Callback<Usuario>() {
            @Override
            public void onExito(Usuario dato) {
                cargando.setValue(false);
                usuario.setValue(dato);
                aviso.setValue("Correo de contacto actualizado");
            }

            @Override
            public void onError(String mensaje) {
                cargando.setValue(false);
                error.setValue(mensaje);
            }
        });
    }

    /** Cierra la sesión y notifica a la UI cuando terminó. */
    public void cerrarSesion(Activity actividad, Runnable alTerminar) {
        repositorio.cerrarSesion(actividad, () -> {
            usuario.setValue(null);
            alTerminar.run();
        });
    }

    /** true cuando Auth0 está configurado y se puede iniciar sesión. */
    public boolean proveedorDisponible() {
        return repositorio.proveedorDisponible();
    }

    /** true cuando el repositorio conserva una sesión local. */
    public boolean haySesion() {
        return repositorio.haySesion();
    }
}
