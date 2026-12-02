package com.umsa.cotizador.app;

import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.umsa.cotizador.app.auth.AuthManager;
import com.umsa.cotizador.app.data.RepositorioCuenta;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.model.Usuario;
import com.umsa.cotizador.app.ui.AdminActivity;
import com.umsa.cotizador.app.ui.LoginActivity;
import com.umsa.cotizador.app.ui.SearchActivity;
import com.umsa.cotizador.app.ui.SellerActivity;
import com.umsa.cotizador.app.ui.WishlistActivity;

/** Portada: acceso libre al buscador y accesos según el rol real del usuario. */
public final class MainActivity extends AppCompatActivity {
    private static final int REQ_LOGIN = 51;
    private final int GREEN = Color.rgb(15, 118, 110);
    private final int DARK = Color.rgb(8, 63, 59);
    private final int BG = Color.rgb(244, 247, 246);
    private final int INK = Color.rgb(31, 41, 55);

    private LinearLayout page;
    private RepositorioCuenta cuenta;
    private boolean sincronizando;

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(DARK);
        getWindow().setNavigationBarColor(DARK);
        cuenta = new RepositorioCuenta(this);
        showHome();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (sincronizando) return;
        // Se resincroniza siempre para reflejar cambios de rol hechos por un admin
        // (por ejemplo, un ascenso a Administrador desde Supabase o desde el panel).
        if (SesionManager.hayJwt(this)) sincronizarCuenta(false);
    }

    /** Crea/actualiza public.usuarios y trae el rol efectivo (Comprador/Vendedor/Administrador). */
    private void sincronizarCuenta(boolean mostrarMensaje) {
        sincronizando = true;
        cuenta.sincronizarUsuario(new com.umsa.cotizador.app.data.Callback<Usuario>() {
            @Override
            public void onExito(Usuario usuario) {
                sincronizando = false;
                if (mostrarMensaje) {
                    Toast.makeText(MainActivity.this, "Sesión sincronizada como " + usuario.getRol(),
                            Toast.LENGTH_SHORT).show();
                }
                showHome();
            }

            @Override
            public void onError(String mensaje) {
                sincronizando = false;
                if (mostrarMensaje) {
                    Toast.makeText(MainActivity.this, "No se pudo sincronizar: " + mensaje,
                            Toast.LENGTH_LONG).show();
                }
                showHome();
            }
        });
    }

    // ------------------------------------------------------------------
    // Construcción de la portada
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

        TextView brand = text("UYUSTUS  •  COTIZADOR", 12, GREEN, true);
        page.addView(brand);
        TextView heading = text(title, 27, DARK, true);
        LinearLayout.LayoutParams hp = params(-1, -2);
        hp.topMargin = dp(8);
        page.addView(heading, hp);
        if (subtitle != null && !subtitle.isEmpty()) {
            TextView sub = text(subtitle, 14, Color.GRAY, false);
            LinearLayout.LayoutParams sp = params(-1, -2);
            sp.topMargin = dp(5);
            sp.bottomMargin = dp(15);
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
        b.setPadding(dp(14), dp(7), dp(14), dp(7));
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
        TextView t = text(title, 17, INK, true);
        c.addView(t);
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
        if (action != null) {
            TextView a = text("Ver opciones  ›", 13, GREEN, true);
            LinearLayout.LayoutParams x = params(-1, -2);
            x.topMargin = dp(8);
            c.addView(a, x);
            c.setOnClickListener(v -> action.run());
        }
    }

    private void showHome() {
        base("Cotiza antes de comprar",
                "Compara precios de productos en la Feria Uyustus, La Paz.");

        card("Encuentra el mejor precio",
                "Busca un producto y compara cuánto cuesta en cada puesto.",
                "Acceso libre, sin registro", null);
        button("Explorar productos", this::abrirBuscador);
        secondary("Mi lista de deseos", () -> startActivity(new Intent(this, WishlistActivity.class)));

        if (SesionManager.estaAutenticado(this)) {
            String rol = SesionManager.getRol(this);
            card("Sesión activa", SesionManager.getEmail(this), "Rol: " + rol, null);
            if ("Vendedor".equals(rol) || "Administrador".equals(rol)) {
                button("Panel de vendedor", () -> abrirVendedor());
            }
            if ("Administrador".equals(rol)) {
                button("Panel de administración", () -> startActivity(
                        new Intent(this, AdminActivity.class)));
            }
            if (SesionManager.getIdUsuario(this).isEmpty() && SesionManager.hayJwt(this)) {
                secondary("Reintentar sincronización del perfil", () -> sincronizarCuenta(true));
            }
            secondary("Cerrar sesión", () -> AuthManager.cerrarSesion(this, this::showHome));
        } else {
            if (AuthManager.disponible()) {
                button("Iniciar sesión con Auth0", this::abrirLogin);
            } else {
                button("Iniciar sesión (modo demostración)", this::abrirLogin);
            }
            secondary("Quiero vender en Uyustus", this::abrirLogin);
        }

        gap(18);
        page.addView(text("¿Cómo funciona?", 18, DARK, true));
        card("1. Busca", "Encuentra el producto que necesitas.", null, null);
        card("2. Compara", "Revisa precios publicados por puestos aprobados.", null, null);
        card("3. Ubícate", "Consulta la ubicación del puesto antes de visitar.", null, null);
    }

    private void abrirBuscador() {
        startActivity(new Intent(this, SearchActivity.class));
    }

    private void abrirLogin() {
        startActivityForResult(new Intent(this, LoginActivity.class), REQ_LOGIN);
    }

    /** Si el usuario aún es Comprador, SellerActivity le ofrece activarse como vendedor. */
    private void abrirVendedor() {
        startActivity(new Intent(this, SellerActivity.class));
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_LOGIN && resultCode == RESULT_OK) {
            if (SesionManager.hayJwt(this) && SesionManager.getIdUsuario(this).isEmpty()) {
                sincronizarCuenta(true);
            } else {
                showHome();
            }
        }
    }
}
