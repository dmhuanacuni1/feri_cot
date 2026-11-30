package com.umsa.cotizador.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.viewmodel.CatalogoViewModel;
import com.umsa.cotizador.app.viewmodel.DeseosViewModel;

import java.util.ArrayList;
import java.util.List;

/** Comparativa del mismo producto entre puestos; resalta el precio mínimo. */
public final class CompareActivity extends AppCompatActivity {
    public static final String EXTRA_ID_PRODUCTO = "id_producto";

    private DeseosViewModel deseos;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_compare);

        String idProducto = getIntent().getStringExtra(EXTRA_ID_PRODUCTO);
        if (idProducto == null) {
            finish();
            return;
        }

        TextView titulo = findViewById(R.id.tvTitulo);
        ((TextView) findViewById(R.id.tvAviso)).setText(
                "Precios de puestos aprobados. El más barato aparece resaltado.");

        deseos = new ViewModelProvider(this).get(DeseosViewModel.class);
        PublicacionAdapter adapter = new PublicacionAdapter(new ArrayList<>(), new PublicacionAdapter.Acciones() {
            @Override
            public void comparar(Publicacion publicacion) { }

            @Override
            public void mapa(Publicacion publicacion) {
                Intent i = new Intent(CompareActivity.this, MapActivity.class);
                i.putExtra(MapActivity.EXTRA_ID_PRODUCTO, publicacion.getIdProducto());
                startActivity(i);
            }

            @Override
            public void deseo(Publicacion publicacion) {
                deseos.agregar(publicacion);
                Toast.makeText(CompareActivity.this, "Agregado a la lista de deseos", Toast.LENGTH_SHORT).show();
            }

            @Override
            public void valorar(Publicacion publicacion) {
                Intent i = new Intent(CompareActivity.this, ValorarActivity.class);
                i.putExtra(ValorarActivity.EXTRA_ID_PRODUCTO, publicacion.getIdProducto());
                i.putExtra(ValorarActivity.EXTRA_ID_PUBLICACION, publicacion.getId());
                i.putExtra(ValorarActivity.EXTRA_ID_NEGOCIO, publicacion.getIdNegocio());
                i.putExtra(ValorarActivity.EXTRA_NOMBRE_PRODUCTO, publicacion.getNombreProducto());
                i.putExtra(ValorarActivity.EXTRA_NOMBRE_NEGOCIO, publicacion.getNombreNegocio());
                startActivity(i);
            }
        });
        RecyclerView rv = findViewById(R.id.rvComparacion);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);

        new ViewModelProvider(this).get(CatalogoViewModel.class)
                .publicacionesDeProducto(idProducto, new Callback<List<Publicacion>>() {
                    @Override
                    public void onExito(List<Publicacion> lista) {
                        // OkHttp responde en un hilo de fondo: la UI solo se toca en el principal.
                        runOnUiThread(() -> {
                            adapter.actualizar(lista);
                            if (!lista.isEmpty()) {
                                titulo.setText("Comparar: " + lista.get(0).getNombreProducto());
                            }
                        });
                    }

                    @Override
                    public void onError(String mensaje) {
                        runOnUiThread(() -> Toast.makeText(CompareActivity.this, mensaje, Toast.LENGTH_SHORT).show());
                    }
                });

        findViewById(R.id.btnVolver).setOnClickListener(v -> finish());
    }
}
