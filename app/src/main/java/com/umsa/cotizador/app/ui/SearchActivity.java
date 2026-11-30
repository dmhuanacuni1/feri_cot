package com.umsa.cotizador.app.ui;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.AdapterView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.ContadorCotizaciones;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.util.Formato;
import com.umsa.cotizador.app.util.OrdenadorPublicaciones;
import com.umsa.cotizador.app.viewmodel.CatalogoViewModel;
import com.umsa.cotizador.app.viewmodel.DeseosViewModel;

import java.util.ArrayList;
import java.util.List;

/** Flujo del comprador: buscar, filtrar, ordenar, comparar, mapa y lista de deseos. */
public final class SearchActivity extends AppCompatActivity {
    private static final int REQ_LOGIN = 101;
    private static final int REQ_NOTIFICACION = 102;
    private static final int REQ_LOGIN_VALORAR = 103;

    private CatalogoViewModel catalogo;
    private DeseosViewModel deseos;
    private PublicacionAdapter adapter;
    private EditText etBuscar;
    private EditText etMin;
    private EditText etMax;
    private TextView tvMensaje;

    private String consultaPendiente = "";
    private double minimoPendiente = 0;
    private double maximoPendiente = 0;
    private Publicacion publicacionPendienteValorar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);

        etBuscar = findViewById(R.id.etBuscar);
        etMin = findViewById(R.id.etMin);
        etMax = findViewById(R.id.etMax);
        tvMensaje = findViewById(R.id.tvMensaje);
        Spinner spOrden = findViewById(R.id.spOrden);

        catalogo = new ViewModelProvider(this).get(CatalogoViewModel.class);
        deseos = new ViewModelProvider(this).get(DeseosViewModel.class);
        adapter = new PublicacionAdapter(new ArrayList<>(), new PublicacionAdapter.Acciones() {
            @Override
            public void comparar(Publicacion publicacion) {
                Intent i = new Intent(SearchActivity.this, CompareActivity.class);
                i.putExtra(CompareActivity.EXTRA_ID_PRODUCTO, publicacion.getIdProducto());
                startActivity(i);
            }

            @Override
            public void mapa(Publicacion publicacion) {
                abrirMapa(publicacion.getIdProducto());
            }

            @Override
            public void deseo(Publicacion publicacion) {
                deseos.agregar(publicacion);
                Toast.makeText(SearchActivity.this,
                        "Agregado a la lista de deseos: " + publicacion.getNombreProducto(),
                        Toast.LENGTH_SHORT).show();
            }

            @Override
            public void valorar(Publicacion publicacion) {
                abrirValoracion(publicacion);
            }
        });

        RecyclerView rv = findViewById(R.id.rvResultados);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        catalogo.getResultados().observe(this, adapter::actualizar);
        catalogo.getError().observe(this, mensaje -> {
            if (mensaje != null && !mensaje.isEmpty()) tvMensaje.setText(mensaje);
        });

        Button btnCargarMas = findViewById(R.id.btnCargarMas);
        catalogo.getHayMas().observe(this,
                hay -> btnCargarMas.setVisibility(Boolean.TRUE.equals(hay) ? View.VISIBLE : View.GONE));
        catalogo.getCargandoMas().observe(this, cargando -> {
            btnCargarMas.setEnabled(!Boolean.TRUE.equals(cargando));
            btnCargarMas.setText(Boolean.TRUE.equals(cargando)
                    ? "Cargando…" : "Cargar más resultados");
        });
        btnCargarMas.setOnClickListener(v -> catalogo.cargarMas());

        findViewById(R.id.btnBuscar).setOnClickListener(v -> buscarDesdeUi());
        findViewById(R.id.btnLista).setOnClickListener(v ->
                startActivity(new Intent(this, WishlistActivity.class)));
        findViewById(R.id.btnMapaGeneral).setOnClickListener(v -> {
            List<Publicacion> actuales = catalogo.getResultados().getValue();
            if (actuales == null || actuales.isEmpty()) {
                tvMensaje.setText("Busca un producto antes de abrir el mapa.");
                return;
            }
            abrirMapa(actuales.get(0).getIdProducto());
        });

        spOrden.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                catalogo.cambiarOrden(position == 1
                        ? OrdenadorPublicaciones.MAYOR_A_MENOR
                        : OrdenadorPublicaciones.MENOR_A_MAYOR);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) { }
        });

        // Catálogo inicial: no cuenta como cotización.
        catalogo.buscar("", 0, 0);
    }

    private void buscarDesdeUi() {
        String texto = etBuscar.getText().toString().trim();
        double minimo = numero(etMin);
        double maximo = numero(etMax);

        if (ContadorCotizaciones.necesitaLogin(this)) {
            consultaPendiente = texto;
            minimoPendiente = minimo;
            maximoPendiente = maximo;
            startActivityForResult(new Intent(this, LoginActivity.class), REQ_LOGIN);
            return;
        }
        ejecutarBusqueda(texto, minimo, maximo);
    }

    private double numero(EditText campo) {
        String valor = campo.getText().toString().trim();
        if (valor.isEmpty()) return 0;
        try {
            return Double.parseDouble(valor);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private void ejecutarBusqueda(String texto, double minimo, double maximo) {
        catalogo.buscar(texto, minimo, maximo);
        ContadorCotizaciones.registrar(this);
        tvMensaje.setText("Cotización " + ContadorCotizaciones.getConteo(this)
                + "/" + ContadorCotizaciones.LIMITE + " · " + Formato.dinero(minimo)
                + " - " + (maximo > 0 ? Formato.dinero(maximo) : "sin límite"));
        pedirPermisoNotificacion();
    }

    private void pedirPermisoNotificacion() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQ_NOTIFICACION);
        }
    }

    private void abrirMapa(String idProducto) {
        Intent i = new Intent(this, MapActivity.class);
        i.putExtra(MapActivity.EXTRA_ID_PRODUCTO, idProducto);
        startActivity(i);
    }

    private void abrirValoracion(Publicacion publicacion) {
        if (!SesionManager.estaAutenticado(this)) {
            publicacionPendienteValorar = publicacion;
            startActivityForResult(new Intent(this, LoginActivity.class), REQ_LOGIN_VALORAR);
            return;
        }
        Intent i = new Intent(this, ValorarActivity.class);
        i.putExtra(ValorarActivity.EXTRA_ID_PRODUCTO, publicacion.getIdProducto());
        i.putExtra(ValorarActivity.EXTRA_ID_PUBLICACION, publicacion.getId());
        i.putExtra(ValorarActivity.EXTRA_ID_NEGOCIO, publicacion.getIdNegocio());
        i.putExtra(ValorarActivity.EXTRA_NOMBRE_PRODUCTO, publicacion.getNombreProducto());
        i.putExtra(ValorarActivity.EXTRA_NOMBRE_NEGOCIO, publicacion.getNombreNegocio());
        startActivity(i);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_LOGIN && resultCode == RESULT_OK) {
            etBuscar.setText(consultaPendiente);
            ejecutarBusqueda(consultaPendiente, minimoPendiente, maximoPendiente);
            Toast.makeText(this, "Sesión iniciada. Retomamos tu búsqueda.", Toast.LENGTH_SHORT).show();
        }
        if (requestCode == REQ_LOGIN_VALORAR && resultCode == RESULT_OK
                && publicacionPendienteValorar != null) {
            Publicacion pendiente = publicacionPendienteValorar;
            publicacionPendienteValorar = null;
            abrirValoracion(pendiente);
        }
    }
}
