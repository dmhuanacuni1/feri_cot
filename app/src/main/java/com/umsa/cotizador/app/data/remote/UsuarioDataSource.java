package com.umsa.cotizador.app.data.remote;

import androidx.annotation.Nullable;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.model.CredencialesAuth0;
import com.umsa.cotizador.app.data.model.Usuario;

/** Acceso remoto a public.usuarios para sincronizar y gestionar el perfil del usuario. */
public interface UsuarioDataSource {
    /** Hace upsert por auth0_sub y devuelve el rol efectivo guardado en la base. */
    void sincronizar(CredencialesAuth0 credenciales, Callback<Usuario> callback);

    /** Hace upsert asignando un rol inicial/directo (Comprador o Vendedor) si fue solicitado. */
    void sincronizar(CredencialesAuth0 credenciales, @Nullable String rolSolicitado,
                     Callback<Usuario> callback);

    /** Actualiza el correo de contacto del usuario autenticado. */
    void actualizarCorreo(String idUsuario, String correo, Callback<Void> callback);
}
