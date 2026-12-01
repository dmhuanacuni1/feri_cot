package com.umsa.cotizador.app.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModel;

/** Muestra el perfil sincronizado y enruta según el rol efectivo (R04–R06). */
public final class PerfilFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_perfil, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        AuthActivity actividad = (AuthActivity) requireActivity();
        UsuarioViewModel viewModel = actividad.getViewModel();

        TextView correo = vista.findViewById(R.id.tvCorreo);
        TextView rol = vista.findViewById(R.id.tvRol);
        TextView estado = vista.findViewById(R.id.tvEstado);
        TextView id = vista.findViewById(R.id.tvId);
        MaterialButton continuar = vista.findViewById(R.id.btnContinuar);
        MaterialButton cerrar = vista.findViewById(R.id.btnCerrarSesion);

        viewModel.getUsuario().observe(getViewLifecycleOwner(), usuario -> {
            if (usuario == null) {
                return;
            }
            correo.setText(usuario.getCorreo() == null ? "-" : usuario.getCorreo());
            rol.setText(usuario.getRol());
            estado.setText(usuario.getEstado());
            id.setText(usuario.getId());
        });

        continuar.setOnClickListener(v -> {
            Usuario usuario = viewModel.getUsuario().getValue();
            if (usuario == null) {
                actividad.continuarAnonimo();
            } else {
                actividad.abrirSegunRol(usuario);
            }
        });

        cerrar.setOnClickListener(v -> viewModel.cerrarSesion(actividad,
                () -> Navigation.findNavController(vista).navigate(R.id.action_perfil_to_login)));
    }
}
