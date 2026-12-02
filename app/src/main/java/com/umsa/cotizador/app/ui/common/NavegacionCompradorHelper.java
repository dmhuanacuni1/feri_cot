package com.umsa.cotizador.app.ui.common;

import android.app.Activity;
import android.content.Intent;

import androidx.annotation.IdRes;
import androidx.annotation.NonNull;

import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.ui.auth.AuthActivity;
import com.umsa.cotizador.app.ui.catalogo.BusquedaActivity;
import com.umsa.cotizador.app.ui.lista_deseos.ListaDeseosActivity;
import com.umsa.cotizador.app.ui.mapa.MapaActivity;

/**
 * Conecta la barra inferior de cinco destinos del comprador (Inicio, Buscar,
 * Mapa, Deseos y Perfil) entre las distintas Activities sin duplicar lógica.
 */
public final class NavegacionCompradorHelper {
    private NavegacionCompradorHelper() {
        // Utilitario.
    }

    /** Configura el destino activo y la navegación al cambiar de pestaña. */
    public static void configurar(@NonNull Activity actividad,
                                  @NonNull BottomNavigationView barra,
                                  @IdRes int itemActual,
                                  @NonNull Runnable alSeleccionarInicio,
                                  @NonNull Runnable alSeleccionarBuscar) {
        barra.setSelectedItemId(itemActual);
        barra.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            if (id == itemActual) {
                return true;
            }
            if (id == R.id.nav_inicio) {
                alSeleccionarInicio.run();
                return true;
            }
            if (id == R.id.nav_buscar) {
                alSeleccionarBuscar.run();
                return true;
            }
            if (id == R.id.nav_mapa) {
                Intent intent = new Intent(actividad, MapaActivity.class);
                actividad.startActivity(intent);
                if (!(actividad instanceof BusquedaActivity)) {
                    actividad.finish();
                }
                return true;
            }
            if (id == R.id.nav_deseos) {
                Intent intent = new Intent(actividad, ListaDeseosActivity.class);
                actividad.startActivity(intent);
                if (!(actividad instanceof BusquedaActivity)) {
                    actividad.finish();
                }
                return true;
            }
            if (id == R.id.nav_perfil) {
                Intent intent = new Intent(actividad, AuthActivity.class);
                actividad.startActivity(intent);
                return false;
            }
            return false;
        });
    }

    /** Atajo estándar para Activities secundarias (Mapa, Deseos, Auth). */
    public static void configurarSecundaria(@NonNull Activity actividad,
                                            @NonNull BottomNavigationView barra,
                                            @IdRes int itemActual) {
        configurar(
                actividad,
                barra,
                itemActual,
                () -> abrirPortal(actividad, BusquedaActivity.DESTINO_INICIO),
                () -> abrirPortal(actividad, BusquedaActivity.DESTINO_BUSCAR));
    }

    private static void abrirPortal(Activity actividad, String destino) {
        Intent intent = new Intent(actividad, BusquedaActivity.class);
        intent.putExtra(BusquedaActivity.EXTRA_DESTINO, destino);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        actividad.startActivity(intent);
        actividad.finish();
    }
}
