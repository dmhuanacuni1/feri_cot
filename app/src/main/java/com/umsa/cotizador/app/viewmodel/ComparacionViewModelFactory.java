package com.umsa.cotizador.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.data.repository.ComparacionRepository;

/** Fábrica que inyecta ComparacionRepository en ComparacionViewModel. */
public final class ComparacionViewModelFactory implements ViewModelProvider.Factory {
    private final ComparacionRepository repositorio;

    /** Crea la fábrica con el repositorio ya construido. */
    public ComparacionViewModelFactory(ComparacionRepository repositorio) {
        this.repositorio = repositorio;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (ComparacionViewModel.class.isAssignableFrom(modelClass)) {
            return modelClass.cast(new ComparacionViewModel(repositorio));
        }
        throw new IllegalArgumentException("ViewModel no soportado: " + modelClass.getName());
    }
}
