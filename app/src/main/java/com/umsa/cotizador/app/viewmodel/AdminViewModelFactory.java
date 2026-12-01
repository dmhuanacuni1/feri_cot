package com.umsa.cotizador.app.viewmodel;

import androidx.annotation.NonNull;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.umsa.cotizador.app.data.repository.AdminRepository;

/** Fábrica que inyecta AdminRepository en AdminViewModel. */
public final class AdminViewModelFactory implements ViewModelProvider.Factory {
    private final AdminRepository repositorio;

    /** Crea la fábrica con el repositorio ya construido. */
    public AdminViewModelFactory(AdminRepository repositorio) {
        this.repositorio = repositorio;
    }

    @NonNull
    @Override
    public <T extends ViewModel> T create(@NonNull Class<T> modelClass) {
        if (AdminViewModel.class.isAssignableFrom(modelClass)) {
            return modelClass.cast(new AdminViewModel(repositorio));
        }
        throw new IllegalArgumentException("ViewModel no soportado: " + modelClass.getName());
    }
}
