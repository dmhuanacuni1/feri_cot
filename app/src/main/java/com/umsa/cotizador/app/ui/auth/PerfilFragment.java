package com.umsa.cotizador.app.ui.auth;

import android.content.Intent;
import android.os.Bundle;
import android.text.InputType;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.ui.lista_deseos.ListaDeseosActivity;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModel;

/**
 * Muestra y gestiona el perfil sincronizado del usuario (edición de correo,
 * activación de rol Vendedor, accesos rápidos y enrutamiento por rol) (R04–R06, Módulo 09).
 */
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
        MaterialButton activarVendedor = vista.findViewById(R.id.btnActivarVendedor);
        MaterialButton editarCorreo = vista.findViewById(R.id.btnEditarCorreo);
        MaterialButton explorarCatalogo = vista.findViewById(R.id.btnExplorarCatalogo);
        MaterialButton listaDeseos = vista.findViewById(R.id.btnPerfilListaDeseos);
        MaterialButton cerrar = vista.findViewById(R.id.btnCerrarSesion);

        viewModel.getUsuario().observe(getViewLifecycleOwner(), usuario -> {
            if (usuario == null) {
                return;
            }
            correo.setText(usuario.getCorreo() == null ? "-" : usuario.getCorreo());
            rol.setText(usuario.getRol());
            estado.setText(usuario.getEstado());
            id.setText(usuario.getId());
            activarVendedor.setVisibility(
                    Rol.COMPRADOR.equals(usuario.getRol()) ? View.VISIBLE : View.GONE);
            explorarCatalogo.setVisibility(
                    Rol.COMPRADOR.equals(usuario.getRol()) ? View.GONE : View.VISIBLE);
        });

        continuar.setOnClickListener(v -> {
            Usuario usuario = viewModel.getUsuario().getValue();
            if (usuario == null) {
                actividad.continuarAnonimo();
            } else {
                actividad.abrirSegunRol(usuario);
            }
        });

        activarVendedor.setOnClickListener(v -> confirmarActivarVendedor(viewModel));
        editarCorreo.setOnClickListener(v -> abrirDialogoEditarCorreo(viewModel));
        explorarCatalogo.setOnClickListener(v -> actividad.continuarAnonimo());
        listaDeseos.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ListaDeseosActivity.class)));

        cerrar.setOnClickListener(v -> viewModel.cerrarSesion(actividad,
                () -> Navigation.findNavController(vista).navigate(R.id.action_perfil_to_login)));
    }

    private void confirmarActivarVendedor(UsuarioViewModel viewModel) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.perfil_activar_vendedor_titulo)
                .setMessage(R.string.perfil_activar_vendedor_mensaje)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.perfil_activar_confirmar,
                        (d, w) -> viewModel.activarVendedor())
                .show();
    }

    private void abrirDialogoEditarCorreo(UsuarioViewModel viewModel) {
        Usuario actual = viewModel.getUsuario().getValue();
        EditText entrada = new EditText(requireContext());
        entrada.setInputType(InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        entrada.setHint(R.string.perfil_editar_correo_hint);
        if (actual != null && actual.getCorreo() != null) {
            entrada.setText(actual.getCorreo());
        }
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.perfil_editar_correo_titulo)
                .setView(entrada)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.perfil_guardar,
                        (d, w) -> viewModel.actualizarCorreo(entrada.getText().toString()))
                .show();
    }
}
