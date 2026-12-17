package com.example.dad_movilbus;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;

import com.example.dad_movilbus.databinding.ActivityMainBinding;
import com.example.dad_movilbus.net.ApiClient;
import com.example.dad_movilbus.net.SessionManager;
import com.example.dad_movilbus.ui.Modulo;
import com.example.dad_movilbus.ui.ModuloAdapter;

import java.util.ArrayList;
import java.util.List;

/** Panel administrativo: acceso a los módulos de la web desde el celular. */
public class MainActivity extends AppCompatActivity {

    private ActivityMainBinding binding;
    private ApiClient api;

    @Override
    protected void onCreate(Bundle estadoGuardado) {
        super.onCreate(estadoGuardado);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        api = ApiClient.obtener(this);
        SessionManager sesion = api.getSesion();

        binding.textoBienvenida.setText(getString(R.string.panel_bienvenido, sesion.getNombre()));
        binding.textoRol.setText(getString(R.string.panel_rol, sesion.getRol()));
        binding.textoPanel.setText(getString(sesion.esAdministrador()
                ? R.string.panel_descripcion_admin
                : R.string.panel_descripcion_vendedor));
        binding.textoPie.setText(getString(R.string.panel_servidor, sesion.getUrlApi()));

        binding.toolbar.setOnMenuItemClickListener(item -> {
            if (item.getItemId() == R.id.accion_cerrar_sesion) {
                cerrarSesion();
                return true;
            }
            return false;
        });

        configurarModulos();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!api.getSesion().haySesion()) {
            irAlLogin();
        }
    }

    /** Mismos módulos, orden y textos que el sidebar/dashboard del web. */
    private void configurarModulos() {
        List<Modulo> modulos = new ArrayList<>();

        // Solo el administrador ve la gestión operativa (igual que sidebar.jsp).
        if (api.getSesion().esAdministrador()) {
            modulos.add(new Modulo("conductores", getString(R.string.modulo_conductores),
                    getString(R.string.modulo_conductores_desc), R.drawable.ic_people,
                    R.color.brand_primary));
            modulos.add(new Modulo("buses", getString(R.string.modulo_buses),
                    getString(R.string.modulo_buses_desc), R.drawable.ic_bus,
                    R.color.brand_secondary));
            modulos.add(new Modulo("ciudades", getString(R.string.modulo_ciudades),
                    getString(R.string.modulo_ciudades_desc), R.drawable.ic_city,
                    R.color.estado_alerta));
            modulos.add(new Modulo("rutas", getString(R.string.modulo_rutas),
                    getString(R.string.modulo_rutas_desc), R.drawable.ic_route,
                    R.color.brand_primary_dark));
            modulos.add(new Modulo("viajes", getString(R.string.modulo_viajes),
                    getString(R.string.modulo_viajes_desc), R.drawable.ic_calendar,
                    R.color.estado_off));
        }

        // Ventas e historial están disponibles para ADMINISTRADOR y VENDEDOR.
        modulos.add(new Modulo("venta", getString(R.string.modulo_venta),
                getString(R.string.modulo_venta_desc), R.drawable.ic_ticket,
                R.color.estado_error));
        modulos.add(new Modulo("historial", getString(R.string.modulo_historial),
                getString(R.string.modulo_historial_desc), R.drawable.ic_history,
                R.color.brand_primary));
        modulos.add(new Modulo("encomiendas", getString(R.string.modulo_encomiendas),
                getString(R.string.modulo_encomiendas_desc), R.drawable.ic_box,
                R.color.estado_alerta));
        modulos.add(new Modulo("reportes", getString(R.string.modulo_reportes),
                getString(R.string.modulo_reportes_desc), R.drawable.ic_report,
                R.color.brand_secondary));

        ModuloAdapter adaptador = new ModuloAdapter(modulos, this::abrirModulo);
        binding.listaModulos.setLayoutManager(
                new GridLayoutManager(this, getResources().getInteger(R.integer.columnas_panel)));
        binding.listaModulos.setAdapter(adaptador);
    }

    private void abrirModulo(Modulo modulo) {
        Class<?> destino;
        switch (modulo.id) {
            case "buses":
                destino = BusesActivity.class;
                break;
            case "conductores":
                destino = ConductoresActivity.class;
                break;
            case "ciudades":
                destino = CiudadesActivity.class;
                break;
            case "rutas":
                destino = RutasActivity.class;
                break;
            case "viajes":
                destino = ViajesActivity.class;
                break;
            case "venta":
                destino = VentaFormActivity.class;
                break;
            case "historial":
                destino = HistorialActivity.class;
                break;
            case "encomiendas":
                destino = EncomiendasActivity.class;
                break;
            case "reportes":
                destino = ReportesActivity.class;
                break;
            default:
                return;
        }
        startActivity(new Intent(this, destino));
    }

    private void cerrarSesion() {
        api.getSesion().cerrarSesion();
        irAlLogin();
    }

    private void irAlLogin() {
        Intent intencion = new Intent(this, LoginActivity.class);
        intencion.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intencion);
        finish();
    }
}
