package com.umsa.cotizador.app.ui.catalogo;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.Negocio;
import com.umsa.cotizador.app.ui.LocationPickerActivity;
import com.umsa.cotizador.app.viewmodel.NegocioViewModel;

import java.math.BigDecimal;
import java.util.Locale;

/** Formulario de registro y edición de un puesto con selector OSM (R07–R09). */
public final class NegocioFormFragment extends Fragment {
    /** Argumento con el UUID del negocio cuando se edita. */
    public static final String ARG_ID = "id_negocio";
    /** Argumento con el nombre del negocio. */
    public static final String ARG_NOMBRE = "nombre";
    /** Argumento con la descripción del negocio. */
    public static final String ARG_DESCRIPCION = "descripcion";
    /** Argumento con la dirección o referencia escrita. */
    public static final String ARG_DIRECCION = "direccion";
    /** Argumento con la latitud en texto. */
    public static final String ARG_LATITUD = "latitud";
    /** Argumento con la longitud en texto. */
    public static final String ARG_LONGITUD = "longitud";

    private NegocioViewModel viewModel;
    private TextInputEditText campoNombre;
    private TextInputEditText campoDescripcion;
    private TextInputEditText campoDireccion;
    private TextView coordenadas;
    private String idNegocio = "";
    private BigDecimal latitud = BigDecimal.ZERO;
    private BigDecimal longitud = BigDecimal.ZERO;

    private final ActivityResultLauncher<Intent> selectorUbicacion =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() == Activity.RESULT_OK && resultado.getData() != null) {
                    latitud = BigDecimal.valueOf(resultado.getData()
                            .getDoubleExtra(LocationPickerActivity.EXTRA_LATITUD, 0));
                    longitud = BigDecimal.valueOf(resultado.getData()
                            .getDoubleExtra(LocationPickerActivity.EXTRA_LONGITUD, 0));
                    String direccionMapa = resultado.getData()
                            .getStringExtra(LocationPickerActivity.EXTRA_DIRECCION);
                    if (direccionMapa != null && !direccionMapa.trim().isEmpty()
                            && campoDireccion != null) {
                        campoDireccion.setText(direccionMapa.trim());
                    }
                    mostrarCoordenadas();
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_negocio_form, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        viewModel = ((NegociosActivity) requireActivity()).getViewModel();

        campoNombre = vista.findViewById(R.id.etNombreNegocio);
        campoDescripcion = vista.findViewById(R.id.etDescripcionNegocio);
        campoDireccion = vista.findViewById(R.id.etDireccionNegocio);
        coordenadas = vista.findViewById(R.id.tvCoordenadasForm);
        MaterialButton elegir = vista.findViewById(R.id.btnElegirUbicacion);
        MaterialButton guardar = vista.findViewById(R.id.btnGuardarNegocio);
        ProgressBar progreso = vista.findViewById(R.id.pbNegocioForm);
        TextView errorTexto = vista.findViewById(R.id.tvErrorNegocioForm);

        restaurarArgumentos();
        mostrarCoordenadas();

        elegir.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), LocationPickerActivity.class);
            intent.putExtra(LocationPickerActivity.EXTRA_LATITUD, latitud.doubleValue());
            intent.putExtra(LocationPickerActivity.EXTRA_LONGITUD, longitud.doubleValue());
            selectorUbicacion.launch(intent);
        });

        guardar.setOnClickListener(v -> {
            errorTexto.setVisibility(View.GONE);
            viewModel.guardar(new Negocio(
                    idNegocio,
                    "",
                    texto(campoNombre),
                    texto(campoDescripcion),
                    latitud,
                    longitud,
                    texto(campoDireccion),
                    Negocio.ESTADO_EN_REVISION,
                    null));
        });

        viewModel.getCargando().observe(getViewLifecycleOwner(), cargando -> {
            boolean activo = Boolean.TRUE.equals(cargando);
            progreso.setVisibility(activo ? View.VISIBLE : View.GONE);
            guardar.setEnabled(!activo);
            elegir.setEnabled(!activo);
        });

        viewModel.getGuardado().observe(getViewLifecycleOwner(), negocio -> {
            if (negocio != null) {
                viewModel.limpiarGuardado();
                Toast.makeText(requireContext(), R.string.negocios_guardado_ok, Toast.LENGTH_SHORT)
                        .show();
                Navigation.findNavController(vista).popBackStack();
            }
        });
        viewModel.getError().observe(getViewLifecycleOwner(), mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) {
                errorTexto.setText(mensaje);
                errorTexto.setVisibility(View.VISIBLE);
            }
        });
    }

    /** Carga los valores recibidos desde el listado cuando es una edición. */
    private void restaurarArgumentos() {
        Bundle argumentos = getArguments();
        if (argumentos == null) {
            return;
        }
        idNegocio = argumentos.getString(ARG_ID, "");
        campoNombre.setText(argumentos.getString(ARG_NOMBRE, ""));
        campoDescripcion.setText(argumentos.getString(ARG_DESCRIPCION, ""));
        campoDireccion.setText(argumentos.getString(ARG_DIRECCION, ""));
        latitud = decimal(argumentos.getString(ARG_LATITUD, "0"));
        longitud = decimal(argumentos.getString(ARG_LONGITUD, "0"));
    }

    /** Muestra la ubicación seleccionada con seis decimales. */
    private void mostrarCoordenadas() {
        coordenadas.setText(String.format(Locale.US, "Latitud: %.6f   Longitud: %.6f",
                latitud.doubleValue(), longitud.doubleValue()));
    }

    /** Lee un campo de texto sin valores nulos. */
    private String texto(EditText campo) {
        return campo.getText() == null ? "" : campo.getText().toString().trim();
    }

    /** Convierte el argumento de coordenada a BigDecimal de forma segura. */
    private BigDecimal decimal(String valor) {
        try {
            return new BigDecimal(valor);
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }
}
