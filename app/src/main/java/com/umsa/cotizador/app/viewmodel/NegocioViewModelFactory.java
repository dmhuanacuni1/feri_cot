package com.umsa.cotizador.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.data.repository.NegocioRepository;

/** Fábrica que inyecta el repositorio de negocios en NegocioViewModel. */
public final class NegocioViewModelFactory implements ViewModelProvider.Factory {
    private final NegocioRepository repositorio;

    /** Crea la fábrica con el repositorio ya construido. */
    public NegocioViewModelFactory(NegocioRepository repositorio) {
        this.repositorio = repositorio;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (NegocioViewModel.class.isAssignableFrom(modelClass)) {
            return modelClass.cast(new NegocioViewModel(repositorio));
        }
        throw new IllegalArgumentException("ViewModel no soportado: " + modelClass.getName());
    }
}
