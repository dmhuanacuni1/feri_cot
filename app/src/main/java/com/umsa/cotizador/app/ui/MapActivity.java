package com.umsa.cotizador.app.ui;

import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.util.Formato;
import com.umsa.cotizador.app.viewmodel.CatalogoViewModel;
import com.umsa.cotizador.app.viewmodel.DeseosViewModel;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/** Mapa con SOLO los negocios que publican el producto consultado.
 *  Usa OpenStreetMap via osmdroid: no requiere API key ni Google Play Services. */
public final class MapActivity extends AppCompatActivity {
    public static final String EXTRA_ID_PRODUCTO = "id_producto";

    private MapView mapa;
    private TextView aviso;
    private DeseosViewModel deseos;
    private final List<Publicacion> publicaciones = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        // osmdroid exige user-agent y una ruta de caché interna antes de inflar el MapView.
        IConfigurationProvider cfg = Configuration.getInstance();
        File base = new File(getCacheDir(), "osmdroid");
        if (!base.exists() && !base.mkdirs()) {
            base = getCacheDir();
        }
        cfg.setOsmdroidBasePath(base);
        cfg.setOsmdroidTileCache(new File(base, "tiles"));
        cfg.setUserAgentValue(BuildConfig.APPLICATION_ID + "/" + BuildConfig.VERSION_NAME);

        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_map);

        String idProducto = getIntent().getStringExtra(EXTRA_ID_PRODUCTO);
        if (idProducto == null) {
            finish();
            return;
        }

        aviso = findViewById(R.id.tvAvisoMapa);
        aviso.setText("Mapa OpenStreetMap · toca un marcador para ver el precio");
        mapa = findViewById(R.id.mapaOSM);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setBuiltInZoomControls(true);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(16.0);

        deseos = new ViewModelProvider(this).get(DeseosViewModel.class);
        new ViewModelProvider(this).get(CatalogoViewModel.class)
                .publicacionesDeProducto(idProducto, new Callback<List<Publicacion>>() {
                    @Override
                    public void onExito(List<Publicacion> lista) {
                        // OkHttp responde en un hilo de fondo: la UI solo se toca en el principal.
                        runOnUiThread(() -> {
                            publicaciones.clear();
                            publicaciones.addAll(lista);
                            dibujarMarcadores();
                        });
                    }

                    @Override
                    public void onError(String mensaje) {
                        runOnUiThread(() -> {
                            aviso.setText(mensaje);
                            Toast.makeText(MapActivity.this, mensaje, Toast.LENGTH_SHORT).show();
                        });
                    }
                });

        findViewById(R.id.btnVolverMapa).setOnClickListener(v -> finish());
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapa != null) mapa.onResume();
    }

    @Override
    protected void onPause() {
        if (mapa != null) mapa.onPause();
        super.onPause();
    }

    private void dibujarMarcadores() {
        if (mapa == null) return;
        if (publicaciones.isEmpty()) {
            aviso.setText("No hay puestos aprobados con este producto.");
            return;
        }
        try {
            mapa.getOverlays().clear();
            List<GeoPoint> puntos = new ArrayList<>();

            for (Publicacion p : publicaciones) {
                GeoPoint punto = new GeoPoint(p.getLatitud(), p.getLongitud());
                puntos.add(punto);
                Marker marcador = new Marker(mapa);
                marcador.setPosition(punto);
                marcador.setTitle(p.getNombreNegocio());
                marcador.setSnippet(Formato.dinero(p.getPrecio()));
                marcador.setOnMarkerClickListener((marker, mapView) -> {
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
                mapa.getOverlays().add(marcador);
            }

            if (puntos.size() == 1) {
                mapa.getController().setCenter(puntos.get(0));
                mapa.getController().setZoom(16.0);
            } else {
                mapa.zoomToBoundingBox(BoundingBox.fromGeoPoints(puntos), true, 80);
            }
            mapa.invalidate();
        } catch (Exception e) {
            aviso.setText("No se pudo dibujar el mapa: " + e.getMessage());
        }
    }
}
