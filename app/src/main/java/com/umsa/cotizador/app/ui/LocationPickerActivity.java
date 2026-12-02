package com.umsa.cotizador.app.ui;

import android.content.Intent;
import android.location.Address;
import android.location.Geocoder;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.umsa.cotizador.app.R;

import org.json.JSONException;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.events.MapEventsReceiver;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.MapEventsOverlay;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

/** Selector de ubicación del puesto sobre OpenStreetMap con geocodificación inversa de dirección. */
public final class LocationPickerActivity extends AppCompatActivity {
    /** Extra de salida y entrada con la latitud seleccionada. */
    public static final String EXTRA_LATITUD = "latitud";
    /** Extra de salida y entrada con la longitud seleccionada. */
    public static final String EXTRA_LONGITUD = "longitud";
    /** Extra de salida con la dirección o sector resuelto para el punto seleccionado. */
    public static final String EXTRA_DIRECCION = "direccion";

    private static final double UYUSTUS_LAT = -16.4897;
    private static final double UYUSTUS_LNG = -68.1193;
    private static final long TIMEOUT_GEOCODER_SEG = 3L;

    private final ExecutorService geocoderExecutor = Executors.newSingleThreadExecutor();
    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(TIMEOUT_GEOCODER_SEG, TimeUnit.SECONDS)
            .readTimeout(TIMEOUT_GEOCODER_SEG, TimeUnit.SECONDS)
            .build();

    private MapView mapa;
    private Marker marcador;
    private TextView coordenadas;
    private TextView textoDireccion;
    private String direccionActual = "";
    private long secuenciaResolucion;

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
        textoDireccion = findViewById(R.id.tvDireccionMapa);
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
            public void onMarkerDrag(Marker marker) {
                mostrarCoordenadas(marker.getPosition());
            }

            @Override
            public void onMarkerDragEnd(Marker marker) {
                actualizarPunto(marker.getPosition());
            }

            @Override
            public void onMarkerDragStart(Marker marker) {
                textoDireccion.setText(R.string.negocios_mapa_buscando_direccion);
            }
        });
        mapa.getOverlays().add(marcador);
        actualizarPunto(inicial);

        mapa.getOverlays().add(new MapEventsOverlay(new MapEventsReceiver() {
            @Override
            public boolean singleTapConfirmedHelper(GeoPoint p) {
                marcador.setPosition(p);
                mapa.invalidate();
                actualizarPunto(p);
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
            actualizarPunto(uyustus);
        });

        Button confirmar = findViewById(R.id.btnConfirmarUbicacion);
        confirmar.setOnClickListener(v -> {
            GeoPoint p = marcador.getPosition();
            String direccionFinal = direccionActual == null || direccionActual.trim().isEmpty()
                    ? formatearSectorFallback(p.getLatitude(), p.getLongitude())
                    : direccionActual.trim();
            Intent data = new Intent();
            data.putExtra(EXTRA_LATITUD, p.getLatitude());
            data.putExtra(EXTRA_LONGITUD, p.getLongitude());
            data.putExtra(EXTRA_DIRECCION, direccionFinal);
            setResult(RESULT_OK, data);
            finish();
        });
    }

    private void mostrarCoordenadas(GeoPoint punto) {
        coordenadas.setText(String.format(Locale.US, "Latitud: %.6f   Longitud: %.6f",
                punto.getLatitude(), punto.getLongitude()));
    }

    private void actualizarPunto(GeoPoint punto) {
        mostrarCoordenadas(punto);
        final long seq = ++secuenciaResolucion;
        direccionActual = formatearSectorFallback(punto.getLatitude(), punto.getLongitude());
        textoDireccion.setText(R.string.negocios_mapa_buscando_direccion);
        final double lat = punto.getLatitude();
        final double lng = punto.getLongitude();
        geocoderExecutor.execute(() -> {
            String resuelta = resolverDireccion(lat, lng);
            runOnUiThread(() -> {
                if (seq != secuenciaResolucion || isFinishing() || isDestroyed()) {
                    return;
                }
                direccionActual = resuelta;
                textoDireccion.setText(getString(R.string.negocios_mapa_direccion_prefijo, resuelta));
            });
        });
    }

    private String resolverDireccion(double lat, double lng) {
        String deNominatim = resolverConNominatim(lat, lng);
        if (!deNominatim.isEmpty()) {
            return deNominatim;
        }
        String deGeocoder = resolverConGeocoder(lat, lng);
        if (!deGeocoder.isEmpty()) {
            return deGeocoder;
        }
        return formatearSectorFallback(lat, lng);
    }

    @SuppressWarnings("deprecation")
    private String resolverConGeocoder(double lat, double lng) {
        if (!Geocoder.isPresent()) {
            return "";
        }
        try {
            Geocoder geocoder = new Geocoder(this, new Locale("es", "BO"));
            List<Address> resultados = geocoder.getFromLocation(lat, lng, 1);
            if (resultados == null || resultados.isEmpty()) {
                return "";
            }
            Address dir = resultados.get(0);
            List<String> partes = new ArrayList<>();
            agregarParte(partes, dir.getThoroughfare());
            agregarParte(partes, dir.getSubLocality());
            agregarParte(partes, dir.getLocality());
            if (!partes.isEmpty()) {
                return unirPartes(partes);
            }
            String linea = dir.getAddressLine(0);
            return linea == null ? "" : linea.trim();
        } catch (IOException e) {
            return "";
        }
    }

    private String resolverConNominatim(double lat, double lng) {
        HttpUrl url = new HttpUrl.Builder()
                .scheme("https")
                .host("nominatim.openstreetmap.org")
                .addPathSegment("reverse")
                .addQueryParameter("format", "jsonv2")
                .addQueryParameter("lat", String.format(Locale.US, "%.6f", lat))
                .addQueryParameter("lon", String.format(Locale.US, "%.6f", lng))
                .addQueryParameter("zoom", "18")
                .addQueryParameter("addressdetails", "1")
                .build();
        Request request = new Request.Builder()
                .url(url)
                .header("User-Agent", getPackageName() + "/1.0")
                .header("Accept-Language", "es")
                .get()
                .build();
        try (Response response = httpClient.newCall(request).execute()) {
            if (!response.isSuccessful() || response.body() == null) {
                return "";
            }
            JSONObject root = new JSONObject(response.body().string());
            JSONObject address = root.optJSONObject("address");
            if (address != null) {
                List<String> partes = new ArrayList<>();
                agregarPrimera(partes, address, "road", "pedestrian", "footway", "cycleway", "path");
                agregarPrimera(partes, address, "neighbourhood", "suburb", "quarter", "city_district");
                agregarPrimera(partes, address, "city", "town", "village");
                if (!partes.isEmpty()) {
                    return unirPartes(partes);
                }
            }
            String display = root.optString("display_name", "").trim();
            return recortarDisplayName(display);
        } catch (IOException | JSONException e) {
            return "";
        }
    }

    private void agregarPrimera(List<String> partes, JSONObject json, String... claves) {
        for (String clave : claves) {
            String valor = json.optString(clave, "").trim();
            if (!valor.isEmpty()) {
                agregarParte(partes, valor);
                return;
            }
        }
    }

    private void agregarParte(List<String> partes, String valor) {
        if (valor != null) {
            String limpio = valor.trim();
            if (!limpio.isEmpty() && !partes.contains(limpio)) {
                partes.add(limpio);
            }
        }
    }

    private String unirPartes(List<String> partes) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < partes.size(); i++) {
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(partes.get(i));
        }
        return sb.toString();
    }

    private String recortarDisplayName(String display) {
        if (display.isEmpty()) {
            return "";
        }
        String[] segmentos = display.split(",");
        List<String> partes = new ArrayList<>();
        for (int i = 0; i < segmentos.length && partes.size() < 3; i++) {
            agregarParte(partes, segmentos[i]);
        }
        return unirPartes(partes);
    }

    private String formatearSectorFallback(double lat, double lng) {
        return String.format(Locale.US, "Sector Feria Uyustus (%.5f, %.5f)", lat, lng);
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mapa != null) {
            mapa.onResume();
        }
    }

    @Override
    protected void onPause() {
        if (mapa != null) {
            mapa.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        geocoderExecutor.shutdownNow();
        super.onDestroy();
    }
}
