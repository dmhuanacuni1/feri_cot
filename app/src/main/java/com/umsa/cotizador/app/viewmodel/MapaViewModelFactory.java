package com.umsa.cotizador.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.data.repository.MapaRepository;

/** Fábrica que inyecta MapaRepository en MapaViewModel. */
public final class MapaViewModelFactory implements ViewModelProvider.Factory {
    private final MapaRepository repositorio;

    /** Crea la fábrica con el repositorio del mapa ya construido. */
    public MapaViewModelFactory(MapaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (MapaViewModel.class.isAssignableFrom(modelClass)) {
            return modelClass.cast(new MapaViewModel(repositorio));
        }
        throw new IllegalArgumentException("ViewModel no soportado: " + modelClass.getName());
    }
}
