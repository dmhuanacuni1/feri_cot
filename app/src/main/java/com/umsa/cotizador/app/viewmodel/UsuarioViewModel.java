package com.umsa.cotizador.app.viewmodel;

import android.app.Activity;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.data.repository.UsuarioRepository;

/** Expone el estado de la sesión, perfil y rol a la UI de autenticación (MVVM). */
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

    /** Mensaje de confirmación tras actualizar perfil o activar rol de vendedor. */
    public LiveData<String> getAviso() {
        return aviso;
    }

    /** true mientras se espera a Auth0 o a Supabase. */
    public LiveData<Boolean> getCargando() {
        return cargando;
    }

    /** Inicia Universal Login y sincroniza el perfil. */
    public void iniciarSesion(Activity actividad) {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.iniciarSesion(actividad, new Callback<Usuario>() {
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

    /** Habilita el rol Vendedor para el comprador actual y actualiza el perfil visible. */
    public void activarVendedor() {
        cargando.setValue(true);
        error.setValue(null);
        repositorio.activarVendedor(new Callback<Usuario>() {
            @Override
            public void onExito(Usuario dato) {
                cargando.setValue(false);
                usuario.setValue(dato);
                aviso.setValue("Cuenta activada como Vendedor");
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
