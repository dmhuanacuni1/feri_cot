package com.umsa.cotizador.app.ui;

import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.umsa.cotizador.app.R;
import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.RepositorioCuenta;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.model.Negocio;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.util.Formato;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Panel real del vendedor: activa el rol, registra el negocio con ubicación en
 * OpenStreetMap y gestiona publicaciones con fotos en Supabase Storage.
 */
public final class SellerActivity extends AppCompatActivity {
    private static final double UYUSTUS_LAT = -16.4897;
    private static final double UYUSTUS_LNG = -68.1193;

    private final int GREEN = Color.rgb(15, 118, 110);
    private final int DARK = Color.rgb(8, 63, 59);
    private final int BG = Color.rgb(244, 247, 246);
    private final int INK = Color.rgb(31, 41, 55);

    private RepositorioCuenta cuenta;
    private LinearLayout page;
    private Negocio negocio;
    private double latPendiente = UYUSTUS_LAT;
    private double lngPendiente = UYUSTUS_LNG;
    private TextView textoCoordenadas;
    private EditText etReferenciaNegocio;
    private Button botonFotos;

    private final List<Uri> fotosPendientes = new ArrayList<>();

    private final ActivityResultLauncher<String> selectorFotos =
            registerForActivityResult(new ActivityResultContracts.GetMultipleContents(), uris -> {
                fotosPendientes.clear();
                if (uris != null) fotosPendientes.addAll(uris);
                if (botonFotos != null) {
                    botonFotos.setText(fotosPendientes.isEmpty()
                            ? "Seleccionar fotos"
                            : "Fotos seleccionadas: " + fotosPendientes.size());
                }
            });

    private final ActivityResultLauncher<Intent> selectorUbicacion =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), resultado -> {
                if (resultado.getResultCode() != RESULT_OK || resultado.getData() == null) return;
                latPendiente = resultado.getData().getDoubleExtra(
                        LocationPickerActivity.EXTRA_LATITUD, latPendiente);
                lngPendiente = resultado.getData().getDoubleExtra(
                        LocationPickerActivity.EXTRA_LONGITUD, lngPendiente);
                String direccion = resultado.getData().getStringExtra(LocationPickerActivity.EXTRA_DIRECCION);
                if (direccion != null && !direccion.trim().isEmpty() && etReferenciaNegocio != null) {
                    etReferenciaNegocio.setText(direccion.trim());
                }
                mostrarCoordenadas();
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        cuenta = new RepositorioCuenta(this);
        if (!SesionManager.estaAutenticado(this)) {
            Toast.makeText(this, "Inicia sesión para acceder al panel de vendedor.",
                    Toast.LENGTH_LONG).show();
            finish();
            return;
        }
        cargar();
    }

    // ------------------------------------------------------------------
    // Estado inicial y rol
    // ------------------------------------------------------------------
    private void cargar() {
        String rol = SesionManager.getRol(this);
        if ("Comprador".equals(rol)) {
            base("Quiero vender en Uyustus",
                    "Activa tu cuenta de vendedor para registrar tu puesto y publicar productos.");
            if (!SesionManager.hayJwt(this)) {
                card("Modo demostración", "Configura Auth0 en local.properties para publicar "
                        + "de verdad en Supabase.", null, null);
                secondary("Volver", this::finish);
                return;
            }
            card("Tu cuenta aún es de comprador",
                    "Al activarte podrás crear un negocio. El administrador revisará el puesto "
                            + "antes de mostrarlo al público.", null, null);
            button("Activar cuenta de vendedor", this::activarVendedor);
            secondary("Volver", this::finish);
            return;
        }
        if (!SesionManager.hayJwt(this)) {
            base("Panel del vendedor", "Modo demostración");
            card("Sin conexión a Supabase",
                    "El panel real necesita Auth0 y Supabase configurados en local.properties.",
                    null, null);
            secondary("Volver", this::finish);
            return;
        }
        cargarNegocio();
    }

    private void activarVendedor() {
        cuenta.activarVendedor(new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                Toast.makeText(SellerActivity.this, "Ya eres vendedor. Registra tu puesto.",
                        Toast.LENGTH_LONG).show();
                cargar();
            }

            @Override
            public void onError(String mensaje) {
                toast("No se pudo activar el rol: " + mensaje);
            }
        });
    }

    private void cargarNegocio() {
        base("Panel del vendedor", "Administra tu puesto y tus publicaciones.");
        page.addView(text("Cargando tu negocio…", 14, Color.GRAY, false));
        cuenta.miNegocio(new Callback<Negocio>() {
            @Override
            public void onExito(Negocio dato) {
                negocio = dato;
                if (dato == null) formularioNegocio(null);
                else cargarPublicaciones();
            }

            @Override
            public void onError(String mensaje) {
                base("Panel del vendedor", "No se pudo cargar tu negocio.");
                card("Error", mensaje, null, null);
                button("Reintentar", SellerActivity.this::cargar);
                secondary("Volver", SellerActivity.this::finish);
            }
        });
    }

    // ------------------------------------------------------------------
    // Negocio
    // ------------------------------------------------------------------
    private void formularioNegocio(Negocio actual) {
        if (actual != null) {
            latPendiente = actual.getLatitud();
            lngPendiente = actual.getLongitud();
        }
        base(actual == null ? "Registra tu puesto" : "Edita tu puesto",
                actual == null
                        ? "El administrador aprobará el negocio antes de mostrarlo al público."
                        : "Los cambios vuelven a revisión del administrador.");

        if (actual != null) {
            card("Estado actual", "El estado lo controla el administrador.", actual.getEstado(), null);
        }

        EditText nombre = campo("Nombre del puesto o negocio", InputType.TYPE_CLASS_TEXT);
        if (actual != null) nombre.setText(actual.getNombre());
        EditText descripcion = campo("Descripción breve", InputType.TYPE_CLASS_TEXT);
        if (actual != null) descripcion.setText(actual.getDescripcion());
        EditText referencia = campo("Referencia (pasillo, feria, calle)", InputType.TYPE_CLASS_TEXT);
        etReferenciaNegocio = referencia;
        if (actual != null) referencia.setText(actual.getReferencia());

        TextView etiqueta = text("Ubicación del puesto", 13, INK, true);
        LinearLayout.LayoutParams ep = params(-1, -2);
        ep.topMargin = dp(14);
        page.addView(etiqueta, ep);

        textoCoordenadas = text("", 13, Color.DKGRAY, false);
        page.addView(textoCoordenadas);
        mostrarCoordenadas();

        secondary("Elegir ubicación en el mapa", () -> {
            Intent intent = new Intent(this, LocationPickerActivity.class);
            intent.putExtra(LocationPickerActivity.EXTRA_LATITUD, latPendiente);
            intent.putExtra(LocationPickerActivity.EXTRA_LONGITUD, lngPendiente);
            selectorUbicacion.launch(intent);
        });

        button(actual == null ? "Enviar puesto para revisión" : "Guardar cambios", () -> {
            String n = nombre.getText().toString().trim();
            if (n.isEmpty()) {
                toast("Escribe el nombre del puesto.");
                return;
            }
            if (actual == null) {
                cuenta.crearNegocio(n, descripcion.getText().toString().trim(),
                        latPendiente, lngPendiente, referencia.getText().toString().trim(),
                        new Callback<Negocio>() {
                            @Override
                            public void onExito(Negocio creado) {
                                negocio = creado;
                                toast("Puesto enviado. Queda pendiente de aprobación.");
                                cargarPublicaciones();
                            }

                            @Override
                            public void onError(String mensaje) {
                                toast("No se pudo registrar el puesto: " + mensaje);
                            }
                        });
            } else {
                cuenta.actualizarNegocio(actual.getId(), n,
                        descripcion.getText().toString().trim(), latPendiente, lngPendiente,
                        referencia.getText().toString().trim(), new Callback<Void>() {
                            @Override
                            public void onExito(Void dato) {
                                toast("Puesto actualizado.");
                                cargarNegocio();
                            }

                            @Override
                            public void onError(String mensaje) {
                                toast("No se pudo actualizar: " + mensaje);
                            }
                        });
            }
        });
        secondary("Volver", this::cargar);
    }

    private void mostrarCoordenadas() {
        if (textoCoordenadas != null) {
            textoCoordenadas.setText(String.format(Locale.US,
                    "Latitud %.6f · Longitud %.6f", latPendiente, lngPendiente));
        }
    }

    // ------------------------------------------------------------------
    // Publicaciones
    // ------------------------------------------------------------------
    private void cargarPublicaciones() {
        base("Panel del vendedor", negocio == null ? "" : negocio.getNombre());
        card("Cargando publicaciones…", "", null, null);
        cuenta.misPublicaciones(new Callback<List<Publicacion>>() {
            @Override
            public void onExito(List<Publicacion> lista) {
                mostrarPublicaciones(lista);
            }

            @Override
            public void onError(String mensaje) {
                base("Panel del vendedor", negocio == null ? "" : negocio.getNombre());
                if (negocio != null) tarjetaNegocio();
                card("No se pudieron cargar las publicaciones", mensaje, null, null);
                button("Reintentar", SellerActivity.this::cargarPublicaciones);
                secondary("Volver al inicio", SellerActivity.this::finish);
            }
        });
    }

    private void mostrarPublicaciones(List<Publicacion> lista) {
        base("Panel del vendedor", negocio == null ? "" : negocio.getNombre());
        if (negocio != null) tarjetaNegocio();

        button("Agregar producto", () -> abrirFormularioProducto(null));
        gap(10);
        page.addView(text("MIS PUBLICACIONES (" + lista.size() + ")", 12, GREEN, true));

        if (lista.isEmpty()) {
            card("Aún no publicaste productos",
                    "Agrega tu primer producto con precio, características y fotos.", null, null);
        }
        for (Publicacion p : lista) {
            String detalle = (p.getCategoria().isEmpty() ? "Sin categoría" : p.getCategoria())
                    + " · Stock: " + p.getStock()
                    + (p.getCaracteristicas().isEmpty() ? "" : "\n" + p.getCaracteristicas())
                    + (p.getNumCalificaciones() == 0 ? ""
                    : String.format(Locale.US, "\n★ %.1f (%d)", p.getPromedioCalificacion(),
                    p.getNumCalificaciones()));
            card(p.getNombreProducto(), detalle,
                    Formato.dinero(p.getPrecio()) + (p.isVerificado() ? "  · Verificado" : ""),
                    null);
            secondary("Editar: " + p.getNombreProducto(), () -> abrirFormularioProducto(p));
            secondary("Eliminar: " + p.getNombreProducto(), () -> confirmarEliminar(p));
        }
        secondary("Editar datos del puesto",
                () -> formularioNegocio(negocio));
        secondary("Volver al inicio", this::finish);
    }

    private void tarjetaNegocio() {
        card("Mi puesto", "Estado: " + negocio.getEstado()
                        + "\nReferencia: " + negocio.getReferencia()
                        + String.format(Locale.US, "\nUbicación: %.6f, %.6f",
                        negocio.getLatitud(), negocio.getLongitud()),
                negocio.getEstado(), null);
    }

    private void confirmarEliminar(Publicacion publicacion) {
        new AlertDialog.Builder(this)
                .setTitle("Eliminar publicación")
                .setMessage("Se eliminará la publicación y sus fotos quedarán sin usar. ¿Continuar?")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Eliminar", (d, w) -> cuenta.eliminarPublicacion(
                        publicacion.getId(), new Callback<Void>() {
                            @Override
                            public void onExito(Void dato) {
                                toast("Publicación eliminada.");
                                cargarPublicaciones();
                            }

                            @Override
                            public void onError(String mensaje) {
                                toast("No se pudo eliminar: " + mensaje);
                            }
                        }))
                .show();
    }

    // ------------------------------------------------------------------
    // Formulario de producto
    // ------------------------------------------------------------------
    private void abrirFormularioProducto(Publicacion anterior) {
        fotosPendientes.clear();
        ScrollView scroll = new ScrollView(this);
        LinearLayout caja = new LinearLayout(this);
        caja.setOrientation(LinearLayout.VERTICAL);
        caja.setPadding(dp(18), dp(8), dp(18), dp(8));
        scroll.addView(caja);

        EditText nombre = dialogoCampo(caja, "Nombre del producto", InputType.TYPE_CLASS_TEXT);
        EditText categoria = dialogoCampo(caja, "Categoría (ej. Ferretería)",
                InputType.TYPE_CLASS_TEXT);
        EditText descripcion = dialogoCampo(caja, "Descripción",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        EditText caracteristicas = dialogoCampo(caja, "Características (una por línea)",
                InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE);
        EditText precio = dialogoCampo(caja, "Precio en Bs",
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_DECIMAL);
        EditText stock = dialogoCampo(caja, "Stock disponible",
                InputType.TYPE_CLASS_NUMBER);

        if (anterior != null) {
            nombre.setText(anterior.getNombreProducto());
            categoria.setText(anterior.getCategoria());
            descripcion.setText(anterior.getDescripcionProducto());
            caracteristicas.setText(anterior.getCaracteristicas().replace(" · ", "\n"));
            precio.setText(String.format(Locale.US, "%.2f", anterior.getPrecio()));
            stock.setText(String.valueOf(anterior.getStock()));
        } else {
            stock.setText("1");
        }

        botonFotos = new Button(this);
        botonFotos.setText("Seleccionar fotos");
        botonFotos.setAllCaps(false);
        botonFotos.setOnClickListener(v -> selectorFotos.launch("image/*"));
        caja.addView(botonFotos);
        TextView notaFotos = new TextView(this);
        notaFotos.setText(anterior == null
                ? "Opcional. Se guardan en Supabase Storage."
                : "Si eliges fotos nuevas, reemplazan a las anteriores.");
        notaFotos.setTextSize(12);
        notaFotos.setTextColor(Color.GRAY);
        caja.addView(notaFotos);

        AlertDialog dialogo = new AlertDialog.Builder(this)
                .setTitle(anterior == null ? "Nuevo producto" : "Editar producto")
                .setView(scroll)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Guardar", null)
                .create();
        dialogo.setOnShowListener(d -> dialogo.getButton(AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(v -> guardarProducto(dialogo, anterior, nombre, categoria,
                        descripcion, caracteristicas, precio, stock)));
        dialogo.show();
    }

    private void guardarProducto(AlertDialog dialogo, Publicacion anterior, EditText nombre,
                                 EditText categoria, EditText descripcion,
                                 EditText caracteristicas, EditText precio, EditText stock) {
        String n = nombre.getText().toString().trim();
        if (n.isEmpty()) {
            toast("Escribe el nombre del producto.");
            return;
        }
        double valor;
        int unidades;
        try {
            valor = Double.parseDouble(precio.getText().toString().trim());
            unidades = Integer.parseInt(stock.getText().toString().trim());
        } catch (NumberFormatException e) {
            toast("Ingresa un precio y un stock válidos.");
            return;
        }
        if (valor <= 0) {
            toast("El precio debe ser mayor que cero.");
            return;
        }
        String desc = descripcion.getText().toString().trim();
        String carac = caracteristicas.getText().toString().trim();
        String cat = categoria.getText().toString().trim();

        cuenta.obtenerOCrearCategoria(cat, new Callback<String>() {
            @Override
            public void onExito(String idCategoria) {
                if (anterior == null) {
                    cuenta.crearPublicacion(negocio.getId(), idCategoria, n, desc, carac,
                            valor, unidades, new Callback<RepositorioCuenta.Creada>() {
                                @Override
                                public void onExito(RepositorioCuenta.Creada creada) {
                                    dialogo.dismiss();
                                    subirFotos(creada.getIdProducto(), 0, () -> {
                                        toast("Producto publicado.");
                                        cargarPublicaciones();
                                    });
                                }

                                @Override
                                public void onError(String mensaje) {
                                    toast("No se pudo publicar: " + mensaje);
                                }
                            });
                } else {
                    cuenta.actualizarPublicacion(anterior.getIdProducto(), anterior.getId(),
                            idCategoria, n, desc, carac, valor, unidades,
                            new Callback<Void>() {
                                @Override
                                public void onExito(Void dato) {
                                    dialogo.dismiss();
                                    reemplazarFotos(anterior.getIdProducto(), () -> {
                                        toast("Producto actualizado.");
                                        cargarPublicaciones();
                                    });
                                }

                                @Override
                                public void onError(String mensaje) {
                                    toast("No se pudo actualizar: " + mensaje);
                                }
                            });
                }
            }

            @Override
            public void onError(String mensaje) {
                toast("No se pudo resolver la categoría: " + mensaje);
            }
        });
    }

    /** Si el vendedor eligió fotos nuevas, reemplaza las anteriores del producto. */
    private void reemplazarFotos(String idProducto, Runnable alTerminar) {
        if (fotosPendientes.isEmpty()) {
            alTerminar.run();
            return;
        }
        cuenta.eliminarFotos(idProducto, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                subirFotos(idProducto, 0, alTerminar);
            }

            @Override
            public void onError(String mensaje) {
                toast("No se pudieron borrar las fotos anteriores: " + mensaje);
                subirFotos(idProducto, 0, alTerminar);
            }
        });
    }

    /** Sube las fotos elegidas una por una; si una falla, continúa con las demás. */
    private void subirFotos(String idProducto, int indice, Runnable alTerminar) {
        if (indice >= fotosPendientes.size()) {
            fotosPendientes.clear();
            alTerminar.run();
            return;
        }
        Uri uri = fotosPendientes.get(indice);
        byte[] bytes = leerBytes(uri);
        if (bytes == null) {
            toast("No se pudo leer una foto; se omite.");
            subirFotos(idProducto, indice + 1, alTerminar);
            return;
        }
        // Las fotos se normalizan a JPEG antes de subirlas.
        cuenta.subirFoto(idProducto, bytes, "image/jpeg", indice, new Callback<String>() {
            @Override
            public void onExito(String url) {
                subirFotos(idProducto, indice + 1, alTerminar);
            }

            @Override
            public void onError(String mensaje) {
                toast("Una foto no se subió: " + mensaje);
                subirFotos(idProducto, indice + 1, alTerminar);
            }
        });
    }

    /**
     * Lee la imagen, la reduce a un máximo de 1600 px y la comprime en JPEG para
     * que quede por debajo del límite de 5 MB que acepta Storage.
     */
    private byte[] leerBytes(Uri uri) {
        try {
            BitmapFactory.Options limites = new BitmapFactory.Options();
            limites.inJustDecodeBounds = true;
            try (InputStream entrada = getContentResolver().openInputStream(uri)) {
                BitmapFactory.decodeStream(entrada, null, limites);
            }
            if (limites.outWidth <= 0 || limites.outHeight <= 0) return leerBytesCrudos(uri);

            int mayor = Math.max(limites.outWidth, limites.outHeight);
            int muestra = 1;
            while (mayor / muestra > 1600) muestra *= 2;

            BitmapFactory.Options opciones = new BitmapFactory.Options();
            opciones.inSampleSize = muestra;
            Bitmap mapa;
            try (InputStream entrada = getContentResolver().openInputStream(uri)) {
                mapa = BitmapFactory.decodeStream(entrada, null, opciones);
            }
            if (mapa == null) return leerBytesCrudos(uri);

            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            mapa.compress(Bitmap.CompressFormat.JPEG, 85, salida);
            mapa.recycle();
            byte[] comprimida = salida.toByteArray();
            return comprimida.length == 0 ? leerBytesCrudos(uri) : comprimida;
        } catch (Exception e) {
            return leerBytesCrudos(uri);
        }
    }

    private byte[] leerBytesCrudos(Uri uri) {
        try (InputStream entrada = getContentResolver().openInputStream(uri)) {
            if (entrada == null) return null;
            ByteArrayOutputStream salida = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int leidos;
            while ((leidos = entrada.read(buffer)) > 0) salida.write(buffer, 0, leidos);
            return salida.toByteArray();
        } catch (Exception e) {
            return null;
        }
    }

    // ------------------------------------------------------------------
    // UI
    // ------------------------------------------------------------------
    private void base(String title, String subtitle) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(20), dp(18), dp(20), dp(28));
        page.setBackgroundColor(BG);
        scroll.addView(page);
        setContentView(scroll);

        page.addView(text("UYUSTUS  •  VENDEDOR", 12, GREEN, true));
        TextView heading = text(title, 25, DARK, true);
        LinearLayout.LayoutParams hp = params(-1, -2);
        hp.topMargin = dp(8);
        page.addView(heading, hp);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = text(subtitle, 14, Color.GRAY, false);
            LinearLayout.LayoutParams sp = params(-1, -2);
            sp.topMargin = dp(4);
            sp.bottomMargin = dp(12);
            page.addView(sub, sp);
        }
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(null, Typeface.BOLD);
        t.setGravity(Gravity.CENTER_VERTICAL);
        return t;
    }

    private LinearLayout.LayoutParams params(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density + 0.5f); }

    private GradientDrawable shape(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(dp(radius));
        return d;
    }

    private void gap(int h) {
        View v = new View(this);
        page.addView(v, params(1, dp(h)));
    }

    private void button(String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(Color.WHITE);
        b.setAllCaps(false);
        b.setTextSize(15);
        b.setTypeface(null, Typeface.BOLD);
        b.setBackground(shape(GREEN, 14));
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = params(-1, dp(50));
        p.topMargin = dp(9);
        page.addView(b, p);
    }

    private void secondary(String label, Runnable action) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextColor(GREEN);
        b.setAllCaps(false);
        b.setTextSize(14);
        b.setBackground(shape(Color.WHITE, 14));
        b.setOnClickListener(v -> action.run());
        LinearLayout.LayoutParams p = params(-1, dp(48));
        p.topMargin = dp(8);
        page.addView(b, p);
    }

    private void card(String title, String detail, String foot, Runnable action) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(16), dp(14), dp(16), dp(14));
        c.setBackground(shape(Color.WHITE, 16));
        LinearLayout.LayoutParams cp = params(-1, -2);
        cp.topMargin = dp(10);
        page.addView(c, cp);
        c.addView(text(title, 17, INK, true));
        if (detail != null && !detail.isEmpty()) {
            TextView d = text(detail, 13, Color.DKGRAY, false);
            LinearLayout.LayoutParams x = params(-1, -2);
            x.topMargin = dp(6);
            c.addView(d, x);
        }
        if (foot != null && !foot.isEmpty()) {
            TextView f = text(foot, 13, GREEN, true);
            LinearLayout.LayoutParams x = params(-1, -2);
            x.topMargin = dp(8);
            c.addView(f, x);
        }
        if (action != null) c.setOnClickListener(v -> action.run());
    }

    private EditText campo(String hint, int inputType) {
        EditText e = new EditText(this);
        e.setSingleLine((inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0);
        e.setTextSize(15);
        e.setTextColor(INK);
        e.setHint(hint);
        e.setInputType(inputType);
        e.setPadding(dp(14), dp(10), dp(14), dp(10));
        e.setBackground(shape(Color.WHITE, 12));
        LinearLayout.LayoutParams p = params(-1, (inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0
                ? dp(52) : dp(84));
        p.topMargin = dp(8);
        page.addView(e, p);
        return e;
    }

    private EditText dialogoCampo(LinearLayout caja, String hint, int inputType) {
        EditText e = new EditText(this);
        e.setSingleLine((inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) == 0);
        e.setTextSize(15);
        e.setHint(hint);
        e.setInputType(inputType);
        caja.addView(e);
        return e;
    }

    private void toast(String mensaje) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }
}
