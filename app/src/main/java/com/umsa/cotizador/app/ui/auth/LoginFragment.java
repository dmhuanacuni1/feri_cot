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
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModel;

/** Pantalla de acceso directo como Comprador o Vendedor con Auth0 PKCE (R01–R03). */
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

        MaterialButton botonComprador = vista.findViewById(R.id.btnAuth0);
        MaterialButton botonVendedor = vista.findViewById(R.id.btnAuth0Vendedor);
        MaterialButton botonAnonimo = vista.findViewById(R.id.btnAnonimo);
        ProgressBar progreso = vista.findViewById(R.id.progressAuth);
        TextView aviso = vista.findViewById(R.id.tvAviso);

        boolean disponible = viewModel.proveedorDisponible();
        botonComprador.setEnabled(disponible);
        botonVendedor.setEnabled(disponible);
        if (!disponible) {
            aviso.setText(R.string.auth_error_config);
        }

        String rolPrefijado = actividad.getIntent()
                .getStringExtra(AuthActivity.EXTRA_ROL_SOLICITADO);
        if (Rol.VENDEDOR.equals(rolPrefijado)) {
            botonComprador.setVisibility(View.GONE);
        } else if (Rol.COMPRADOR.equals(rolPrefijado)) {
            botonVendedor.setVisibility(View.GONE);
        }

        botonComprador.setOnClickListener(v -> viewModel.iniciarSesion(actividad, Rol.COMPRADOR));
        botonVendedor.setOnClickListener(v -> viewModel.iniciarSesion(actividad, Rol.VENDEDOR));
        botonAnonimo.setOnClickListener(v -> actividad.continuarAnonimo());

        viewModel.getCargando().observe(getViewLifecycleOwner(), cargando -> {
            boolean activo = Boolean.TRUE.equals(cargando);
            progreso.setVisibility(activo ? View.VISIBLE : View.GONE);
            botonComprador.setEnabled(disponible && !activo);
            botonVendedor.setEnabled(disponible && !activo);
        });
        viewModel.getError().observe(getViewLifecycleOwner(), mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                aviso.setText(mensaje);
            }
        });
    }
}
