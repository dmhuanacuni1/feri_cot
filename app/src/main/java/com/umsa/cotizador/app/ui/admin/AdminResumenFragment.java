package com.umsa.cotizador.app.ui.admin;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.ResumenAdmin;
import com.umsa.cotizador.app.utils.ReporteAdminPdfGenerator;
import com.umsa.cotizador.app.viewmodel.AdminViewModel;

import java.io.File;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pantalla de métricas operativas de la plataforma y exportación de informes PDF
 * del administrador (Módulo 10, R40–R44).
 */
public final class AdminResumenFragment extends Fragment {
    private AdminViewModel viewModel;
    private ProgressBar progreso;
    private TextView tvUsuarios;
    private TextView tvNegocios;
    private TextView tvPublicaciones;
    private TextView tvReportes;
    private RadioGroup grupoTipo;
    private MaterialButton btnExportar;
    private ExecutorService exportadorExecutor;
    private final Handler principal = new Handler(Looper.getMainLooper());

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_admin_resumen, container, false);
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

        exportadorExecutor = Executors.newSingleThreadExecutor();
        progreso = vista.findViewById(R.id.pbAdminResumen);
        tvUsuarios = vista.findViewById(R.id.tvResumenUsuarios);
        tvNegocios = vista.findViewById(R.id.tvResumenNegocios);
        tvPublicaciones = vista.findViewById(R.id.tvResumenPublicaciones);
        tvReportes = vista.findViewById(R.id.tvResumenReportes);
        grupoTipo = vista.findViewById(R.id.rgTipoInformeAdmin);
        btnExportar = vista.findViewById(R.id.btnExportarPdfAdmin);

        btnExportar.setOnClickListener(v -> exportarSeleccionado());
        vista.findViewById(R.id.btnActualizarResumenAdmin)
                .setOnClickListener(v -> viewModel.cargarResumen());

        viewModel.getCargando().observe(getViewLifecycleOwner(), activo -> {
            boolean cargando = Boolean.TRUE.equals(activo);
            progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
            btnExportar.setEnabled(!cargando && viewModel.getResumen().getValue() != null);
        });
        viewModel.getResumen().observe(getViewLifecycleOwner(), r -> mostrarResumen(r));

        viewModel.cargarResumen();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (exportadorExecutor != null) {
            exportadorExecutor.shutdownNow();
            exportadorExecutor = null;
        }
    }

    private void mostrarResumen(@Nullable ResumenAdmin r) {
        if (r == null) {
            btnExportar.setEnabled(false);
            return;
        }
        tvUsuarios.setText(getString(R.string.admin_resumen_usuarios,
                r.getTotalUsuarios(), r.getCompradores(), r.getVendedores(),
                r.getAdministradores(), r.getUsuariosSuspendidos()));
        tvNegocios.setText(getString(R.string.admin_resumen_negocios,
                r.getTotalNegocios(), r.getNegociosActivos(),
                r.getNegociosEnRevision(), r.getNegociosSuspendidos()));
        tvPublicaciones.setText(getString(R.string.admin_resumen_publicaciones,
                r.getTotalPublicaciones(), r.getPublicacionesActivas(),
                r.getPublicacionesVerificadas(), r.getPublicacionesSuspendidas()));
        tvReportes.setText(getString(R.string.admin_resumen_reportes,
                r.getTotalReportes(), r.getReportesPendientes(),
                r.getReportesRevisados(), r.getReportesDescartados()));
        btnExportar.setEnabled(!Boolean.TRUE.equals(viewModel.getCargando().getValue()));
    }

    private void exportarSeleccionado() {
        ResumenAdmin actual = viewModel.getResumen().getValue();
        if (actual == null || exportadorExecutor == null) {
            return;
        }
        String tipo = obtenerTipoSeleccionado();
        Context appContext = requireContext().getApplicationContext();
        btnExportar.setEnabled(false);
        exportadorExecutor.execute(() -> {
            try {
                File archivo = ReporteAdminPdfGenerator.exportar(appContext, actual, tipo);
                principal.post(() -> {
                    if (isAdded()) {
                        btnExportar.setEnabled(true);
                        abrirPdf(archivo);
                    }
                });
            } catch (IOException e) {
                principal.post(() -> {
                    if (isAdded()) {
                        btnExportar.setEnabled(true);
                        Toast.makeText(requireContext(),
                                getString(R.string.admin_pdf_error, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private String obtenerTipoSeleccionado() {
        int id = grupoTipo.getCheckedRadioButtonId();
        if (id == R.id.rbInformeNegocios) {
            return ResumenAdmin.TIPO_NEGOCIOS;
        }
        if (id == R.id.rbInformePublicaciones) {
            return ResumenAdmin.TIPO_PUBLICACIONES;
        }
        if (id == R.id.rbInformeReportes) {
            return ResumenAdmin.TIPO_REPORTES;
        }
        return ResumenAdmin.TIPO_GENERAL;
    }

    private void abrirPdf(File archivo) {
        Uri uri = FileProvider.getUriForFile(requireContext(),
                requireContext().getPackageName() + ".fileprovider", archivo);
        Intent intent = new Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/pdf")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(),
                    getString(R.string.admin_pdf_guardado, archivo.getAbsolutePath()),
                    Toast.LENGTH_LONG).show();
        }
    }
}
