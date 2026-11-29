package com.umsa.cotizador.app.ui;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.Configuracion;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.util.Formato;
import com.umsa.cotizador.app.viewmodel.CatalogoViewModel;
import com.umsa.cotizador.app.viewmodel.DeseosViewModel;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Mapa con SOLO los negocios que publican el producto consultado. */
public final class MapActivity extends AppCompatActivity implements OnMapReadyCallback {
    public static final String EXTRA_ID_PRODUCTO = "id_producto";

    private GoogleMap mapa;
    private boolean mapaListo;
    private final List<Publicacion> publicaciones = new ArrayList<>();
    private final Map<Marker, Publicacion> marcadores = new HashMap<>();
    private DeseosViewModel deseos;
    private TextView aviso;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        String idProducto = getIntent().getStringExtra(EXTRA_ID_PRODUCTO);
        if (idProducto == null) {
            finish();
            return;
        }

        aviso = findViewById(R.id.tvAvisoMapa);
        deseos = new ViewModelProvider(this).get(DeseosViewModel.class);

        if (Configuracion.hayMapa()) {
            SupportMapFragment fragmento = SupportMapFragment.newInstance();
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.contenedorMapa, fragmento)
                    .commit();
            fragmento.getMapAsync(this);
        } else {
            findViewById(R.id.contenedorMapa).setVisibility(View.GONE);
            aviso.setText("Google Maps no configurado. Agrega maps.apiKey en local.properties para ver marcadores.");
        }

        new ViewModelProvider(this).get(CatalogoViewModel.class)
                .publicacionesDeProducto(idProducto, new Callback<List<Publicacion>>() {
                    @Override
                    public void onExito(List<Publicacion> lista) {
                        publicaciones.clear();
                        publicaciones.addAll(lista);
                        StringBuilder refs = new StringBuilder();
                        for (Publicacion p : lista) {
                            refs.append(p.getNombreNegocio()).append(" (")
                                    .append(Formato.dinero(p.getPrecio())).append(") - ")
                                    .append(p.getReferencia()).append('\n');
                        }
                        if (!Configuracion.hayMapa()) {
                            aviso.append("\n" + refs);
                            aviso.setVisibility(View.VISIBLE);
                        }
                        if (mapaListo) dibujarMarcadores();
                    }

                    @Override
                    public void onError(String mensaje) {
                        Toast.makeText(MapActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                    }
                });

        findViewById(R.id.btnVolverMapa).setOnClickListener(v -> finish());
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mapa = googleMap;
        mapaListo = true;
        mapa.setOnMarkerClickListener(marker -> {
            Publicacion p = marcadores.get(marker);
            if (p == null) return false;
            new AlertDialog.Builder(MapActivity.this)
                    .setTitle(p.getNombreNegocio())
                    .setMessage(p.getDescripcionNegocio() + "\n"
                            + "Producto: " + p.getNombreProducto() + "\n"
                            + "Precio: " + Formato.dinero(p.getPrecio()) + "\n"
                            + "Referencia: " + p.getReferencia())
                    .setPositiveButton("Cerrar", null)
                    .setNeutralButton("Agregar a deseos", (dialog, which) -> {
                        deseos.agregar(p);
                        Toast.makeText(MapActivity.this, "Agregado a la lista de deseos", Toast.LENGTH_SHORT).show();
                    })
                    .show();
            return true;
        });
        dibujarMarcadores();
    }

    private void dibujarMarcadores() {
        if (mapa == null || publicaciones.isEmpty()) return;
        mapa.clear();
        marcadores.clear();
        for (Publicacion p : publicaciones) {
            Marker marker = mapa.addMarker(new MarkerOptions()
                    .position(new LatLng(p.getLatitud(), p.getLongitud()))
                    .title(p.getNombreNegocio())
                    .snippet(Formato.dinero(p.getPrecio())));
            if (marker != null) marcadores.put(marker, p);
        }
        Publicacion primera = publicaciones.get(0);
        mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(
                new LatLng(primera.getLatitud(), primera.getLongitud()), 16f));
    }
}
