package com.umsa.cotizador.app.ui;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.umsa.cotizador.app.R;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.util.Locale;

/** Selector de ubicación del puesto sobre OpenStreetMap (sin API key). */
public final class LocationPickerActivity extends AppCompatActivity {
    public static final String EXTRA_LATITUD = "latitud";
    public static final String EXTRA_LONGITUD = "longitud";
    private static final double UYUSTUS_LAT = -16.4897;
    private static final double UYUSTUS_LNG = -68.1193;

    private MapView mapa;
    private Marker marcador;
    private TextView coordenadas;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        IConfigurationProvider cfg = Configuration.getInstance();
        File base = new File(getCacheDir(), "osmdroid");
        if (!base.exists() && !base.mkdirs()) {
            base = getCacheDir();
        }
        cfg.setOsmdroidBasePath(base);
        cfg.setOsmdroidTileCache(new File(base, "tiles"));
        cfg.setUserAgentValue(getPackageName());
        setContentView(R.layout.activity_location_picker);

        mapa = findViewById(R.id.mapaSelector);
        coordenadas = findViewById(R.id.tvCoordenadas);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);

        double lat = getIntent().getDoubleExtra(EXTRA_LATITUD, 0);
        double lng = getIntent().getDoubleExtra(EXTRA_LONGITUD, 0);
        if (lat == 0 && lng == 0) {
            lat = UYUSTUS_LAT;
            lng = UYUSTUS_LNG;
        }
        GeoPoint inicial = new GeoPoint(lat, lng);
        mapa.getController().setZoom(17.5);
        mapa.getController().setCenter(inicial);

        marcador = new Marker(mapa);
        marcador.setPosition(inicial);
        marcador.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
        marcador.setDraggable(true);
        marcador.setOnMarkerDragListener(new Marker.OnMarkerDragListener() {
            @Override
            public void onMarkerDrag(Marker marker) { mostrar(marker.getPosition()); }

            @Override
            public void onMarkerDragEnd(Marker marker) { mostrar(marker.getPosition()); }

            @Override
            public void onMarkerDragStart(Marker marker) { }
        });
        mapa.getOverlays().add(marcador);
        mostrar(inicial);

        mapa.getOverlays().add(new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                marcador.setPosition(p);
                mapa.invalidate();
                mostrar(p);
                return true;
            }

            @Override
            public boolean longPressHelper(GeoPoint p) {
                return false;
            }
        }));

        Button centrar = findViewById(R.id.btnCentrar);
        centrar.setOnClickListener(v -> {
            GeoPoint uyustus = new GeoPoint(UYUSTUS_LAT, UYUSTUS_LNG);
            mapa.getController().animateTo(uyustus);
            marcador.setPosition(uyustus);
            mapa.invalidate();
            mostrar(uyustus);
        });

        Button confirmar = findViewById(R.id.btnConfirmarUbicacion);
        confirmar.setOnClickListener(v -> {
            GeoPoint p = marcador.getPosition();
            Intent data = new Intent();
            data.putExtra(EXTRA_LATITUD, p.getLatitude());
            data.putExtra(EXTRA_LONGITUD, p.getLongitude());
            setResult(RESULT_OK, data);
            finish();
        });
    }

    private void mostrar(GeoPoint punto) {
        coordenadas.setText(String.format(Locale.US, "Latitud: %.6f   Longitud: %.6f",
                punto.getLatitude(), punto.getLongitude()));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapa != null) mapa.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (mapa != null) mapa.onPause();
    }
}
