package com.umsa.cotizador.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.data.repository.UsuarioRepository;

/** Fábrica que inyecta el repositorio en UsuarioViewModel. */
public final class UsuarioViewModelFactory implements ViewModelProvider.Factory {
    private final UsuarioRepository repositorio;

    /** Crea la fábrica con el repositorio ya construido. */
    public UsuarioViewModelFactory(UsuarioRepository repositorio) {
        this.repositorio = repositorio;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (UsuarioViewModel.class.isAssignableFrom(modelClass)) {
            return modelClass.cast(new UsuarioViewModel(repositorio));
        }
        throw new IllegalArgumentException("ViewModel no soportado: " + modelClass.getName());
    }
}
