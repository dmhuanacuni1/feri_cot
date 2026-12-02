package com.umsa.cotizador.app.ui.lista_deseos;

import android.Manifest;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.ItemListaDeseos;
import com.umsa.cotizador.app.data.model.ListaDeseos;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.util.Formato;
import com.umsa.cotizador.app.utils.CotizacionPdfGenerator;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModel;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Pantalla de Lista de Deseos basada en el mockup: ítems con selector de cantidad,
 * subtotales y total estimado, banner de registro Auth0 y exportación a PDF (R26–R29).
 */
public final class ListaDeseosFragment extends Fragment
        implements ItemDeseoAdapter.OnItemDeseoListener {
    private final Handler principal = new Handler(Looper.getMainLooper());
    private final ActivityResultLauncher<String> permisoNotificaciones =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    concedido -> {
                        // La app continúa incluso si el usuario rechaza notificaciones.
                    });

    private ExecutorService exportadorExecutor;
    private ListaDeseosViewModel viewModel;
    private ItemDeseoAdapter adapter;
    private TextView estadoLista;
    private TextView totalTexto;
    private TextView vacioTexto;
    private LinearLayout contenedorSubtotales;
    private View bannerHistorial;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_lista_deseos, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        exportadorExecutor = Executors.newSingleThreadExecutor();
        viewModel = ((ListaDeseosActivity) requireActivity()).getViewModel();

        estadoLista = vista.findViewById(R.id.tvEstadoListaDeseos);
        totalTexto = vista.findViewById(R.id.tvTotalListaDeseos);
        vacioTexto = vista.findViewById(R.id.tvVacioListaDeseos);
        contenedorSubtotales = vista.findViewById(R.id.contenedorSubtotalesDeseos);
        bannerHistorial = vista.findViewById(R.id.bannerGuardarHistorial);
        ProgressBar progreso = vista.findViewById(R.id.pbListaDeseos);

        RecyclerView lista = vista.findViewById(R.id.rvListaDeseos);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ItemDeseoAdapter(new ArrayList<>(), this);
        lista.setAdapter(adapter);

        vista.findViewById(R.id.btnGenerarCotizacionPdf).setOnClickListener(v -> {
            solicitarPermisoNotificacionSiAplica();
            viewModel.generarCotizacion();
        });
        vista.findViewById(R.id.btnVaciarListaDeseos).setOnClickListener(v -> confirmarVaciar());
        vista.findViewById(R.id.btnBannerLoginDeseos).setOnClickListener(v -> abrirLogin());

        viewModel.getCargando().observe(getViewLifecycleOwner(),
                activo -> progreso.setVisibility(Boolean.TRUE.equals(activo)
                        ? View.VISIBLE : View.GONE));
        viewModel.getLista().observe(getViewLifecycleOwner(), datos -> mostrarLista(datos));
        viewModel.getCotizacionLista().observe(getViewLifecycleOwner(), cotizada -> {
            if (cotizada != null) {
                viewModel.limpiarEventos();
                exportarPdf(cotizada);
            }
        });
        viewModel.getRequiereLogin().observe(getViewLifecycleOwner(), requiere -> {
            if (Boolean.TRUE.equals(requiere)) {
                viewModel.limpiarEventos();
                mostrarDialogoLimite();
            }
        });

        viewModel.cargar();
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            viewModel.cargar();
            actualizarEstadoSesion();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (exportadorExecutor != null) {
            exportadorExecutor.shutdownNow();
            exportadorExecutor = null;
        }
    }

    private void mostrarLista(ListaDeseos datos) {
        if (datos == null) {
            return;
        }
        adapter.submit(datos.getItems());
        vacioTexto.setVisibility(datos.getItems().isEmpty() ? View.VISIBLE : View.GONE);
        poblarSubtotales(datos);
        totalTexto.setText(Formato.dinero(datos.getTotalEstimado().doubleValue()));
        actualizarEstadoSesion();
    }

    private void poblarSubtotales(ListaDeseos datos) {
        contenedorSubtotales.removeAllViews();
        int colorSecundario = ContextCompat.getColor(requireContext(), R.color.uyustus_secundario);
        int colorTexto = ContextCompat.getColor(requireContext(), R.color.uyustus_texto);
        for (ItemListaDeseos item : datos.getItems()) {
            LinearLayout fila = new LinearLayout(requireContext());
            fila.setOrientation(LinearLayout.HORIZONTAL);
            fila.setPadding(0, 4, 0, 4);

            TextView tvNombre = new TextView(requireContext());
            tvNombre.setLayoutParams(new LinearLayout.LayoutParams(
                    0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            tvNombre.setText("Subtotal " + item.getNombreProducto());
            tvNombre.setTextColor(colorSecundario);
            tvNombre.setTextSize(13f);

            TextView tvSub = new TextView(requireContext());
            tvSub.setText(Formato.dinero(item.getSubtotal().doubleValue()));
            tvSub.setTextColor(colorTexto);
            tvSub.setTextSize(13f);

            fila.addView(tvNombre);
            fila.addView(tvSub);
            contenedorSubtotales.addView(fila);
        }
    }

    private void actualizarEstadoSesion() {
        boolean autenticado = viewModel.esUsuarioAutenticado();
        bannerHistorial.setVisibility(autenticado ? View.GONE : View.VISIBLE);
        if (autenticado) {
            estadoLista.setText(R.string.deseos_subtitulo_activa);
        } else {
            estadoLista.setText(getString(R.string.deseos_subtitulo_uso,
                    viewModel.getCotizacionesAnonimas()));
        }
    }

    private void abrirLogin() {
        Intent intent = new Intent(requireContext(), AuthActivity.class);
        intent.putExtra(AuthActivity.EXTRA_RETORNO, true);
        startActivity(intent);
    }

    private void confirmarVaciar() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.deseos_vaciar_titulo)
                .setMessage(R.string.deseos_vaciar_mensaje)
                .setNegativeButton(R.string.catalogo_cancelar, null)
                .setPositiveButton(R.string.deseos_vaciar, (d, w) -> viewModel.vaciar())
                .show();
    }

    private void mostrarDialogoLimite() {
        new AlertDialog.Builder(requireContext())
                .setTitle(R.string.deseos_limite_titulo)
                .setMessage(R.string.deseos_limite_mensaje)
                .setNegativeButton(R.string.catalogo_cancelar, null)
                .setPositiveButton(R.string.deseos_ir_login, (d, w) -> abrirLogin())
                .show();
    }

    private void exportarPdf(ListaDeseos cotizada) {
        actualizarEstadoSesion();
        final Context appContext = requireContext().getApplicationContext();
        exportadorExecutor.execute(() -> {
            try {
                File archivo = CotizacionPdfGenerator.exportar(appContext, cotizada);
                principal.post(() -> {
                    if (isAdded()) {
                        abrirPdf(archivo);
                    }
                });
            } catch (IOException e) {
                principal.post(() -> {
                    if (isAdded()) {
                        Toast.makeText(requireContext(),
                                getString(R.string.deseos_pdf_error, e.getMessage()),
                                Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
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
                    getString(R.string.deseos_pdf_guardado, archivo.getAbsolutePath()),
                    Toast.LENGTH_LONG).show();
        }
    }

    private void solicitarPermisoNotificacionSiAplica() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && ContextCompat.checkSelfPermission(requireContext(),
                        Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
            permisoNotificaciones.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    @Override
    public void onCambiarCantidad(ItemListaDeseos item, int delta) {
        viewModel.cambiarCantidad(item.getIdPublicacion(), delta);
    }

    @Override
    public void onEliminar(ItemListaDeseos item) {
        viewModel.eliminar(item.getIdPublicacion());
    }
}
