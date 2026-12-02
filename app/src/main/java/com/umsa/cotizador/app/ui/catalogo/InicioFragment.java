package com.umsa.cotizador.app.ui.catalogo;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Categoria;
import com.umsa.cotizador.app.data.model.FiltroBusqueda;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.ui.admin.AdministracionActivity;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.viewmodel.BusquedaViewModel;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModel;
import com.umsa.cotizador.app.viewmodel.UsuarioViewModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Portada principal de Uyustus Cotizador: acceso libre, categorías rápidas,
 * productos en vivo desde Supabase, estado de sesión Auth0 y acceso por rol.
 */
public final class InicioFragment extends Fragment
        implements ResultadoBusquedaAdapter.OnResultadoClickListener {
    private BusquedaViewModel busquedaViewModel;
    private ListaDeseosViewModel deseosViewModel;
    private UsuarioViewModel usuarioViewModel;
    private EditText campoBuscar;
    private TextView tvAccesoLibreSub;
    private TextView tvSesionTitulo;
    private TextView tvSesionDetalle;
    private MaterialButton btnSesionAccion;
    private ChipGroup grupoCategorias;
    private View contenedorRoles;
    private ProgressBar progresoProductos;
    private TextView tvSinProductos;
    private ResultadoBusquedaAdapter adapterProductos;
    private String navegacionPendiente;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_inicio, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        BusquedaActivity actividad = (BusquedaActivity) requireActivity();
        busquedaViewModel = actividad.getViewModel();
        deseosViewModel = actividad.getListaDeseosViewModel();
        usuarioViewModel = actividad.getUsuarioViewModel();

        campoBuscar = vista.findViewById(R.id.etInicioBuscar);
        tvAccesoLibreSub = vista.findViewById(R.id.tvInicioAccesoLibreSub);
        tvSesionTitulo = vista.findViewById(R.id.tvInicioSesionTitulo);
        tvSesionDetalle = vista.findViewById(R.id.tvInicioSesionDetalle);
        btnSesionAccion = vista.findViewById(R.id.btnInicioSesionAccion);
        grupoCategorias = vista.findViewById(R.id.cgInicioCategorias);
        contenedorRoles = vista.findViewById(R.id.contenedorRolesInicio);
        progresoProductos = vista.findViewById(R.id.pbInicioProductos);
        tvSinProductos = vista.findViewById(R.id.tvInicioSinProductos);
        RecyclerView rvProductos = vista.findViewById(R.id.rvInicioProductos);
        rvProductos.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapterProductos = new ResultadoBusquedaAdapter(new ArrayList<>(), this);
        rvProductos.setAdapter(adapterProductos);

        vista.findViewById(R.id.btnInicioExplorar).setOnClickListener(v -> irABusqueda(""));
        campoBuscar.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                irABusqueda("");
                return true;
            }
            return false;
        });

        btnSesionAccion.setOnClickListener(v -> manejarBotonSesion());
        vista.findViewById(R.id.btnInicioVendedor).setOnClickListener(v -> abrirVendedor());
        vista.findViewById(R.id.btnInicioAdmin).setOnClickListener(v -> abrirAdmin());

        busquedaViewModel.getCategorias().observe(getViewLifecycleOwner(),
                datos -> poblarCategorias(datos));
        busquedaViewModel.getCargando().observe(getViewLifecycleOwner(), activo -> {
            boolean cargando = Boolean.TRUE.equals(activo);
            progresoProductos.setVisibility(cargando ? View.VISIBLE : View.GONE);
            tvSinProductos.setVisibility(
                    !cargando && adapterProductos.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        });
        busquedaViewModel.getResultados().observe(getViewLifecycleOwner(), datos -> {
            adapterProductos.submit(datos);
            boolean cargando = Boolean.TRUE.equals(busquedaViewModel.getCargando().getValue());
            tvSinProductos.setVisibility(
                    !cargando && adapterProductos.getItemCount() == 0 ? View.VISIBLE : View.GONE);
        });
        usuarioViewModel.getUsuario().observe(getViewLifecycleOwner(), u -> {
            actualizarEstadoSesion(u);
            if (u != null && Rol.VENDEDOR.equals(navegacionPendiente)
                    && Rol.VENDEDOR.equals(u.getRol())) {
                navegacionPendiente = null;
                startActivity(new Intent(requireContext(), NegociosActivity.class));
            }
        });

        busquedaViewModel.cargarCategorias();
        cargarCatalogoInicial();
        actualizarEstadoSesion(usuarioViewModel.getUsuario().getValue());
        actualizarTarjetaAccesoLibre();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (busquedaViewModel != null) {
            busquedaViewModel.cargarCategorias();
            cargarCatalogoInicial();
        }
        if (usuarioViewModel != null) {
            if (usuarioViewModel.haySesion()) {
                usuarioViewModel.restaurarSesion();
            } else {
                actualizarEstadoSesion(null);
            }
            actualizarTarjetaAccesoLibre();
        }
    }

    private void cargarCatalogoInicial() {
        busquedaViewModel.buscar("", null, null, null, FiltroBusqueda.ORDEN_PRECIO_ASC);
    }

    private void irABusqueda(String idCategoria) {
        Bundle args = new Bundle();
        String texto = campoBuscar.getText() == null ? "" : campoBuscar.getText().toString().trim();
        args.putString(BusquedaFragment.ARG_CONSULTA, texto);
        args.putString(BusquedaFragment.ARG_CATEGORIA_ID, idCategoria);
        Navigation.findNavController(requireView())
                .navigate(R.id.action_inicio_to_busqueda, args);
    }

    private void poblarCategorias(@Nullable List<Categoria> categorias) {
        grupoCategorias.removeAllViews();
        if (categorias == null) {
            return;
        }
        int bgColor = ContextCompat.getColor(requireContext(), R.color.uyustus_chip_bg);
        int textColor = ContextCompat.getColor(requireContext(), R.color.uyustus_dark);
        for (Categoria cat : categorias) {
            Chip chip = new Chip(requireContext());
            chip.setText(cat.getNombre());
            chip.setChipBackgroundColor(ColorStateList.valueOf(bgColor));
            chip.setTextColor(textColor);
            chip.setChipStrokeWidth(0f);
            chip.setClickable(true);
            chip.setCheckable(false);
            chip.setOnClickListener(v -> irABusqueda(cat.getId()));
            grupoCategorias.addView(chip);
        }
    }

    private void actualizarTarjetaAccesoLibre() {
        if (deseosViewModel.esUsuarioAutenticado()) {
            tvAccesoLibreSub.setText(R.string.deseos_sesion_activa);
        } else {
            tvAccesoLibreSub.setText(getString(R.string.inicio_libre_subtitulo,
                    deseosViewModel.getCotizacionesAnonimas()));
        }
    }

    private void actualizarEstadoSesion(@Nullable Usuario usuario) {
        boolean haySesion = usuario != null || usuarioViewModel.haySesion();
        if (haySesion) {
            String rol = usuario != null ? usuario.getRol() : Rol.COMPRADOR;
            tvSesionTitulo.setText(R.string.inicio_sesion_activa);
            tvSesionDetalle.setText(getString(R.string.inicio_sesion_rol, rol));
            btnSesionAccion.setText(R.string.inicio_cerrar_sesion);
            if (contenedorRoles != null) {
                contenedorRoles.setVisibility(View.GONE);
            }
        } else {
            tvSesionTitulo.setText(R.string.inicio_sin_sesion_titulo);
            tvSesionDetalle.setText(R.string.inicio_sin_sesion_sub);
            btnSesionAccion.setText(R.string.busqueda_iniciar_sesion);
            if (contenedorRoles != null) {
                contenedorRoles.setVisibility(View.VISIBLE);
            }
        }
        actualizarTarjetaAccesoLibre();
    }

    private void manejarBotonSesion() {
        if (usuarioViewModel.haySesion()) {
            usuarioViewModel.cerrarSesion(requireActivity(), () -> actualizarEstadoSesion(null));
            return;
        }
        Intent intent = new Intent(requireContext(), AuthActivity.class);
        intent.putExtra(AuthActivity.EXTRA_ROL_SOLICITADO, Rol.COMPRADOR);
        intent.putExtra(AuthActivity.EXTRA_RETORNO, true);
        startActivity(intent);
    }

    private void abrirVendedor() {
        if (!usuarioViewModel.haySesion()) {
            Intent intent = new Intent(requireContext(), AuthActivity.class);
            intent.putExtra(AuthActivity.EXTRA_ROL_SOLICITADO, Rol.VENDEDOR);
            startActivity(intent);
            return;
        }
        Usuario actual = usuarioViewModel.getUsuario().getValue();
        if (actual != null && Rol.VENDEDOR.equals(actual.getRol())) {
            startActivity(new Intent(requireContext(), NegociosActivity.class));
            return;
        }
        if (actual != null && Rol.ADMINISTRADOR.equals(actual.getRol())) {
            startActivity(new Intent(requireContext(), AdministracionActivity.class));
            return;
        }
        navegacionPendiente = Rol.VENDEDOR;
        usuarioViewModel.seleccionarRolDirecto(Rol.VENDEDOR);
    }

    private void abrirAdmin() {
        if (!usuarioViewModel.haySesion()) {
            Intent intent = new Intent(requireContext(), AuthActivity.class);
            intent.putExtra(AuthActivity.EXTRA_ROL_SOLICITADO, Rol.ADMINISTRADOR);
            startActivity(intent);
            return;
        }
        Usuario actual = usuarioViewModel.getUsuario().getValue();
        if (actual != null && Rol.ADMINISTRADOR.equals(actual.getRol())) {
            startActivity(new Intent(requireContext(), AdministracionActivity.class));
            return;
        }
        Toast.makeText(requireContext(), R.string.inicio_requiere_admin, Toast.LENGTH_LONG).show();
    }

    @Override
    public void onDetalle(ResultadoBusqueda resultado) {
        ((BusquedaActivity) requireActivity()).abrirDetalleProducto(
                requireView(), R.id.action_inicio_to_detalle, resultado);
    }

    @Override
    public void onComparar(ResultadoBusqueda resultado) {
        ((BusquedaActivity) requireActivity()).abrirComparacionProducto(
                requireView(), R.id.action_inicio_to_comparacion, resultado);
    }

    @Override
    public void onVerMapa(ResultadoBusqueda resultado) {
        ((BusquedaActivity) requireActivity()).abrirMapaProducto(resultado);
    }

    @Override
    public void onAgregarDeseo(ResultadoBusqueda resultado) {
        deseosViewModel.agregar(resultado.getPublicacion());
    }
}
