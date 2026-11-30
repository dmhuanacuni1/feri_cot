package com.umsa.cotizador.app.ui;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.model.ItemDeseo;
import com.umsa.cotizador.app.util.ExportadorPdf;
import com.umsa.cotizador.app.util.Formato;
import com.umsa.cotizador.app.viewmodel.DeseosViewModel;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;

/** Lista de deseos con cantidades, subtotales, total estimado y exportación PDF. */
public final class WishlistActivity extends AppCompatActivity {
    private DeseosViewModel modelo;
    private DeseoAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_wishlist);

        modelo = new ViewModelProvider(this).get(DeseosViewModel.class);
        adapter = new DeseoAdapter(new ArrayList<ItemDeseo>(), new DeseoAdapter.Acciones() {
            @Override
            public void cambiarCantidad(String idPublicacion, int delta) {
                modelo.cambiarCantidad(idPublicacion, delta);
            }

            @Override
            public void eliminar(String idPublicacion) {
                modelo.eliminar(idPublicacion);
            }
        });

        RecyclerView rv = findViewById(R.id.rvDeseos);
        rv.setLayoutManager(new LinearLayoutManager(this));
        rv.setAdapter(adapter);
        modelo.getItems().observe(this, adapter::actualizar);
        modelo.getTotal().observe(this, total ->
                ((TextView) findViewById(R.id.tvTotal)).setText(
                        "Total estimado: " + Formato.dinero(total == null ? 0 : total)));
        modelo.getAviso().observe(this, mensaje ->
                ((TextView) findViewById(R.id.tvAvisoSync)).setText(
                        mensaje == null ? "" : mensaje));

        findViewById(R.id.btnExportar).setOnClickListener(v -> exportar());
        findViewById(R.id.btnLimpiar).setOnClickListener(v -> new AlertDialog.Builder(this)
                .setTitle("Vaciar lista de deseos")
                .setMessage("¿Eliminar todos los productos guardados?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Vaciar", (dialog, which) -> modelo.limpiar())
                .show());
        findViewById(R.id.btnVolverDeseos).setOnClickListener(v -> finish());
    }

    private void exportar() {
        try {
            File pdf = ExportadorPdf.exportar(this,
                    modelo.getItems().getValue() == null ? new ArrayList<>() : modelo.getItems().getValue(),
                    modelo.getTotal().getValue() == null ? 0 : modelo.getTotal().getValue());
            Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".fileprovider", pdf);
            Intent intent = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/pdf");
            intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            try {
                startActivity(intent);
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, "PDF guardado en: " + pdf.getAbsolutePath(), Toast.LENGTH_LONG).show();
            }
        } catch (IOException e) {
            Toast.makeText(this, "No se pudo generar el PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }
}
