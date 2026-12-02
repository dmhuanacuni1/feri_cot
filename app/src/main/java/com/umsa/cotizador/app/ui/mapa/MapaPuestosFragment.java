package com.umsa.cotizador.app.ui.mapa;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.MarcadorPuesto;
import com.umsa.cotizador.app.ui.catalogo.BusquedaActivity;
import com.umsa.cotizador.app.util.Formato;
import com.umsa.cotizador.app.utils.MapaBoundsCalculator;
import com.umsa.cotizador.app.viewmodel.ListaDeseosViewModel;
import com.umsa.cotizador.app.viewmodel.MapaViewModel;

import org.osmdroid.config.Configuration;
import org.osmdroid.config.IConfigurationProvider;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.BoundingBox;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.io.File;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

/**
 * Muestra en OpenStreetMap los puestos del producto consultado con tarjeta inferior
 * interactiva, ruta externa y agregado a Lista de Deseos (R30–R33).
 */
public final class MapaPuestosFragment extends Fragment {
    private static final double ZOOM_UN_PUESTO = 16.5;
    private static final double LAT_FERIA = -16.4955;
    private static final double LNG_FERIA = -68.1415;
    private static final int PADDING_BOUNDING_BOX = 96;

    private MapaViewModel viewModel;
    private ListaDeseosViewModel listaDeseosViewModel;
    private MapView mapa;
    private TextView subtitulo;
    private View cardMarcador;
    private TextView cardNombre;
    private TextView cardBadge;
    private TextView cardDetalle;
    private TextView cardPrecio;
    private MarcadorPuesto seleccionado;
    private BigDecimal menorPrecio;
    private String idProducto = "";
    private String nombreProducto = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        configurarOsmdroid();
        return inflater.inflate(R.layout.fragment_mapa_puestos, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View vista, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(vista, savedInstanceState);
        MapaActivity actividad = (MapaActivity) requireActivity();
        viewModel = actividad.getViewModel();
        listaDeseosViewModel = actividad.getListaDeseosViewModel();

        idProducto = actividad.getIntent().getStringExtra(MapaActivity.EXTRA_ID_PRODUCTO);
        nombreProducto = actividad.getIntent().getStringExtra(MapaActivity.EXTRA_NOMBRE_PRODUCTO);
        idProducto = idProducto == null ? "" : idProducto;
        nombreProducto = nombreProducto == null ? "" : nombreProducto;

        TextView titulo = vista.findViewById(R.id.tvTituloMapaPuestos);
        if (!nombreProducto.isEmpty()) {
            titulo.setText(getString(R.string.mapa_puestos_encontrados, 0, nombreProducto));
        }
        subtitulo = vista.findViewById(R.id.tvSubtituloMapaPuestos);
        ProgressBar progreso = vista.findViewById(R.id.pbMapaPuestos);
        cardMarcador = vista.findViewById(R.id.cardMarcadorMapa);
        cardNombre = vista.findViewById(R.id.tvMapaCardNombre);
        cardBadge = vista.findViewById(R.id.tvMapaCardBadge);
        cardDetalle = vista.findViewById(R.id.tvMapaCardDetalle);
        cardPrecio = vista.findViewById(R.id.tvMapaCardPrecio);

        mapa = vista.findViewById(R.id.mvPuestos);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(ZOOM_UN_PUESTO);
        mapa.getController().setCenter(new GeoPoint(LAT_FERIA, LNG_FERIA));

        vista.findViewById(R.id.btnMapaVerRuta).setOnClickListener(v -> abrirRutaExterna());
        vista.findViewById(R.id.btnMapaAgregarDeseo).setOnClickListener(v -> {
            if (seleccionado != null) {
                listaDeseosViewModel.agregar(seleccionado.getPublicacion());
            }
        });
        vista.findViewById(R.id.btnCerrarMapa).setOnClickListener(v -> volverACotizaciones());

        viewModel.getCargando().observe(getViewLifecycleOwner(), activo ->
                progreso.setVisibility(Boolean.TRUE.equals(activo) ? View.VISIBLE : View.GONE));
        viewModel.getMarcadores().observe(getViewLifecycleOwner(),
                datos -> dibujarMarcadores(datos, titulo));
        viewModel.cargarPuestos(idProducto, nombreProducto);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (mapa != null) {
            mapa.onResume();
        }
    }

    @Override
    public void onPause() {
        if (mapa != null) {
            mapa.onPause();
        }
        super.onPause();
    }

    private void configurarOsmdroid() {
        IConfigurationProvider cfg = Configuration.getInstance();
        File cacheBase = new File(requireContext().getCacheDir(), "osmdroid");
        if (!cacheBase.exists() && !cacheBase.mkdirs()) {
            cacheBase = requireContext().getCacheDir();
        }
        cfg.setOsmdroidBasePath(cacheBase);
        cfg.setOsmdroidTileCache(new File(cacheBase, "tiles"));
        cfg.setUserAgentValue(BuildConfig.APPLICATION_ID + "/" + BuildConfig.VERSION_NAME);
    }

    private void dibujarMarcadores(List<MarcadorPuesto> marcadores, TextView titulo) {
        if (mapa == null) {
            return;
        }
        mapa.getOverlays().clear();
        if (marcadores == null || marcadores.isEmpty()) {
            cardMarcador.setVisibility(View.GONE);
            boolean cargando = Boolean.TRUE.equals(viewModel.getCargando().getValue());
            if (!cargando) {
                subtitulo.setText(R.string.mapa_vacio);
            }
            mapa.invalidate();
            return;
        }

        String productoEtiqueta = nombreProducto.isEmpty()
                ? marcadores.get(0).getNombreProducto() : nombreProducto;
        titulo.setText(getString(R.string.mapa_puestos_encontrados,
                marcadores.size(), productoEtiqueta));
        subtitulo.setText(R.string.mapa_subtitulo);

        menorPrecio = calcularMenorPrecio(marcadores);
        MarcadorPuesto primeroBarato = marcadores.get(0);
        for (MarcadorPuesto puesto : marcadores) {
            if (puesto.getPrecio().compareTo(menorPrecio) == 0) {
                primeroBarato = puesto;
            }
            Marker marker = new Marker(mapa);
            marker.setPosition(new GeoPoint(puesto.getLatitud(), puesto.getLongitud()));
            marker.setTitle(puesto.getNombreNegocio());
            marker.setSnippet(Formato.dinero(puesto.getPrecio().doubleValue()));
            marker.setOnMarkerClickListener((m, mapView) -> {
                mostrarTarjetaPuesto(puesto);
                return true;
            });
            mapa.getOverlays().add(marker);
        }

        mostrarTarjetaPuesto(primeroBarato);
        ajustarCamara(marcadores);
        mapa.invalidate();
    }

    private BigDecimal calcularMenorPrecio(List<MarcadorPuesto> marcadores) {
        BigDecimal min = marcadores.get(0).getPrecio();
        for (MarcadorPuesto p : marcadores) {
            if (p.getPrecio().compareTo(min) < 0) {
                min = p.getPrecio();
            }
        }
        return min;
    }

    private void mostrarTarjetaPuesto(MarcadorPuesto puesto) {
        seleccionado = puesto;
        cardMarcador.setVisibility(View.VISIBLE);
        cardNombre.setText(puesto.getNombreNegocio());
        boolean esMejor = menorPrecio != null && puesto.getPrecio().compareTo(menorPrecio) == 0;
        cardBadge.setVisibility(esMejor ? View.VISIBLE : View.GONE);

        String dir = puesto.getDireccion();
        String ref = (dir == null || dir.trim().isEmpty())
                ? getString(R.string.mapa_sin_referencia) : dir.trim();
        cardDetalle.setText(puesto.getNombreProducto() + " · " + ref);
        cardPrecio.setText(Formato.dinero(puesto.getPrecio().doubleValue()));
    }

    private void abrirRutaExterna() {
        if (seleccionado == null) {
            return;
        }
        String uriTexto = String.format(Locale.US, "geo:%.6f,%.6f?q=%.6f,%.6f(%s)",
                seleccionado.getLatitud(), seleccionado.getLongitud(),
                seleccionado.getLatitud(), seleccionado.getLongitud(),
                Uri.encode(seleccionado.getNombreNegocio()));
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(uriTexto)));
        } catch (ActivityNotFoundException e) {
            Toast.makeText(requireContext(), R.string.mapa_sin_referencia,
                    Toast.LENGTH_SHORT).show();
        }
    }

    private void volverACotizaciones() {
        Intent intent = new Intent(requireContext(), BusquedaActivity.class);
        intent.putExtra(BusquedaActivity.EXTRA_DESTINO, BusquedaActivity.DESTINO_BUSCAR);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        requireActivity().finish();
    }

    private void ajustarCamara(List<MarcadorPuesto> marcadores) {
        MapaBoundsCalculator.Limites limites = MapaBoundsCalculator.calcular(marcadores);
        if (limites == null) {
            return;
        }
        boolean spanNoNulo = limites.getNorte() > limites.getSur()
                || limites.getEste() > limites.getOeste();
        if (MapaBoundsCalculator.requiereBoundingBox(marcadores) && spanNoNulo) {
            BoundingBox caja = new BoundingBox(
                    limites.getNorte(),
                    limites.getEste(),
                    limites.getSur(),
                    limites.getOeste());
            mapa.post(() -> mapa.zoomToBoundingBox(caja, true, PADDING_BOUNDING_BOX));
            return;
        }
        MarcadorPuesto primero = marcadores.get(0);
        GeoPoint centro = new GeoPoint(primero.getLatitud(), primero.getLongitud());
        mapa.getController().setCenter(centro);
        mapa.getController().setZoom(ZOOM_UN_PUESTO);
    }
}
