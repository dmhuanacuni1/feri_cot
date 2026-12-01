package com.umsa.cotizador.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.data.repository.BusquedaRepository;

/** Fábrica que inyecta BusquedaRepository en BusquedaViewModel. */
public final class BusquedaViewModelFactory implements ViewModelProvider.Factory {
    private final BusquedaRepository repositorio;

    /** Crea la fábrica con el repositorio de búsqueda ya construido. */
    public BusquedaViewModelFactory(BusquedaRepository repositorio) {
        this.repositorio = repositorio;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (BusquedaViewModel.class.isAssignableFrom(modelClass)) {
            return modelClass.cast(new BusquedaViewModel(repositorio));
        }
        throw new IllegalArgumentException("ViewModel no soportado: " + modelClass.getName());
    }
}
