package com.umsa.cotizador.app.ui;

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

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.umsa.cotizador.app.auth.AuthManager;
import com.umsa.cotizador.app.data.Callback;
import com.umsa.cotizador.app.data.RepositorioCuenta;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.model.Negocio;
import com.umsa.cotizador.app.model.Publicacion;
import com.umsa.cotizador.app.model.Reporte;
import com.umsa.cotizador.app.model.Usuario;
import com.umsa.cotizador.app.util.Formato;

import java.util.List;

/** Panel real del administrador: supervisa negocios, publicaciones, usuarios y reportes. */
public final class AdminActivity extends AppCompatActivity {
    private static final String NEGOCIOS = "NEGOCIOS";
    private static final String PUBLICACIONES = "PUBLICACIONES";
    private static final String USUARIOS = "USUARIOS";
    private static final String REPORTES = "REPORTES";

    private final int GREEN = Color.rgb(15, 118, 110);
    private final int DARK = Color.rgb(8, 63, 59);
    private final int BG = Color.rgb(244, 247, 246);
    private final int INK = Color.rgb(31, 41, 55);

    private RepositorioCuenta cuenta;
    private LinearLayout page;
    private String seccion = NEGOCIOS;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        cuenta = new RepositorioCuenta(this);
        if (!SesionManager.estaAutenticado(this)) {
            toast("Inicia sesión como administrador.");
            finish();
            return;
        }
        if (!"Administrador".equals(SesionManager.getRol(this))) {
            pantalla("Acceso reservado");
            card("Solo administradores",
                    "Tu rol actual es " + SesionManager.getRol(this)
                            + ". Un administrador debe asignarte el rol desde Supabase o desde "
                            + "este panel.", null, null);
            secondary("Volver", () -> finish());
            return;
        }
        cargar();
    }

    private void cargar() {
        if (NEGOCIOS.equals(seccion)) cargarNegocios();
        else if (PUBLICACIONES.equals(seccion)) cargarPublicaciones();
        else if (USUARIOS.equals(seccion)) cargarUsuarios();
        else cargarReportes();
    }

    // ------------------------------------------------------------------
    // Negocios
    // ------------------------------------------------------------------
    private void cargarNegocios() {
        pantalla("Negocios registrados");
        page.addView(text("Cargando negocios…", 14, Color.GRAY, false));
        cuenta.negociosAdmin(new Callback<List<Negocio>>() {
            @Override
            public void onExito(List<Negocio> lista) {
                pantalla("Negocios registrados (" + lista.size() + ")");
                if (lista.isEmpty()) {
                    card("Sin negocios", "Aún no hay puestos registrados.", null, null);
                }
                for (Negocio n : lista) {
                    card(n.getNombre(),
                            "Propietario: " + n.getCorreoPropietario()
                                    + "\nReferencia: " + n.getReferencia()
                                    + "\nUbicación: " + n.getLatitud() + ", " + n.getLongitud(),
                            "Estado: " + n.getEstado(), null);
                    if ("PENDIENTE".equals(n.getEstado()) || "RECHAZADO".equals(n.getEstado())
                            || "SUSPENDIDO".equals(n.getEstado())) {
                        secondary("Aprobar: " + n.getNombre(),
                                () -> cambiarEstadoNegocio(n.getId(), "APROBADO"));
                    }
                    if ("PENDIENTE".equals(n.getEstado())) {
                        secondary("Rechazar: " + n.getNombre(),
                                () -> cambiarEstadoNegocio(n.getId(), "RECHAZADO"));
                    }
                    if ("APROBADO".equals(n.getEstado())) {
                        secondary("Suspender: " + n.getNombre(),
                                () -> cambiarEstadoNegocio(n.getId(), "SUSPENDIDO"));
                    }
                }
                secondary("Volver al inicio", () -> finish());
            }

            @Override
            public void onError(String mensaje) {
                errorConReintento("No se pudieron cargar los negocios", mensaje);
            }
        });
    }

    private void cambiarEstadoNegocio(String id, String estado) {
        cuenta.cambiarEstadoNegocio(id, estado, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                toast("Negocio actualizado a " + estado);
                cargar();
            }

            @Override
            public void onError(String mensaje) {
                toast("No se pudo actualizar: " + mensaje);
            }
        });
    }

    // ------------------------------------------------------------------
    // Publicaciones
    // ------------------------------------------------------------------
    private void cargarPublicaciones() {
        pantalla("Publicaciones del catálogo");
        page.addView(text("Cargando publicaciones…", 14, Color.GRAY, false));
        cuenta.publicacionesAdmin(new Callback<List<Publicacion>>() {
            @Override
            public void onExito(List<Publicacion> lista) {
                pantalla("Publicaciones (" + lista.size() + ")");
                if (lista.isEmpty()) {
                    card("Sin publicaciones", "No hay publicaciones registradas.", null, null);
                }
                for (Publicacion p : lista) {
                    card(p.getNombreProducto(),
                            p.getNombreNegocio() + " · " + p.getCategoria()
                                    + "\nStock: " + p.getStock()
                                    + (p.getCaracteristicas().isEmpty()
                                    ? "" : "\n" + p.getCaracteristicas()),
                            Formato.dinero(p.getPrecio()) + " · " + p.getEstado()
                                    + (p.isVerificado() ? " · Verificado" : " · Sin verificar"),
                            null);
                    secondary(p.isVerificado() ? "Quitar verificación" : "Verificar publicación",
                            () -> verificar(p));
                    secondary("ACTIVO".equals(p.getEstado())
                                    ? "Retirar del catálogo" : "Volver a publicar",
                            () -> cambiarEstadoPublicacion(p));
                }
                secondary("Volver al inicio", () -> finish());
            }

            @Override
            public void onError(String mensaje) {
                errorConReintento("No se pudieron cargar las publicaciones", mensaje);
            }
        });
    }

    private void verificar(Publicacion publicacion) {
        cuenta.verificarPublicacion(publicacion.getId(), !publicacion.isVerificado(),
                new Callback<Void>() {
                    @Override
                    public void onExito(Void dato) {
                        toast("Publicación actualizada.");
                        cargar();
                    }

                    @Override
                    public void onError(String mensaje) {
                        toast("No se pudo verificar: " + mensaje);
                    }
                });
    }

    private void cambiarEstadoPublicacion(Publicacion publicacion) {
        String nuevo = "ACTIVO".equals(publicacion.getEstado()) ? "INACTIVO" : "ACTIVO";
        cuenta.cambiarEstadoPublicacion(publicacion.getId(), nuevo, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                toast("Publicación " + nuevo.toLowerCase());
                cargar();
            }

            @Override
            public void onError(String mensaje) {
                toast("No se pudo cambiar: " + mensaje);
            }
        });
    }

    // ------------------------------------------------------------------
    // Usuarios
    // ------------------------------------------------------------------
    private void cargarUsuarios() {
        pantalla("Usuarios registrados");
        page.addView(text("Cargando usuarios…", 14, Color.GRAY, false));
        cuenta.usuariosAdmin(new Callback<List<Usuario>>() {
            @Override
            public void onExito(List<Usuario> lista) {
                pantalla("Usuarios (" + lista.size() + ")");
                if (lista.isEmpty()) {
                    card("Sin usuarios", "Aún no hay cuentas sincronizadas.", null, null);
                }
                for (Usuario u : lista) {
                    String correo = u.getCorreo().isEmpty() ? u.getSub() : u.getCorreo();
                    card(correo, "Rol actual: " + u.getRol()
                            + "\nSub Auth0: " + u.getSub(), null, null);
                    secondary("Cambiar rol de " + correo, () -> elegirRol(u));
                }
                secondary("Volver al inicio", () -> finish());
            }

            @Override
            public void onError(String mensaje) {
                errorConReintento("No se pudieron cargar los usuarios", mensaje);
            }
        });
    }

    private void elegirRol(Usuario usuario) {
        String[] roles = {"Comprador", "Vendedor", "Administrador"};
        int actual = 0;
        for (int i = 0; i < roles.length; i++) {
            if (roles[i].equals(usuario.getRol())) actual = i;
        }
        new AlertDialog.Builder(this)
                .setTitle("Rol de " + (usuario.getCorreo().isEmpty()
                        ? usuario.getSub() : usuario.getCorreo()))
                .setSingleChoiceItems(roles, actual, (dialogo, elegido) -> {
                    String nuevo = roles[elegido];
                    dialogo.dismiss();
                    if (usuario.getId().equals(SesionManager.getIdUsuario(this))
                            && !"Administrador".equals(nuevo)) {
                        toast("No puedes quitarte el rol de administrador desde la app.");
                        return;
                    }
                    cuenta.cambiarRolUsuario(usuario.getId(), nuevo, new Callback<Void>() {
                        @Override
                        public void onExito(Void dato) {
                            toast("Rol actualizado a " + nuevo);
                            cargar();
                        }

                        @Override
                        public void onError(String mensaje) {
                            toast("No se pudo cambiar el rol: " + mensaje);
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    // ------------------------------------------------------------------
    // Reportes
    // ------------------------------------------------------------------
    private void cargarReportes() {
        pantalla("Reportes de compradores");
        page.addView(text("Cargando reportes…", 14, Color.GRAY, false));
        cuenta.reportesAdmin(new Callback<List<Reporte>>() {
            @Override
            public void onExito(List<Reporte> lista) {
                pantalla("Reportes (" + lista.size() + ")");
                if (lista.isEmpty()) {
                    card("Sin reportes", "Todavía no hay reportes recibidos.", null, null);
                }
                for (Reporte r : lista) {
                    card(r.getMotivo(),
                            "Negocio: " + (r.getNombreNegocio().isEmpty()
                                    ? r.getIdNegocio() : r.getNombreNegocio())
                                    + "\nUsuario: " + r.getCorreoUsuario()
                                    + "\nFecha: " + r.getFecha(),
                            "Estado: " + r.getEstado(), null);
                    if ("PENDIENTE".equals(r.getEstado())) {
                        secondary("Marcar revisado", () -> cambiarEstadoReporte(r.getId(), "REVISADO"));
                        secondary("Descartar", () -> cambiarEstadoReporte(r.getId(), "DESCARTADO"));
                    }
                }
                secondary("Volver al inicio", () -> finish());
            }

            @Override
            public void onError(String mensaje) {
                errorConReintento("No se pudieron cargar los reportes", mensaje);
            }
        });
    }

    private void cambiarEstadoReporte(String id, String estado) {
        cuenta.cambiarEstadoReporte(id, estado, new Callback<Void>() {
            @Override
            public void onExito(Void dato) {
                toast("Reporte " + estado.toLowerCase());
                cargar();
            }

            @Override
            public void onError(String mensaje) {
                toast("No se pudo actualizar: " + mensaje);
            }
        });
    }

    private void errorConReintento(String titulo, String mensaje) {
        pantalla(titulo);
        card("Error", mensaje, null, null);
        button("Reintentar", this::cargar);
        secondary("Volver al inicio", () -> finish());
    }

    // ------------------------------------------------------------------
    // UI
    // ------------------------------------------------------------------
    private void pantalla(String subtitulo) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setPadding(dp(18), dp(16), dp(18), dp(28));
        page.setBackgroundColor(BG);
        scroll.addView(page);
        setContentView(scroll);

        page.addView(text("UYUSTUS  •  ADMINISTRACIÓN", 12, GREEN, true));
        TextView titulo = text("Panel administrador", 25, DARK, true);
        LinearLayout.LayoutParams hp = params(-1, -2);
        hp.topMargin = dp(8);
        page.addView(titulo, hp);
        if (subtitulo != null && !subtitulo.isEmpty()) {
            TextView sub = text(subtitulo, 14, Color.GRAY, false);
            LinearLayout.LayoutParams sp = params(-1, -2);
            sp.topMargin = dp(4);
            sp.bottomMargin = dp(10);
            page.addView(sub, sp);
        }

        LinearLayout nav = new LinearLayout(this);
        nav.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams np = params(-1, dp(42));
        np.bottomMargin = dp(6);
        page.addView(nav, np);
        nav.addView(botonSeccion("Negocios", NEGOCIOS));
        nav.addView(botonSeccion("Publicac.", PUBLICACIONES));
        nav.addView(botonSeccion("Usuarios", USUARIOS));
        nav.addView(botonSeccion("Reportes", REPORTES));
    }

    private Button botonSeccion(String etiqueta, String clave) {
        Button b = new Button(this);
        b.setText(etiqueta);
        b.setAllCaps(false);
        b.setTextSize(12);
        b.setTextColor(seccion.equals(clave) ? Color.WHITE : GREEN);
        b.setBackground(shape(seccion.equals(clave) ? GREEN : Color.WHITE, 10));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, dp(40), 1f);
        lp.setMargins(dp(2), 0, dp(2), 0);
        b.setLayoutParams(lp);
        b.setOnClickListener(v -> {
            seccion = clave;
            cargar();
        });
        return b;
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
