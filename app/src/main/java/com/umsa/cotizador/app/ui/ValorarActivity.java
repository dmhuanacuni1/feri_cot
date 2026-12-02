package com.umsa.cotizador.app.ui;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RatingBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.RepositorioCuenta;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.model.Comentario;
import com.umsa.cotizador.app.model.Usuario;

import java.util.List;

/**
 * Comprador autenticado: califica de 1 a 5 una sola vez por producto, comenta
 * sobre precio/existencia/veracidad y puede reportar el puesto.
 */
public final class ValorarActivity extends AppCompatActivity {
    public static final String EXTRA_ID_PRODUCTO = "id_producto";
    public static final String EXTRA_ID_PUBLICACION = "id_publicacion";
    public static final String EXTRA_ID_NEGOCIO = "id_negocio";
    public static final String EXTRA_NOMBRE_PRODUCTO = "nombre_producto";
    public static final String EXTRA_NOMBRE_NEGOCIO = "nombre_negocio";

    private static final int REQ_LOGIN = 71;
    private static final String[] TIPOS = {"PRECIO", "EXISTENCIA", "VERACIDAD"};
    private static final String[] ETIQUETAS = {"Precio", "Existencia", "Veracidad"};

    private final int GREEN = Color.rgb(15, 118, 110);
    private final int DARK = Color.rgb(8, 63, 59);
    private final int BG = Color.rgb(244, 247, 246);
    private final int INK = Color.rgb(31, 41, 55);

    private RepositorioCuenta cuenta;
    private LinearLayout page;
    private LinearLayout contenedorComentarios;
    private RatingBar calificacion;
    private Spinner tipo;
    private EditText comentario;

    private String idProducto = "";
    private String idPublicacion = "";
    private String idNegocio = "";
    private String nombreProducto = "";
    private String nombreNegocio = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        cuenta = new RepositorioCuenta(this);
        Intent intent = getIntent();
        idProducto = intent.getStringExtra(EXTRA_ID_PRODUCTO);
        idPublicacion = intent.getStringExtra(EXTRA_ID_PUBLICACION);
        idNegocio = intent.getStringExtra(EXTRA_ID_NEGOCIO);
        nombreProducto = intent.getStringExtra(EXTRA_NOMBRE_PRODUCTO);
        nombreNegocio = intent.getStringExtra(EXTRA_NOMBRE_NEGOCIO);
        if (idProducto == null) idProducto = "";
        if (idPublicacion == null) idPublicacion = "";
        if (idNegocio == null) idNegocio = "";
        if (nombreProducto == null) nombreProducto = "";
        if (nombreNegocio == null) nombreNegocio = "";

        if (!SesionManager.estaAutenticado(this)) mostrarLogin();
        else prepararCuenta();
    }

    private void mostrarLogin() {
        base("Valora este producto", nombreProducto);
        card("Inicia sesión para participar",
                "Solo los compradores autenticados pueden calificar, comentar y reportar. "
                        + "Tu búsqueda y tu lista de deseos siguen disponibles sin cuenta.", null, null);
        button("Iniciar sesión", () -> startActivityForResult(
                new Intent(this, LoginActivity.class), REQ_LOGIN));
        secondary("Ahora no", this::finish);
    }

    private void prepararCuenta() {
        if (!SesionManager.hayJwt(this)) {
            base("Valora este producto", nombreProducto);
            card("Modo demostración",
                    "Configura Auth0 y Supabase para calificar y comentar de verdad.", null, null);
            secondary("Volver", this::finish);
            return;
        }
        if (SesionManager.getIdUsuario(this).isEmpty()) {
            base("Sincronizando tu cuenta…", nombreProducto);
            page.addView(text("Un momento…", 14, Color.GRAY, false));
            cuenta.sincronizarUsuario(new Callback<Usuario>() {
                @Override
                public void onExito(Usuario usuario) {
                    formulario();
                }

                @Override
                public void onError(String mensaje) {
                    base("No se pudo sincronizar tu cuenta", nombreProducto);
                    card("Error", mensaje, null, null);
                    button("Reintentar", ValorarActivity.this::prepararCuenta);
                    secondary("Volver", ValorarActivity.this::finish);
                }
            });
            return;
        }
        formulario();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_LOGIN && resultCode == RESULT_OK) prepararCuenta();
    }

    // ------------------------------------------------------------------
    // Formulario
    // ------------------------------------------------------------------
    private void formulario() {
        base("Valora y comenta", nombreNegocio);
        card(nombreProducto,
                "Califica de 1 a 5. Solo se guarda una calificación por producto; "
                        + "si vuelves a calificar, se actualiza la anterior.", null, null);

        LinearLayout.LayoutParams ep = params(-1, -2);
        ep.topMargin = dp(12);
        page.addView(text("Tu calificación", 14, INK, true), ep);

        calificacion = new RatingBar(this);
        calificacion.setNumStars(5);
        calificacion.setStepSize(1);
        calificacion.setRating(0);
        LinearLayout.LayoutParams rp = params(-2, -2);
        rp.topMargin = dp(4);
        page.addView(calificacion, rp);

        LinearLayout.LayoutParams tp = params(-1, -2);
        tp.topMargin = dp(12);
        page.addView(text("¿Sobre qué comentas?", 14, INK, true), tp);
        tipo = new Spinner(this);
        ArrayAdapter<String> adaptador = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item, ETIQUETAS);
        adaptador.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        tipo.setAdapter(adaptador);
        page.addView(tipo, params(-1, -2));

        comentario = new EditText(this);
        comentario.setHint("Ej. El precio publicado coincide con el del puesto");
        comentario.setMinLines(3);
        comentario.setGravity(Gravity.TOP);
        comentario.setTextSize(15);
        comentario.setTextColor(INK);
        comentario.setPadding(dp(14), dp(10), dp(14), dp(10));
        comentario.setBackground(shape(Color.WHITE, 12));
        LinearLayout.LayoutParams cp = params(-1, dp(96));
        cp.topMargin = dp(8);
        page.addView(comentario, cp);

        button("Guardar calificación y comentario", this::guardar);
        secondary("Reportar este puesto", this::reportar);

        LinearLayout.LayoutParams sp = params(-1, -2);
        sp.topMargin = dp(18);
        page.addView(text("COMENTARIOS DE COMPRADORES", 12, GREEN, true), sp);

        contenedorComentarios = new LinearLayout(this);
        contenedorComentarios.setOrientation(LinearLayout.VERTICAL);
        page.addView(contenedorComentarios);

        secondary("Volver", this::finish);

        cargarCalificacion();
        cargarComentarios();
    }

    private void cargarCalificacion() {
        cuenta.miCalificacion(idProducto, new Callback<Integer>() {
            @Override
            public void onExito(Integer puntaje) {
                if (calificacion != null && puntaje != null) calificacion.setRating(puntaje);
            }

            @Override
            public void onError(String mensaje) {
                // No es crítico para el formulario.
            }
        });
    }

    private void cargarComentarios() {
        if (contenedorComentarios == null) return;
        contenedorComentarios.removeAllViews();
        cuenta.comentariosDeProducto(idProducto, new Callback<List<Comentario>>() {
            @Override
            public void onExito(List<Comentario> lista) {
                if (contenedorComentarios == null) return;
                contenedorComentarios.removeAllViews();
                if (lista.isEmpty()) {
                    contenedorComentarios.addView(text("Todavía no hay comentarios.",
                            13, Color.GRAY, false));
                    return;
                }
                for (Comentario c : lista) {
                    LinearLayout caja = new LinearLayout(ValorarActivity.this);
                    caja.setOrientation(LinearLayout.VERTICAL);
                    caja.setPadding(dp(12), dp(8), dp(12), dp(8));
                    caja.setBackground(shape(Color.WHITE, 10));
                    LinearLayout.LayoutParams lp = params(-1, -2);
                    lp.topMargin = dp(6);
                    contenedorComentarios.addView(caja, lp);
                    caja.addView(text(c.getTipo() + " · " + c.getFecha(), 11, GREEN, true));
                    caja.addView(text(c.getTexto(), 13, INK, false));
                }
            }

            @Override
            public void onError(String mensaje) {
                if (contenedorComentarios == null) return;
                contenedorComentarios.removeAllViews();
                contenedorComentarios.addView(text("No se pudieron cargar los comentarios.",
                        13, Color.GRAY, false));
            }
        });
    }

    private void guardar() {
        int puntaje = calificacion == null ? 0 : Math.round(calificacion.getRating());
        if (puntaje < 1 || puntaje > 5) {
            toast("Selecciona de 1 a 5 estrellas.");
            return;
        }
        String texto = comentario == null ? "" : comentario.getText().toString().trim();
        String tipoElegido = TIPOS[Math.max(0, tipo.getSelectedItemPosition())];

        cuenta.calificar(idProducto, puntaje, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                if (texto.isEmpty()) {
                    toast("Calificación guardada.");
                    formulario();
                    return;
                }
                cuenta.comentar(idProducto, idPublicacion, texto, tipoElegido,
                        new Callback<Void>() {
                            @Override
                            public void onExito(Void ignorado) {
                                toast("Calificación y comentario guardados.");
                                formulario();
                            }

                            @Override
                            public void onError(String mensaje) {
                                toast("La calificación se guardó, pero el comentario falló: "
                                        + mensaje);
                            }
                        });
            }

            @Override
            public void onError(String mensaje) {
                toast("No se pudo calificar: " + mensaje);
            }
        });
    }

    private void reportar() {
        if (idNegocio.isEmpty()) {
            toast("Este puesto no tiene identificador para reportar.");
            return;
        }
        EditText motivo = new EditText(this);
        motivo.setHint("Describe el problema (precio falso, puesto inexistente, etc.)");
        motivo.setMinLines(3);
        motivo.setGravity(Gravity.TOP);
        new AlertDialog.Builder(this)
                .setTitle("Reportar puesto")
                .setMessage("El administrador revisará el reporte.")
                .setView(motivo)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Enviar", (d, w) -> {
                    String texto = motivo.getText().toString().trim();
                    if (texto.isEmpty()) {
                        toast("Escribe el motivo del reporte.");
                        return;
                    }
                    cuenta.reportar(idNegocio, texto, new Callback<Void>() {
                        @Override
                        public void onExito(Void dato) {
                            toast("Reporte enviado al administrador.");
                        }

                        @Override
                        public void onError(String mensaje) {
                            toast("No se pudo enviar el reporte: " + mensaje);
                        }
                    });
                })
                .show();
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

        page.addView(text("UYUSTUS  •  OPINIÓN", 12, GREEN, true));
        TextView heading = text(title, 25, DARK, true);
        LinearLayout.LayoutParams hp = params(-1, -2);
        hp.topMargin = dp(8);
        page.addView(heading, hp);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = text(subtitle, 14, Color.GRAY, false);
            LinearLayout.LayoutParams sp = params(-1, -2);
            sp.topMargin = dp(4);
            sp.bottomMargin = dp(10);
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
        c.addView(text(title, 16, INK, true));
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

    private void toast(String mensaje) {
        Toast.makeText(this, mensaje, Toast.LENGTH_LONG).show();
    }
}
