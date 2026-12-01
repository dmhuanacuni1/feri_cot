package com.umsa.cotizador.app.ui.resenas;

import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.RatingBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Comentario;
import com.umsa.cotizador.app.data.model.ResumenCalificaciones;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.viewmodel.ResenasViewModel;

import java.util.List;

/**
 * Pantalla para calificar productos (1..5), publicar comentarios sobre precio,
 * existencia o veracidad, y reportar puestos sospechosos (Módulo 11).
 */
public final class ResenasFragment extends Fragment {
    private static final String[] TIPOS = {
            Comentario.TIPO_PRECIO,
            Comentario.TIPO_EXISTENCIA,
            Comentario.TIPO_VERACIDAD
    };

    private ResenasViewModel viewModel;
    private ComentarioAdapter adapter;
    private View cardLogin;
    private View contenedorFormulario;
    private ProgressBar progreso;
    private TextView tvPromedio;
    private TextView tvVacio;
    private RatingBar ratingBar;
    private AutoCompleteTextView selectorTipo;
    private TextInputEditText campoComentario;

    private String idProducto = "";
    private String idPublicacion = "";
    private String idNegocio = "";
    private String tipoSeleccionado = Comentario.TIPO_VERACIDAD;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_resenas, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        ResenasActivity actividad = (ResenasActivity) requireActivity();
        viewModel = actividad.getViewModel();
        leerExtras(actividad.getIntent());

        TextView tvProducto = vista.findViewById(R.id.tvResenasProducto);
        TextView tvNegocio = vista.findViewById(R.id.tvResenasNegocio);
        String nombreProd = actividad.getIntent().getStringExtra(
                ResenasActivity.EXTRA_NOMBRE_PRODUCTO);
        String nombreNeg = actividad.getIntent().getStringExtra(
                ResenasActivity.EXTRA_NOMBRE_NEGOCIO);
        if (nombreProd != null && !nombreProd.isEmpty()) {
            tvProducto.setText(nombreProd);
        }
        tvNegocio.setText(nombreNeg == null ? "" : nombreNeg);

        tvPromedio = vista.findViewById(R.id.tvResenasPromedio);
        progreso = vista.findViewById(R.id.pbResenas);
        cardLogin = vista.findViewById(R.id.cardResenasLogin);
        contenedorFormulario = vista.findViewById(R.id.contenedorFormularioResena);
        tvVacio = vista.findViewById(R.id.tvResenasVacio);
        ratingBar = vista.findViewById(R.id.rbCalificacionProducto);
        selectorTipo = vista.findViewById(R.id.actvTipoComentario);
        campoComentario = vista.findViewById(R.id.etTextoComentario);

        RecyclerView lista = vista.findViewById(R.id.rvComentariosProducto);
        lista.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new ComentarioAdapter(c -> viewModel.eliminarComentario(idProducto, c.getId()));
        lista.setAdapter(adapter);

        configurarSelectorTipo();
        vista.findViewById(R.id.btnResenasLogin).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), AuthActivity.class)));
        vista.findViewById(R.id.btnGuardarResena).setOnClickListener(v -> guardarValoracion());
        vista.findViewById(R.id.btnReportarPuesto).setOnClickListener(v -> abrirDialogoReporte());

        observarEstado();
        actualizarVisibilidadSesion();
        if (!idProducto.isEmpty()) {
            viewModel.cargar(idProducto);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (viewModel != null) {
            actualizarVisibilidadSesion();
            if (!idProducto.isEmpty()) {
                viewModel.cargar(idProducto);
            }
        }
    }

    private void leerExtras(Intent intent) {
        String prod = intent.getStringExtra(ResenasActivity.EXTRA_ID_PRODUCTO);
        String pub = intent.getStringExtra(ResenasActivity.EXTRA_ID_PUBLICACION);
        String neg = intent.getStringExtra(ResenasActivity.EXTRA_ID_NEGOCIO);
        idProducto = prod == null ? "" : prod;
        idPublicacion = pub == null ? "" : pub;
        idNegocio = neg == null ? "" : neg;
    }

    private void configurarSelectorTipo() {
        ArrayAdapter<String> adaptador = new ArrayAdapter<>(
                requireContext(), android.R.layout.simple_list_item_1, TIPOS);
        selectorTipo.setAdapter(adaptador);
        selectorTipo.setText(TIPOS[2], false);
        selectorTipo.setOnItemClickListener((parent, view, position, id) ->
                tipoSeleccionado = TIPOS[position]);
    }

    private void observarEstado() {
        viewModel.getCargando().observe(getViewLifecycleOwner(), activo -> {
            boolean cargando = Boolean.TRUE.equals(activo);
            progreso.setVisibility(cargando ? View.VISIBLE : View.GONE);
            actualizarVacio(adapter.getItemCount() == 0 && !cargando);
        });
        viewModel.getResumenCalificaciones().observe(getViewLifecycleOwner(),
                r -> mostrarResumen(r));
        viewModel.getComentarios().observe(getViewLifecycleOwner(),
                lista -> mostrarComentarios(lista));
    }

    private void actualizarVisibilidadSesion() {
        boolean autenticado = viewModel.estaAutenticado();
        cardLogin.setVisibility(autenticado ? View.GONE : View.VISIBLE);
        contenedorFormulario.setVisibility(autenticado ? View.VISIBLE : View.GONE);
    }

    private void mostrarResumen(@Nullable ResumenCalificaciones resumen) {
        if (resumen == null || resumen.getTotalVotos() == 0) {
            tvPromedio.setText(R.string.resenas_sin_votos);
        } else {
            tvPromedio.setText(getString(R.string.resenas_promedio_formato,
                    resumen.getPromedio(), resumen.getTotalVotos()));
        }
        if (resumen != null && resumen.getMiPuntaje() > 0) {
            ratingBar.setRating(resumen.getMiPuntaje());
        }
    }

    private void mostrarComentarios(@Nullable List<Comentario> lista) {
        adapter.submit(lista, viewModel.getIdUsuarioActual());
        boolean cargando = Boolean.TRUE.equals(viewModel.getCargando().getValue());
        actualizarVacio((lista == null || lista.isEmpty()) && !cargando);
    }

    private void actualizarVacio(boolean mostrar) {
        tvVacio.setVisibility(mostrar ? View.VISIBLE : View.GONE);
    }

    private void guardarValoracion() {
        int puntaje = Math.round(ratingBar.getRating());
        if (puntaje < 1 || puntaje > 5) {
            Toast.makeText(requireContext(), R.string.resenas_error_estrellas,
                    Toast.LENGTH_SHORT).show();
            return;
        }
        String texto = campoComentario.getText() == null
                ? "" : campoComentario.getText().toString().trim();
        viewModel.guardarValoracionYComentario(
                idProducto, idPublicacion, puntaje, texto, tipoSeleccionado);
        if (!texto.isEmpty()) {
            campoComentario.setText("");
        }
    }

    private void abrirDialogoReporte() {
        EditText motivo = new EditText(requireContext());
        motivo.setHint(R.string.resenas_reporte_hint);
        motivo.setMinLines(3);
        motivo.setGravity(Gravity.TOP);
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.resenas_reporte_titulo)
                .setMessage(R.string.resenas_reporte_mensaje)
                .setView(motivo)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.resenas_reporte_enviar, (d, w) ->
                        viewModel.reportarPuesto(idNegocio, motivo.getText().toString()))
                .show();
    }
}
