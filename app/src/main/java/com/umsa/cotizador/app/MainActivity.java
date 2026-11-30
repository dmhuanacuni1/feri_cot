package com.umsa.cotizador.app;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.graphics.Typeface;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.widget.*;

import androidx.appcompat.app.AppCompatActivity;

import com.umsa.cotizador.app.auth.AuthManager;
import com.umsa.cotizador.app.data.SesionManager;
import com.umsa.cotizador.app.ui.LoginActivity;
import com.umsa.cotizador.app.ui.SearchActivity;

import org.json.JSONArray;
import org.json.JSONObject;

public class MainActivity extends AppCompatActivity {
    private static final int REQ_LOGIN = 51;
    private final int GREEN = Color.rgb(15, 118, 110);
    private final int DARK = Color.rgb(8, 63, 59);
    private final int BG = Color.rgb(244, 247, 246);
    private final int INK = Color.rgb(31, 41, 55);
    private LinearLayout page;
    private JSONArray stores, products, reports;
    private String sellerEmail = "";
    private String searchText = "";

    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(DARK);
        getWindow().setNavigationBarColor(DARK);
        loadData();
        showHome();
    }

    private void loadData() {
        String raw = getPreferences(MODE_PRIVATE).getString("data", "");
        try {
            JSONObject root = raw.isEmpty() ? new JSONObject() : new JSONObject(raw);
            stores = root.optJSONArray("stores"); products = root.optJSONArray("products"); reports = root.optJSONArray("reports");
            if (stores == null) stores = new JSONArray();
            if (products == null) products = new JSONArray();
            if (reports == null) reports = new JSONArray();
        } catch (Exception e) { stores = new JSONArray(); products = new JSONArray(); reports = new JSONArray(); }
        if (stores.length() == 0) {
            try {
                JSONObject s = new JSONObject(); s.put("id", "demo"); s.put("name", "Puesto Central Uyustus"); s.put("owner", "vendedor@uyustus.bo"); s.put("phone", "70000000"); s.put("location", "Calle Uyustus, La Paz"); s.put("status", "APROBADA"); stores.put(s);
                JSONObject p = new JSONObject(); p.put("id", "p1"); p.put("storeId", "demo"); p.put("name", "Audífonos Bluetooth"); p.put("category", "Electrónica"); p.put("description", "Audífonos inalámbricos"); p.put("price", 65.0); products.put(p);
                JSONObject p2 = new JSONObject(); p2.put("id", "p2"); p2.put("storeId", "demo"); p2.put("name", "Cargador USB-C"); p2.put("category", "Electrónica"); p2.put("description", "Cargador rápido"); p2.put("price", 35.0); products.put(p2);
                saveData();
            } catch (Exception ignored) { }
        }
    }

    private void saveData() {
        try { JSONObject root = new JSONObject(); root.put("stores", stores); root.put("products", products); root.put("reports", reports); getPreferences(MODE_PRIVATE).edit().putString("data", root.toString()).apply(); }
        catch (Exception ignored) { }
    }

    private void base(String title, String subtitle) {
        ScrollView scroll = new ScrollView(this); scroll.setFillViewport(true);
        page = new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL); page.setPadding(dp(20), dp(18), dp(20), dp(28)); page.setBackgroundColor(BG);
        scroll.addView(page); setContentView(scroll);
        TextView brand = text("UYUSTUS  •  COTIZADOR", 12, GREEN, true); page.addView(brand);
        TextView heading = text(title, 27, DARK, true); LinearLayout.LayoutParams hp = params(-1, -2); hp.topMargin = dp(8); page.addView(heading, hp);
        if (subtitle != null && !subtitle.isEmpty()) { TextView sub = text(subtitle, 14, Color.GRAY, false); LinearLayout.LayoutParams sp = params(-1, -2); sp.topMargin = dp(5); sp.bottomMargin = dp(15); page.addView(sub, sp); }
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView t = new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color); if (bold) t.setTypeface(null, Typeface.BOLD); t.setGravity(Gravity.CENTER_VERTICAL); return t;
    }
    private LinearLayout.LayoutParams params(int w, int h) { return new LinearLayout.LayoutParams(w, h); }
    private int dp(int v) { return (int)(v * getResources().getDisplayMetrics().density + 0.5f); }
    private GradientDrawable shape(int color, int radius) { GradientDrawable d = new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d; }
    private void gap(int h) { View v = new View(this); page.addView(v, params(1, dp(h))); }

    private Button button(String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setTextColor(Color.WHITE); b.setAllCaps(false); b.setTextSize(15); b.setTypeface(null, Typeface.BOLD); b.setBackground(shape(GREEN, 14));
        b.setPadding(dp(14), dp(7), dp(14), dp(7)); b.setOnClickListener(v -> action.run()); LinearLayout.LayoutParams p = params(-1, dp(50)); p.topMargin = dp(9); page.addView(b, p); return b;
    }
    private void secondary(String label, Runnable action) {
        Button b = new Button(this); b.setText(label); b.setTextColor(GREEN); b.setAllCaps(false); b.setTextSize(14); b.setBackground(shape(Color.WHITE, 14)); b.setOnClickListener(v -> action.run()); LinearLayout.LayoutParams p = params(-1, dp(48)); p.topMargin = dp(8); page.addView(b, p);
    }
    private EditText field(String hint, int inputType) {
        EditText e = new EditText(this); e.setSingleLine(true); e.setTextSize(15); e.setTextColor(INK); e.setHint(hint); e.setInputType(inputType); e.setPadding(dp(14), 0, dp(14), 0); e.setBackground(shape(Color.WHITE, 12)); LinearLayout.LayoutParams p = params(-1, dp(52)); p.topMargin = dp(8); page.addView(e, p); return e;
    }
    private void card(String title, String detail, String foot, Runnable action) {
        LinearLayout c = new LinearLayout(this); c.setOrientation(LinearLayout.VERTICAL); c.setPadding(dp(16), dp(14), dp(16), dp(14)); c.setBackground(shape(Color.WHITE, 16));
        LinearLayout.LayoutParams cp = params(-1, -2); cp.topMargin = dp(10); page.addView(c, cp);
        TextView t = text(title, 17, INK, true); c.addView(t);
        if (detail != null && !detail.isEmpty()) { TextView d = text(detail, 13, Color.DKGRAY, false); LinearLayout.LayoutParams x = params(-1, -2); x.topMargin = dp(6); c.addView(d, x); }
        if (foot != null && !foot.isEmpty()) { TextView f = text(foot, 13, GREEN, true); LinearLayout.LayoutParams x = params(-1, -2); x.topMargin = dp(8); c.addView(f, x); }
        if (action != null) { TextView a = text("Ver opciones  ›", 13, GREEN, true); LinearLayout.LayoutParams x = params(-1, -2); x.topMargin = dp(8); c.addView(a, x); c.setOnClickListener(v -> action.run()); }
    }

    private void showHome() {
        base("Cotiza antes de comprar", "Compara precios de productos en la Feria Uyustus, La Paz.");
        card("Encuentra el mejor precio", "Busca productos y compara cuánto cuesta en diferentes puestos.", "Acceso libre para clientes", null);
        button("Explorar productos", this::abrirBuscador);
        if (SesionManager.hayJwt(this)) {
            card("Sesión Auth0 activa", SesionManager.getEmail(this), "Rol: " + SesionManager.getRol(this), null);
            secondary("Cerrar sesión", () -> { SesionManager.cerrarSesion(this); showHome(); });
        } else if (AuthManager.disponible()) {
            button("Iniciar sesión con Auth0", this::abrirLoginAuth0);
        }
        secondary("Ingresar como vendedor", this::showSellerLogin);
        secondary("Ingresar como administrador", this::showAdminLogin);
        gap(18); TextView info = text("¿Cómo funciona?", 18, DARK, true); page.addView(info);
        card("1. Busca", "Encuentra el producto que necesitas.", null, null);
        card("2. Compara", "Revisa precios publicados por tiendas aprobadas.", null, null);
        card("3. Ubícate", "Consulta la dirección del puesto antes de visitar.", null, null);
    }

    private void abrirBuscador() {
        startActivity(new Intent(this, SearchActivity.class));
    }

    private void abrirLoginAuth0() {
        startActivityForResult(new Intent(this, LoginActivity.class), REQ_LOGIN);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_LOGIN && resultCode == RESULT_OK) showHome();
    }

    private void showCatalog() {
        base("Productos disponibles", "Solo se muestran productos de tiendas aprobadas.");
        EditText search = field("Buscar producto o categoría", InputType.TYPE_CLASS_TEXT); search.setText(searchText);
        button("Buscar", () -> { searchText = search.getText().toString().trim(); showCatalog(); });
        boolean found = false;
        for (int i=0; i<products.length(); i++) {
            JSONObject p = products.optJSONObject(i); if (p == null) continue;
            JSONObject s = findStore(p.optString("storeId")); if (s == null || !"APROBADA".equals(s.optString("status"))) continue;
            String name = p.optString("name"), category = p.optString("category");
            if (!searchText.isEmpty() && !(name.toLowerCase().contains(searchText.toLowerCase()) || category.toLowerCase().contains(searchText.toLowerCase()))) continue;
            found = true; String detail = category + "\n" + p.optString("description") + "\nTienda: " + s.optString("name") + "\nUbicación: " + s.optString("location");
            card(name, detail, money(p.optDouble("price")), () -> showProduct(p));
        }
        if (!found) card("No encontramos productos", "Prueba con otra palabra o vuelve más tarde.", null, null);
        secondary("Volver al inicio", this::showHome);
    }

    private void showProduct(JSONObject p) {
        JSONObject s = findStore(p.optString("storeId"));
        base(p.optString("name"), "Detalle del producto y tienda.");
        card("Precio publicado", p.optString("description"), money(p.optDouble("price")), null);
        if (s != null) {
            card("Puesto", s.optString("name"), "Ubicación: " + s.optString("location") + "\nContacto: " + s.optString("phone"), null);
            button("Reportar esta tienda", () -> reportStore(s));
        }
        secondary("Volver a productos", this::showCatalog);
    }

    private void reportStore(JSONObject s) {
        EditText reason = new EditText(this); reason.setHint("Describe por qué deseas reportar esta tienda"); reason.setMinLines(3); reason.setGravity(Gravity.TOP);
        new AlertDialog.Builder(this).setTitle("Reportar tienda").setMessage("El reporte será revisado por el administrador. No se suspende automáticamente la tienda.").setView(reason)
            .setNegativeButton("Cancelar", null).setPositiveButton("Enviar reporte", (d,w) -> {
                String r = reason.getText().toString().trim(); if (r.isEmpty()) r = "Tienda sospechosa";
                try { JSONObject x = new JSONObject(); x.put("id", "r"+System.currentTimeMillis()); x.put("storeId", s.optString("id")); x.put("reason", r); x.put("status", "PENDIENTE"); reports.put(x); saveData(); Toast.makeText(this,"Reporte enviado",Toast.LENGTH_LONG).show(); }
                catch (Exception ignored) { }
            }).show();
    }

    private void showSellerLogin() {
        base("Acceso de vendedor", "Ingresa para administrar tu puesto y tus productos.");
        EditText email = field("Correo electrónico", InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText pass = field("Contraseña", InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        button("Ingresar", () -> {
            String e=email.getText().toString().trim(); String pw=pass.getText().toString();
            if ("vendedor@uyustus.bo".equalsIgnoreCase(e) && "123456".equals(pw)) { sellerEmail=e; showSellerPanel(); }
            else Toast.makeText(this,"Credenciales incorrectas. Usa la cuenta demo indicada abajo.",Toast.LENGTH_LONG).show();
        });
        card("Cuenta de demostración", "Correo: vendedor@uyustus.bo\nContraseña: 123456", null, null);
        secondary("Crear cuenta de vendedor", this::showSellerRegister);
        secondary("Volver", this::showHome);
    }

    private void showSellerRegister() {
        base("Registro de vendedor", "Crea tu acceso de demostración para registrar un puesto.");
        EditText email=field("Correo electrónico",InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText pass=field("Contraseña",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        button("Crear cuenta", () -> {
            if (email.getText().toString().trim().isEmpty() || pass.getText().length()<4) { toast("Completa el correo y una contraseña de al menos 4 caracteres"); return; }
            toast("Registro de cuenta de muestra. Para esta versión usa vendedor@uyustus.bo / 123456."); showSellerLogin();
        });
        secondary("Volver",this::showSellerLogin);
    }

    private void showSellerPanel() {
        JSONObject store=findSellerStore();
        base("Panel del vendedor", "Administra tu puesto y los productos que ofreces.");
        if (store == null) {
            card("Aún no registraste tu puesto", "Registra los datos de tu tienda. El administrador deberá aprobarla antes de que sea visible al público.", null, null);
            button("Registrar mi tienda", this::registerStore);
        } else {
            card(store.optString("name"), "Ubicación: "+store.optString("location")+"\nTeléfono: "+store.optString("phone"), "Estado: "+store.optString("status"), null);
            button("Editar datos de tienda", () -> editStore(store));
            button("Eliminar mi tienda", () -> confirmDeleteStore(store));
            button("Agregar producto", () -> addProduct(store));
            for (int i=0;i<products.length();i++) { JSONObject p=products.optJSONObject(i); if(p!=null && p.optString("storeId").equals(store.optString("id"))) {
                card(p.optString("name"),p.optString("category")+"\n"+p.optString("description"),money(p.optDouble("price")),null);
                final JSONObject item=p; secondary("Editar: "+p.optString("name"),()->editProduct(item));
                secondary("Eliminar: "+p.optString("name"),()->deleteProduct(item));
            }}
        }
        secondary("Cerrar sesión",this::showHome);
    }

    private void registerStore() {
        base("Registrar puesto", "La tienda quedará pendiente de aprobación.");
        EditText name=field("Nombre de la tienda o puesto",InputType.TYPE_CLASS_TEXT);
        EditText phone=field("Teléfono de contacto",InputType.TYPE_CLASS_PHONE);
        EditText location=field("Ubicación o referencia en Uyustus",InputType.TYPE_CLASS_TEXT);
        button("Enviar para revisión",()->{
            if(name.getText().toString().trim().isEmpty()||location.getText().toString().trim().isEmpty()){toast("Completa el nombre y la ubicación");return;}
            try { JSONObject s=new JSONObject(); s.put("id","s"+System.currentTimeMillis()); s.put("name",name.getText().toString().trim()); s.put("owner",sellerEmail); s.put("phone",phone.getText().toString().trim()); s.put("location",location.getText().toString().trim()); s.put("status","PENDIENTE"); stores.put(s); saveData(); toast("Tienda enviada al administrador"); showSellerPanel(); }catch(Exception ignored){}
        });
        secondary("Cancelar",this::showSellerPanel);
    }

    private void editStore(JSONObject s) {
        LinearLayout box=new LinearLayout(this); box.setPadding(dp(18),0,dp(18),0); box.setOrientation(LinearLayout.VERTICAL);
        EditText n=new EditText(this); n.setHint("Nombre"); n.setText(s.optString("name")); box.addView(n);
        EditText ph=new EditText(this); ph.setHint("Teléfono"); ph.setText(s.optString("phone")); box.addView(ph);
        EditText loc=new EditText(this); loc.setHint("Ubicación"); loc.setText(s.optString("location")); box.addView(loc);
        new AlertDialog.Builder(this).setTitle("Editar tienda").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{try{s.put("name",n.getText().toString().trim());s.put("phone",ph.getText().toString().trim());s.put("location",loc.getText().toString().trim());s.put("status","PENDIENTE");saveData();toast("Cambios guardados; requiere nueva aprobación");showSellerPanel();}catch(Exception ignored){}}).show();
    }
    private void confirmDeleteStore(JSONObject s) { new AlertDialog.Builder(this).setTitle("Eliminar tienda").setMessage("También se eliminarán sus productos. ¿Continuar?").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{removeStoreAndProducts(s);showSellerPanel();}).show(); }
    private void removeStoreAndProducts(JSONObject s) {
        JSONArray ns=new JSONArray(), np=new JSONArray(); for(int i=0;i<stores.length();i++){JSONObject x=stores.optJSONObject(i);if(x!=null&&!x.optString("id").equals(s.optString("id")))ns.put(x);} for(int i=0;i<products.length();i++){JSONObject x=products.optJSONObject(i);if(x!=null&&!x.optString("storeId").equals(s.optString("id")))np.put(x);} stores=ns;products=np;saveData();
    }
    private void addProduct(JSONObject s) { productDialog(s,null); }
    private void editProduct(JSONObject p) { JSONObject s=findStore(p.optString("storeId")); if(s!=null)productDialog(s,p); }
    private void productDialog(JSONObject s, JSONObject old) {
        LinearLayout box=new LinearLayout(this);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(18),0,dp(18),0);
        EditText n=new EditText(this);n.setHint("Nombre del producto"); if(old!=null)n.setText(old.optString("name"));box.addView(n);
        EditText cat=new EditText(this);cat.setHint("Categoría");if(old!=null)cat.setText(old.optString("category"));box.addView(cat);
        EditText desc=new EditText(this);desc.setHint("Descripción");if(old!=null)desc.setText(old.optString("description"));box.addView(desc);
        EditText price=new EditText(this);price.setHint("Precio en Bs");price.setInputType(InputType.TYPE_CLASS_NUMBER|InputType.TYPE_NUMBER_FLAG_DECIMAL);if(old!=null)price.setText(String.valueOf(old.optDouble("price")));box.addView(price);
        new AlertDialog.Builder(this).setTitle(old==null?"Nuevo producto":"Editar producto").setView(box).setNegativeButton("Cancelar",null).setPositiveButton("Guardar",(d,w)->{
            try {double val=Double.parseDouble(price.getText().toString());if(n.getText().toString().trim().isEmpty()||val<=0){toast("Verifica nombre y precio");return;} JSONObject p=old==null?new JSONObject():old;p.put("id",old==null?"p"+System.currentTimeMillis():old.optString("id"));p.put("storeId",s.optString("id"));p.put("name",n.getText().toString().trim());p.put("category",cat.getText().toString().trim());p.put("description",desc.getText().toString().trim());p.put("price",val);if(old==null)products.put(p);saveData();showSellerPanel();}catch(Exception ex){toast("Ingresa un precio válido");}
        }).show();
    }
    private void deleteProduct(JSONObject p) {new AlertDialog.Builder(this).setTitle("Eliminar producto").setMessage("¿Deseas eliminar este producto?").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{JSONArray a=new JSONArray();for(int i=0;i<products.length();i++){JSONObject x=products.optJSONObject(i);if(x!=null&&!x.optString("id").equals(p.optString("id")))a.put(x);}products=a;saveData();showSellerPanel();}).show();}

    private void showAdminLogin() {
        base("Administración", "Acceso reservado para revisar tiendas y reportes.");
        EditText email=field("Correo administrador",InputType.TYPE_TEXT_VARIATION_EMAIL_ADDRESS);
        EditText pass=field("Contraseña",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        button("Ingresar",()->{if("admin@uyustus.bo".equalsIgnoreCase(email.getText().toString().trim())&&"admin123".equals(pass.getText().toString()))showAdminPanel();else toast("Credenciales incorrectas");});
        card("Cuenta demo", "Correo: admin@uyustus.bo\nContraseña: admin123", null, null);
        secondary("Volver",this::showHome);
    }
    private void showAdminPanel() {
        base("Panel administrador", "Aprueba tiendas y revisa los reportes de clientes.");
        TextView st=text("TIENDAS REGISTRADAS",12,GREEN,true);page.addView(st);
        for(int i=0;i<stores.length();i++){JSONObject s=stores.optJSONObject(i);if(s==null)continue;
            card(s.optString("name"),"Propietario: "+s.optString("owner")+"\nUbicación: "+s.optString("location")+"\nTeléfono: "+s.optString("phone"),"Estado: "+s.optString("status"),null);
            final JSONObject item=s;
            if("PENDIENTE".equals(s.optString("status"))) {secondary("Aprobar: "+s.optString("name"),()->setStoreStatus(item,"APROBADA"));secondary("Rechazar: "+s.optString("name"),()->setStoreStatus(item,"RECHAZADA"));}
            if("APROBADA".equals(s.optString("status")))secondary("Suspender: "+s.optString("name"),()->setStoreStatus(item,"SUSPENDIDA"));
            if("SUSPENDIDA".equals(s.optString("status"))||"RECHAZADA".equals(s.optString("status")))secondary("Volver a pendiente: "+s.optString("name"),()->setStoreStatus(item,"PENDIENTE"));
            secondary("Eliminar tienda: "+s.optString("name"),()->confirmAdminDelete(item));
        }
        gap(20);page.addView(text("REPORTES DE CLIENTES",12,GREEN,true));
        if(reports.length()==0)card("Sin reportes", "Todavía no hay reportes recibidos.",null,null);
        for(int i=0;i<reports.length();i++){JSONObject r=reports.optJSONObject(i);if(r==null)continue;JSONObject s=findStore(r.optString("storeId"));String sn=s==null?"Tienda eliminada":s.optString("name");card(sn,r.optString("reason"),"Estado del reporte: "+r.optString("status"),null);final JSONObject report=r;secondary("Marcar revisado",()->{try{report.put("status","REVISADO");saveData();showAdminPanel();}catch(Exception ignored){}});}
        secondary("Cerrar sesión",this::showHome);
    }
    private void setStoreStatus(JSONObject s,String status){try{s.put("status",status);saveData();showAdminPanel();}catch(Exception ignored){}}
    private void confirmAdminDelete(JSONObject s){new AlertDialog.Builder(this).setTitle("Eliminar tienda").setMessage("Esta acción eliminará también sus productos.").setNegativeButton("Cancelar",null).setPositiveButton("Eliminar",(d,w)->{removeStoreAndProducts(s);showAdminPanel();}).show();}

    private JSONObject findStore(String id){for(int i=0;i<stores.length();i++){JSONObject s=stores.optJSONObject(i);if(s!=null&&s.optString("id").equals(id))return s;}return null;}
    private JSONObject findSellerStore(){for(int i=0;i<stores.length();i++){JSONObject s=stores.optJSONObject(i);if(s!=null&&s.optString("owner").equalsIgnoreCase(sellerEmail))return s;}return null;}
    private String money(double v){return "Bs " + String.format(java.util.Locale.US,"%.2f",v);}
    private void toast(String m){Toast.makeText(this,m,Toast.LENGTH_LONG).show();}
}
