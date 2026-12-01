package com.umsa.cotizador.app.ui.admin;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.data.model.Publicacion;
import com.umsa.cotizador.app.data.model.Reporte;
import com.umsa.cotizador.app.data.model.ResultadoBusqueda;
import com.umsa.cotizador.app.data.model.Rol;
import com.umsa.cotizador.app.data.model.Usuario;
import com.umsa.cotizador.app.ui.admin.AdminItemAdapter.FilaAdmin;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.util.Formato;
import com.umsa.cotizador.app.viewmodel.AdminViewModel;

import java.util.ArrayList;
import java.util.List;

/** Panel principal de moderación de negocios, publicaciones, usuarios y reportes (R34–R36). */
public final class AdminPanelFragment extends Fragment {
    private static final int TAB_NEGOCIOS = 0;
    private static final int TAB_PUBLICACIONES = 1;
    private static final int TAB_USUARIOS = 2;
    private static final int TAB_REPORTES = 3;
    private static final String ESTADO_USUARIO_ACTIVO = "Activo";
    private static final String ESTADO_USUARIO_SUSPENDIDO = "Suspendido";

    private AdminViewModel viewModel;
    private AdminItemAdapter adapter;
    private ProgressBar progreso;
    private TextView textoVacio;
    private int tabActual = TAB_NEGOCIOS;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_panel, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        viewModel = ((AdministracionActivity) requireActivity()).getViewModel();
        if (!viewModel.esAdministrador()) {
            Toast.makeText(requireContext(), R.string.admin_acceso_restringido,
                    Toast.LENGTH_LONG).show();
            requireActivity().finish();
            return;
        }

        progreso = vista.findViewById(R.id.pbAdmin);
        textoVacio = vista.findViewById(R.id.tvVacioAdmin);
        RecyclerView lista = vista.findViewById(R.id.rvAdminItems);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new AdminItemAdapter();
        lista.setAdapter(adapter);

        vista.findViewById(R.id.btnResumenPdfAdmin).setOnClickListener(v ->
                Navigation.findNavController(vista)
                        .navigate(R.id.action_adminPanel_to_adminResumen));
        vista.findViewById(R.id.btnCuentaAdmin).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AuthActivity.class)));

        configurarTabs(vista.findViewById(R.id.tabAdminSecciones));
        observarDatos();
        viewModel.cargarNegocios();
    }

    private void configurarTabs(TabLayout tabs) {
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                tabActual = tab.getPosition();
                recargarSeccionActual();
            }

            @Override
            public void onTabUnselected(TabLayout.Tab tab) {
                renderizarSeccionActual();
            }

            @Override
            public void onTabReselected(TabLayout.Tab tab) {
                recargarSeccionActual();
            }
        });
    }

    private void observarDatos() {
        viewModel.getCargando().observe(getViewLifecycleOwner(), activo -> {
            boolean cargando = Boolean.TRUE.equals(activo);
            progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
            actualizarVacio(adapter.getItemCount() == 0 && !cargando);
        });
        viewModel.getNegocios().observe(getViewLifecycleOwner(), datos -> {
            if (tabActual == TAB_NEGOCIOS) {
                mostrarFilas(mapearNegocios(datos));
            }
        });
        viewModel.getPublicaciones().observe(getViewLifecycleOwner(), datos -> {
            if (tabActual == TAB_PUBLICACIONES) {
                mostrarFilas(mapearPublicaciones(datos));
            }
        });
        viewModel.getUsuarios().observe(getViewLifecycleOwner(), datos -> {
            if (tabActual == TAB_USUARIOS) {
                mostrarFilas(mapearUsuarios(datos));
            }
        });
        viewModel.getReportes().observe(getViewLifecycleOwner(), datos -> {
            if (tabActual == TAB_REPORTES) {
                mostrarFilas(mapearReportes(datos));
            }
        });
    }

    private void recargarSeccionActual() {
        renderizarSeccionActual();
        if (tabActual == TAB_NEGOCIOS) {
            viewModel.cargarNegocios();
        } else if (tabActual == TAB_PUBLICACIONES) {
            viewModel.cargarPublicaciones();
        } else if (tabActual == TAB_USUARIOS) {
            viewModel.cargarUsuarios();
        } else {
            viewModel.cargarReportes();
        }
    }

    private void renderizarSeccionActual() {
        if (tabActual == TAB_NEGOCIOS) {
            mostrarFilas(mapearNegocios(viewModel.getNegocios().getValue()));
        } else if (tabActual == TAB_PUBLICACIONES) {
            mostrarFilas(mapearPublicaciones(viewModel.getPublicaciones().getValue()));
        } else if (tabActual == TAB_USUARIOS) {
            mostrarFilas(mapearUsuarios(viewModel.getUsuarios().getValue()));
        } else {
            mostrarFilas(mapearReportes(viewModel.getReportes().getValue()));
        }
    }

    private void mostrarFilas(List<FilaAdmin> filas) {
        adapter.submit(filas);
        boolean cargando = Boolean.TRUE.equals(viewModel.getCargando().getValue());
        actualizarVacio(filas.isEmpty() && !cargando);
    }

    private void actualizarVacio(boolean mostrar) {
        textoVacio.setVisibility(mostrar ? View.VISIBLE : View.GONE);
    }

    private List<FilaAdmin> mapearNegocios(@Nullable List<Negocio> lista) {
        List<FilaAdmin> filas = new ArrayList<>();
        if (lista == null) {
            return filas;
        }
        for (Negocio n : lista) {
            String dir = n.getDireccion() == null || n.getDireccion().isEmpty()
                    ? "-" : n.getDireccion();
            String desc = n.getDescripcion() == null || n.getDescripcion().isEmpty()
                    ? "-" : n.getDescripcion();
            String accion1 = Negocio.ESTADO_ACTIVO.equals(n.getEstado())
                    ? null : getString(R.string.admin_accion_aprobar);
            Runnable r1 = accion1 == null ? null : () ->
                    viewModel.cambiarEstadoNegocio(n.getId(), Negocio.ESTADO_ACTIVO);
            String accion2 = Negocio.ESTADO_SUSPENDIDO.equals(n.getEstado())
                    ? null : getString(R.string.admin_accion_suspender);
            Runnable r2 = accion2 == null ? null : () ->
                    viewModel.cambiarEstadoNegocio(n.getId(), Negocio.ESTADO_SUSPENDIDO);
            filas.add(new FilaAdmin(
                    n.getNombre(),
                    getString(R.string.admin_detalle_negocio, dir, desc),
                    n.getEstado(),
                    accion1, r1,
                    accion2, r2));
        }
        return filas;
    }

    private List<FilaAdmin> mapearPublicaciones(@Nullable List<ResultadoBusqueda> lista) {
        List<FilaAdmin> filas = new ArrayList<>();
        if (lista == null) {
            return filas;
        }
        for (ResultadoBusqueda item : lista) {
            Publicacion pub = item.getPublicacion();
            String verifTexto = pub.isVerificado()
                    ? getString(R.string.admin_verificado_si)
                    : getString(R.string.admin_verificado_no);
            String estadoTexto = pub.getEstado() + " · " + verifTexto;
            String accionVerif = pub.isVerificado()
                    ? getString(R.string.admin_accion_quitar_verif)
                    : getString(R.string.admin_accion_verificar);
            boolean suspendida = Publicacion.ESTADO_SUSPENDIDA.equals(pub.getEstado());
            String accionEstado = suspendida
                    ? getString(R.string.admin_accion_activar)
                    : getString(R.string.admin_accion_suspender);
            String siguienteEstado = suspendida
                    ? Publicacion.ESTADO_ACTIVA : Publicacion.ESTADO_SUSPENDIDA;
            filas.add(new FilaAdmin(
                    item.getNombreProducto(),
                    getString(R.string.admin_detalle_publicacion,
                            item.getNombreNegocio(),
                            Formato.dinero(item.getPrecio().doubleValue()),
                            pub.getStock()),
                    estadoTexto,
                    accionVerif, () -> viewModel.actualizarPublicacion(
                            pub.getId(), !pub.isVerificado(), pub.getEstado()),
                    accionEstado, () -> viewModel.actualizarPublicacion(
                            pub.getId(), pub.isVerificado(), siguienteEstado)));
        }
        return filas;
    }

    private List<FilaAdmin> mapearUsuarios(@Nullable List<Usuario> lista) {
        List<FilaAdmin> filas = new ArrayList<>();
        if (lista == null) {
            return filas;
        }
        for (Usuario u : lista) {
            String titulo = u.getCorreo() == null || u.getCorreo().isEmpty()
                    ? u.getId() : u.getCorreo();
            boolean activo = ESTADO_USUARIO_ACTIVO.equals(u.getEstado());
            String accionEstado = activo
                    ? getString(R.string.admin_accion_suspender)
                    : getString(R.string.admin_accion_activar);
            String nuevoEstado = activo ? ESTADO_USUARIO_SUSPENDIDO : ESTADO_USUARIO_ACTIVO;
            filas.add(new FilaAdmin(
                    titulo,
                    getString(R.string.admin_detalle_usuario, u.getRol(), u.getId()),
                    u.getEstado(),
                    getString(R.string.admin_accion_cambiar_rol), () -> abrirSelectorRol(u, titulo),
                    accionEstado, () -> viewModel.actualizarUsuario(
                            u.getId(), u.getRol(), nuevoEstado)));
        }
        return filas;
    }

    private List<FilaAdmin> mapearReportes(@Nullable List<Reporte> lista) {
        List<FilaAdmin> filas = new ArrayList<>();
        if (lista == null) {
            return filas;
        }
        for (Reporte r : lista) {
            String titulo = r.getNombreNegocio().isEmpty() ? r.getId() : r.getNombreNegocio();
            String fecha = r.getCreadoEn() == null || r.getCreadoEn().isEmpty()
                    ? "-" : r.getCreadoEn();
            String accion1 = Reporte.ESTADO_REVISADO.equals(r.getEstado())
                    ? null : getString(R.string.admin_accion_revisado);
            Runnable r1 = accion1 == null ? null : () ->
                    viewModel.cambiarEstadoReporte(r.getId(), Reporte.ESTADO_REVISADO);
            String accion2 = Reporte.ESTADO_DESCARTADO.equals(r.getEstado())
                    ? null : getString(R.string.admin_accion_descartar);
            Runnable r2 = accion2 == null ? null : () ->
                    viewModel.cambiarEstadoReporte(r.getId(), Reporte.ESTADO_DESCARTADO);
            filas.add(new FilaAdmin(
                    titulo,
                    getString(R.string.admin_detalle_reporte, r.getMotivo(), fecha),
                    r.getEstado(),
                    accion1, r1,
                    accion2, r2));
        }
        return filas;
    }

    private void abrirSelectorRol(Usuario usuario, String etiqueta) {
        String[] roles = new String[]{Rol.COMPRADOR, Rol.VENDEDOR, Rol.ADMINISTRADOR};
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(getString(R.string.admin_dialog_rol_titulo, etiqueta))
                .setItems(roles, (dialog, cual) -> viewModel.actualizarUsuario(
                        usuario.getId(), roles[cual], usuario.getEstado()))
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
