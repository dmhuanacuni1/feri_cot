package com.umsa.cotizador.app.ui.mapa;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.Fragment;

import com.umsa.cotizador.app.BuildConfig;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.model.MarcadorPuesto;
import com.umsa.cotizador.app.ui.lista_deseos.ListaDeseosActivity;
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
import java.util.List;

/**
 * Muestra en OpenStreetMap solo los negocios que ofrecen el producto consultado,
 * ajusta la cámara para abarcar todos los marcadores y permite agregar a la Lista de Deseos.
 */
public final class MapaPuestosFragment extends Fragment {
    private static final double ZOOM_UN_PUESTO = 16.5;
    private static final int PADDING_BOUNDING_BOX = 96;

    private MapaViewModel viewModel;
    private ListaDeseosViewModel listaDeseosViewModel;
    private MapView mapa;
    private TextView subtitulo;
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
            titulo.setText(nombreProducto);
        }
        subtitulo = vista.findViewById(R.id.tvSubtituloMapaPuestos);
        ProgressBar progreso = vista.findViewById(R.id.pbMapaPuestos);

        mapa = vista.findViewById(R.id.mvPuestos);
        mapa.setTileSource(TileSourceFactory.MAPNIK);
        mapa.setMultiTouchControls(true);
        mapa.getController().setZoom(ZOOM_UN_PUESTO);

        vista.findViewById(R.id.btnVerDeseosMapa).setOnClickListener(v ->
                startActivity(new Intent(requireContext(), ListaDeseosActivity.class)));
        vista.findViewById(R.id.btnCerrarMapa).setOnClickListener(v -> actividad.finish());

        viewModel.getCargando().observe(getViewLifecycleOwner(), activo ->
                progreso.setVisibility(Boolean.TRUE.equals(activo) ? View.VISIBLE : View.GONE));
        viewModel.getMarcadores().observe(getViewLifecycleOwner(),
                datos -> dibujarMarcadores(datos));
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

    private void dibujarMarcadores(List<MarcadorPuesto> marcadores) {
        if (mapa == null) {
            return;
        }
        mapa.getOverlays().clear();
        if (marcadores == null || marcadores.isEmpty()) {
            boolean cargando = Boolean.TRUE.equals(viewModel.getCargando().getValue());
            if (!cargando) {
                subtitulo.setText(R.string.mapa_vacio);
            }
            mapa.invalidate();
            return;
        }

        String productoEtiqueta = nombreProducto.isEmpty()
                ? marcadores.get(0).getNombreProducto() : nombreProducto;
        subtitulo.setText(getString(R.string.mapa_puestos_encontrados,
                marcadores.size(), productoEtiqueta));

        for (MarcadorPuesto puesto : marcadores) {
            Marker marker = new Marker(mapa);
            marker.setPosition(new GeoPoint(puesto.getLatitud(), puesto.getLongitud()));
            marker.setTitle(puesto.getNombreNegocio());
            marker.setSnippet(Formato.dinero(puesto.getPrecio().doubleValue()));
            marker.setOnMarkerClickListener((m, mapView) -> {
                mostrarDialogoMarcador(puesto);
                return true;
            });
            mapa.getOverlays().add(marker);
        }

        ajustarCamara(marcadores);
        mapa.invalidate();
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

    private void mostrarDialogoMarcador(MarcadorPuesto puesto) {
        String direccion = puesto.getDireccion();
        String referencia = direccion == null || direccion.trim().isEmpty()
                ? getString(R.string.mapa_sin_referencia)
                : direccion.trim();
        new AlertDialog.Builder(requireContext())
                .setTitle(puesto.getNombreNegocio())
                .setMessage(getString(
                        R.string.mapa_detalle_marcador,
                        puesto.getNombreProducto(),
                        Formato.dinero(puesto.getPrecio().doubleValue()),
                        referencia))
                .setNegativeButton(R.string.mapa_cerrar, null)
                .setPositiveButton(R.string.mapa_agregar_deseo,
                        (dialog, which) -> listaDeseosViewModel.agregar(puesto.getPublicacion()))
                .show();
    }
}
