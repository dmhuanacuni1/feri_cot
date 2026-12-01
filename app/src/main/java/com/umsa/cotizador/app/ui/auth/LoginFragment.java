package com.umsa.cotizador.app.ui.auth;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModel;

/** Pantalla de acceso con el botón de Auth0 y la opción de entrar sin sesión (R01–R03). */
public final class LoginFragment extends Fragment {
    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_login, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        AuthActivity actividad = (AuthActivity) requireActivity();
        UsuarioViewModel viewModel = actividad.getViewModel();

        MaterialButton botonAuth0 = vista.findViewById(R.id.btnAuth0);
        MaterialButton botonAnonimo = vista.findViewById(R.id.btnAnonimo);
        ProgressBar progreso = vista.findViewById(R.id.progressAuth);
        TextView aviso = vista.findViewById(R.id.tvAviso);

        boolean disponible = viewModel.proveedorDisponible();
        botonAuth0.setEnabled(disponible);
        if (!disponible) {
            aviso.setText(R.string.auth_error_config);
        }

        botonAuth0.setOnClickListener(v -> viewModel.iniciarSesion(actividad));
        botonAnonimo.setOnClickListener(v -> actividad.continuarAnonimo());

        viewModel.getCargando().observe(getViewLifecycleOwner(), cargando -> {
            progreso.setVisibility(Boolean.TRUE.equals(cargando) ? View.VISIBLE : View.GONE);
            botonAuth0.setEnabled(disponible && !Boolean.TRUE.equals(cargando));
        });
        viewModel.getError().observe(getViewLifecycleOwner(), mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                aviso.setText(mensaje);
            }
        });
    }
}
