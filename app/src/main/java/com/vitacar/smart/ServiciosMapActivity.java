package com.vitacar.smart;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.drawable.Drawable;
import android.location.Location;
import android.location.LocationManager;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.location.LocationManagerCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.tasks.CancellationTokenSource;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.chip.ChipGroup;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Mapa de servicios: ubicación actual (GPS) y búsqueda de gasolineras, talleres,
 * vulcanizadoras y otros servicios cercanos con Google Places.
 * Solo se muestran establecimientos devueltos por Google; nunca marcadores de ejemplo.
 */
public class ServiciosMapActivity extends BaseActivity implements OnMapReadyCallback {

    private static final int RADIO_METROS = 5000;
    private static final String TAG_MAPA = "mapa_servicios";
    /** Vista inicial neutra (Bolivia) hasta obtener el GPS. No es un establecimiento. */
    private static final LatLng VISTA_INICIAL = new LatLng(-16.5, -64.7);

    private GoogleMap mapa;
    private FusedLocationProviderClient ubicacionClient;
    private CancellationTokenSource cancelacionUbicacion;
    private PlacesService places;

    private Location miUbicacion;
    private CategoriaServicio categoria = CategoriaServicio.GASOLINERAS;
    private final Map<Marker, LugarServicio> marcadores = new HashMap<>();
    private final EnumMap<CategoriaServicio, BitmapDescriptor> iconos = new EnumMap<>(CategoriaServicio.class);
    private int solicitudActual = 0;
    private boolean esperandoAjustes = false;

    private LinearProgressIndicator progreso;
    private View cardEstado, cardLugar, overlayInferior;
    private TextView tvEstado, tvResultados;
    private MaterialButton btnEstadoAccion;
    private LugarServicio seleccionado;

    private final ActivityResultLauncher<String[]> permisoLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), r -> {
                if (tienePermiso()) {
                    habilitarCapaUbicacion();
                    buscarCercanos();
                } else {
                    boolean puedePreguntar = ActivityCompat.shouldShowRequestPermissionRationale(
                            this, Manifest.permission.ACCESS_FINE_LOCATION);
                    if (puedePreguntar) {
                        mostrarEstado(getString(R.string.map_permiso_denegado),
                                getString(R.string.btn_conceder_permiso), this::pedirPermiso);
                    } else {
                        mostrarEstado(getString(R.string.map_permiso_denegado),
                                getString(R.string.btn_abrir_ajustes), this::abrirAjustesApp);
                    }
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_servicios_map);
        setupTopBar(getString(R.string.title_mapa));
        setupBottomNav(R.id.nav_mapa);

        progreso = findViewById(R.id.progreso);
        cardEstado = findViewById(R.id.cardEstado);
        cardLugar = findViewById(R.id.cardLugar);
        overlayInferior = findViewById(R.id.overlayInferior);
        tvEstado = findViewById(R.id.tvEstado);
        tvResultados = findViewById(R.id.tvResultados);
        btnEstadoAccion = findViewById(R.id.btnEstadoAccion);

        ubicacionClient = LocationServices.getFusedLocationProviderClient(this);
        places = new PlacesService(this);

        ((ChipGroup) findViewById(R.id.chipsCategoria)).setOnCheckedStateChangeListener((g, ids) -> {
            if (ids.isEmpty()) return;
            int id = ids.get(0);
            if (id == R.id.chip_talleres) categoria = CategoriaServicio.TALLERES;
            else if (id == R.id.chip_vulcanizadoras) categoria = CategoriaServicio.VULCANIZADORAS;
            else if (id == R.id.chip_otros) categoria = CategoriaServicio.OTROS;
            else categoria = CategoriaServicio.GASOLINERAS;
            haptic().click();
            limpiarMarcadores();
            if (mapa != null) buscarCercanos();
        });

        findViewById(R.id.fabBuscar).setOnClickListener(v -> {
            haptic().click();
            buscarCercanos();
        });
        findViewById(R.id.fabActualizar).setOnClickListener(v -> {
            haptic().click();
            buscarCercanos();
        });
        findViewById(R.id.fabUbicacion).setOnClickListener(v -> {
            haptic().click();
            centrarEnMiUbicacion();
        });
        findViewById(R.id.btnComoLlegar).setOnClickListener(v -> {
            haptic().confirmar();
            abrirComoLlegar();
        });

        if (!BuildConfig.MAPS_KEY_CONFIGURED) {
            // Sin clave no se carga el mapa ni se hacen consultas: solo se explica qué falta.
            mostrarEstado(getString(R.string.map_sin_api_key), null, null);
            return;
        }

        SupportMapFragment fragmento = (SupportMapFragment) getSupportFragmentManager().findFragmentByTag(TAG_MAPA);
        if (fragmento == null) {
            fragmento = SupportMapFragment.newInstance();
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.mapContainer, fragmento, TAG_MAPA).commit();
        }
        fragmento.getMapAsync(this);
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mapa = googleMap;
        mapa.getUiSettings().setZoomControlsEnabled(true);
        mapa.getUiSettings().setZoomGesturesEnabled(true);
        mapa.getUiSettings().setScrollGesturesEnabled(true);
        mapa.getUiSettings().setCompassEnabled(true);
        mapa.getUiSettings().setMyLocationButtonEnabled(false); // usamos nuestro propio botón
        mapa.getUiSettings().setMapToolbarEnabled(false);
        mapa.moveCamera(CameraUpdateFactory.newLatLngZoom(VISTA_INICIAL, 5f));

        // Mantiene los controles de Google (logo, zoom) por encima de los botones propios.
        final int arriba = dp(56);
        overlayInferior.addOnLayoutChangeListener((v, l, t, r, b, ol, ot, or, ob) -> {
            if (mapa != null) mapa.setPadding(0, arriba, 0, v.getHeight());
        });

        mapa.setOnMarkerClickListener(marker -> {
            LugarServicio lugar = marcadores.get(marker);
            if (lugar == null) return false;
            haptic().click();
            mostrarLugar(lugar);
            return false; // comportamiento por defecto: ventana informativa + centrar
        });
        mapa.setOnMapClickListener(p -> ocultarLugar());

        if (!tienePermiso()) {
            mostrarEstado(getString(R.string.map_sin_permiso), getString(R.string.btn_conceder_permiso), this::pedirPermiso);
            pedirPermiso();
        } else {
            habilitarCapaUbicacion();
            buscarCercanos();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (esperandoAjustes && mapa != null) {
            esperandoAjustes = false;
            if (tienePermiso()) habilitarCapaUbicacion();
            buscarCercanos();
        }
    }

    @Override
    protected void onDestroy() {
        if (cancelacionUbicacion != null) cancelacionUbicacion.cancel();
        if (places != null) places.cerrar();
        super.onDestroy();
    }

    // ------------------------------------------------------------------ permisos y ubicación

    private boolean tienePermiso() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void pedirPermiso() {
        permisoLauncher.launch(new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION});
    }

    private void abrirAjustesApp() {
        esperandoAjustes = true;
        startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", getPackageName(), null)));
    }

    private void abrirAjustesGps() {
        esperandoAjustes = true;
        startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
    }

    @SuppressLint("MissingPermission")
    private void habilitarCapaUbicacion() {
        // La capa nativa dibuja el punto azul de "mi ubicación".
        if (mapa != null && tienePermiso()) mapa.setMyLocationEnabled(true);
    }

    private boolean gpsActivo() {
        LocationManager lm = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        return lm != null && LocationManagerCompat.isLocationEnabled(lm);
    }

    private boolean hayConexion() {
        ConnectivityManager cm = (ConnectivityManager) getSystemService(Context.CONNECTIVITY_SERVICE);
        if (cm == null) return false;
        NetworkCapabilities nc = cm.getNetworkCapabilities(cm.getActiveNetwork());
        return nc != null && nc.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET);
    }

    /** Entrega la ubicación actual o null si no se pudo obtener. */
    @SuppressLint("MissingPermission")
    private void obtenerUbicacion(Consumer<Location> resultado) {
        if (cancelacionUbicacion != null) cancelacionUbicacion.cancel();
        cancelacionUbicacion = new CancellationTokenSource();
        ubicacionClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cancelacionUbicacion.getToken())
                .addOnSuccessListener(this, loc -> {
                    if (loc != null) {
                        resultado.accept(loc);
                    } else {
                        ubicacionClient.getLastLocation()
                                .addOnSuccessListener(this, resultado::accept)
                                .addOnFailureListener(this, e -> resultado.accept(null));
                    }
                })
                .addOnFailureListener(this, e -> resultado.accept(null));
    }

    private void centrarEnMiUbicacion() {
        if (mapa == null) {
            mostrarEstado(getString(R.string.map_sin_api_key), null, null);
            return;
        }
        if (!tienePermiso()) {
            mostrarEstado(getString(R.string.map_sin_permiso), getString(R.string.btn_conceder_permiso), this::pedirPermiso);
            pedirPermiso();
            return;
        }
        if (!gpsActivo()) {
            mostrarEstado(getString(R.string.map_gps_desactivado), getString(R.string.btn_activar_gps), this::abrirAjustesGps);
            return;
        }
        ocultarEstado();
        obtenerUbicacion(loc -> {
            if (loc == null) {
                mostrarEstado(getString(R.string.map_sin_ubicacion), getString(R.string.btn_reintentar), this::centrarEnMiUbicacion);
                return;
            }
            miUbicacion = loc;
            mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(new LatLng(loc.getLatitude(), loc.getLongitude()), 15f));
        });
    }

    // ------------------------------------------------------------------ búsqueda

    private void buscarCercanos() {
        if (mapa == null) {
            mostrarEstado(getString(R.string.map_sin_api_key), null, null);
            return;
        }
        ocultarEstado();
        if (!tienePermiso()) {
            mostrarEstado(getString(R.string.map_sin_permiso), getString(R.string.btn_conceder_permiso), this::pedirPermiso);
            pedirPermiso();
            return;
        }
        if (!gpsActivo()) {
            mostrarEstado(getString(R.string.map_gps_desactivado), getString(R.string.btn_activar_gps), this::abrirAjustesGps);
            return;
        }
        if (!hayConexion()) {
            mostrarEstado(getString(R.string.map_sin_conexion), getString(R.string.btn_reintentar), this::buscarCercanos);
            return;
        }
        final int solicitud = ++solicitudActual;
        setCargando(true);
        obtenerUbicacion(loc -> {
            if (isDestroyed() || solicitud != solicitudActual) return;
            if (loc == null) {
                setCargando(false);
                mostrarEstado(getString(R.string.map_sin_ubicacion), getString(R.string.btn_reintentar), this::buscarCercanos);
                return;
            }
            miUbicacion = loc;
            ejecutarBusqueda(loc, solicitud);
        });
    }

    private void ejecutarBusqueda(Location loc, int solicitud) {
        final CategoriaServicio cat = categoria;
        places.buscar(cat, loc.getLatitude(), loc.getLongitude(), RADIO_METROS, new PlacesService.Callback() {
            @Override
            public void onExito(List<LugarServicio> lugares) {
                if (isDestroyed() || solicitud != solicitudActual) return;
                setCargando(false);
                mostrarResultados(cat, lugares, loc);
            }

            @Override
            public void onError(int tipo, int codigoHttp, String detalle) {
                if (isDestroyed() || solicitud != solicitudActual) return;
                setCargando(false);
                String reintentar = getString(R.string.btn_reintentar);
                switch (tipo) {
                    case PlacesService.ERROR_SIN_CONEXION:
                        mostrarEstado(getString(R.string.map_sin_conexion), reintentar, ServiciosMapActivity.this::buscarCercanos);
                        break;
                    case PlacesService.ERROR_SIN_API_KEY:
                        mostrarEstado(getString(R.string.map_sin_api_key), null, null);
                        break;
                    case PlacesService.ERROR_HTTP:
                        mostrarEstado(getString(R.string.map_error_servicio, codigoHttp, detalle == null ? "" : detalle),
                                reintentar, ServiciosMapActivity.this::buscarCercanos);
                        break;
                    default:
                        mostrarEstado(getString(R.string.map_error_generico), reintentar, ServiciosMapActivity.this::buscarCercanos);
                }
            }
        });
    }

    private void mostrarResultados(CategoriaServicio cat, List<LugarServicio> lugares, Location loc) {
        limpiarMarcadores();
        LatLng yo = new LatLng(loc.getLatitude(), loc.getLongitude());
        String radio = LugarServicio.formatearDistancia(RADIO_METROS);

        if (lugares.isEmpty()) {
            tvResultados.setVisibility(View.GONE);
            mostrarEstado(getString(R.string.map_sin_resultados, radio), null, null);
            mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(yo, 14f));
            return;
        }

        BitmapDescriptor icono = iconoDe(cat);
        LatLngBounds.Builder limites = new LatLngBounds.Builder().include(yo);
        for (LugarServicio l : lugares) {
            LatLng pos = new LatLng(l.latitud, l.longitud);
            Marker m = mapa.addMarker(new MarkerOptions()
                    .position(pos)
                    .title(nombreDe(l))
                    .snippet(LugarServicio.formatearDistancia(l.distanciaMetros) + " · "
                            + (l.direccion != null ? l.direccion : getString(R.string.lugar_sin_direccion)))
                    .icon(icono)
                    .anchor(0.5f, 0.5f)
                    .infoWindowAnchor(0.5f, 0f));
            if (m != null) marcadores.put(m, l);
            limites.include(pos);
        }
        tvResultados.setText(getString(R.string.map_resultados, lugares.size(), radio));
        tvResultados.setVisibility(View.VISIBLE);

        try {
            mapa.animateCamera(CameraUpdateFactory.newLatLngBounds(limites.build(), dp(48)));
        } catch (IllegalStateException e) {
            mapa.animateCamera(CameraUpdateFactory.newLatLngZoom(yo, 14f));
        }
    }

    private void limpiarMarcadores() {
        if (mapa != null) {
            for (Marker m : marcadores.keySet()) m.remove();
        }
        marcadores.clear();
        tvResultados.setVisibility(View.GONE);
        ocultarLugar();
    }

    // ------------------------------------------------------------------ tarjeta del lugar

    private String nombreDe(LugarServicio l) {
        return l.nombre != null && !l.nombre.isEmpty() ? l.nombre : getString(R.string.lugar_sin_nombre);
    }

    private void mostrarLugar(LugarServicio l) {
        seleccionado = l;
        ImageView icono = findViewById(R.id.ivLugarIcono);
        icono.setImageResource(l.categoria.icono);
        icono.setColorFilter(ContextCompat.getColor(this, l.categoria.color));
        ((TextView) findViewById(R.id.tvLugarNombre)).setText(nombreDe(l));
        ((TextView) findViewById(R.id.tvLugarDireccion)).setText(
                l.direccion != null ? l.direccion : getString(R.string.lugar_sin_direccion));

        StringBuilder detalle = new StringBuilder(getString(R.string.lugar_distancia,
                LugarServicio.formatearDistancia(l.distanciaMetros)));
        if (l.calificacion != null) {
            detalle.append("   ").append(String.format(Locale.getDefault(),
                    getString(R.string.lugar_calificacion), l.calificacion, l.cantidadCalificaciones));
        }
        ((TextView) findViewById(R.id.tvLugarDetalle)).setText(detalle);

        TextView abierto = findViewById(R.id.tvLugarAbierto);
        if (l.abiertoAhora == null) {
            abierto.setVisibility(View.GONE);
        } else {
            boolean si = l.abiertoAhora;
            abierto.setText(si ? R.string.lugar_abierto : R.string.lugar_cerrado);
            abierto.setBackgroundResource(si ? R.drawable.bg_chip_success : R.drawable.bg_chip_error);
            abierto.setTextColor(ContextCompat.getColor(this, si ? R.color.vc_success : R.color.vc_error));
            abierto.setVisibility(View.VISIBLE);
        }
        cardLugar.setVisibility(View.VISIBLE);
    }

    private void ocultarLugar() {
        seleccionado = null;
        cardLugar.setVisibility(View.GONE);
    }

    /** Abre Google Maps con la ruta hacia el lugar seleccionado. */
    private void abrirComoLlegar() {
        if (seleccionado == null) return;
        String url = "https://www.google.com/maps/dir/?api=1&destination="
                + seleccionado.latitud + "," + seleccionado.longitud;
        if (seleccionado.id != null) url += "&destination_place_id=" + Uri.encode(seleccionado.id);
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        try {
            intent.setPackage("com.google.android.apps.maps");
            startActivity(intent);
        } catch (ActivityNotFoundException sinApp) {
            try {
                intent.setPackage(null); // navegador como alternativa
                startActivity(intent);
            } catch (ActivityNotFoundException sinNada) {
                Toast.makeText(this, R.string.map_sin_app_mapas, Toast.LENGTH_LONG).show();
            }
        }
    }

    // ------------------------------------------------------------------ estado e iconos

    private void setCargando(boolean cargando) {
        if (cargando) progreso.show(); else progreso.hide();
        findViewById(R.id.fabBuscar).setEnabled(!cargando);
        findViewById(R.id.fabActualizar).setEnabled(!cargando);
    }

    private void mostrarEstado(String mensaje, String textoAccion, Runnable accion) {
        tvEstado.setText(mensaje);
        if (textoAccion != null && accion != null) {
            btnEstadoAccion.setText(textoAccion);
            btnEstadoAccion.setOnClickListener(v -> {
                haptic().click();
                accion.run();
            });
            btnEstadoAccion.setVisibility(View.VISIBLE);
        } else {
            btnEstadoAccion.setVisibility(View.GONE);
        }
        cardEstado.setVisibility(View.VISIBLE);
    }

    private void ocultarEstado() {
        cardEstado.setVisibility(View.GONE);
    }

    private int dp(int valor) {
        return Math.round(valor * getResources().getDisplayMetrics().density);
    }

    /** Marcador circular de color con el icono de la categoría (se dibuja una vez por categoría). */
    private BitmapDescriptor iconoDe(CategoriaServicio cat) {
        BitmapDescriptor existente = iconos.get(cat);
        if (existente != null) return existente;

        int tam = dp(40);
        Bitmap bmp = Bitmap.createBitmap(tam, tam, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bmp);
        Paint pincel = new Paint(Paint.ANTI_ALIAS_FLAG);
        pincel.setColor(Color.WHITE);
        canvas.drawCircle(tam / 2f, tam / 2f, tam / 2f, pincel);
        pincel.setColor(ContextCompat.getColor(this, cat.color));
        canvas.drawCircle(tam / 2f, tam / 2f, tam / 2f - dp(2), pincel);

        Drawable d = ContextCompat.getDrawable(this, cat.icono);
        if (d != null) {
            d = d.mutate();
            d.setTint(Color.WHITE);
            int pad = dp(10);
            d.setBounds(pad, pad, tam - pad, tam - pad);
            d.draw(canvas);
        }
        BitmapDescriptor icono = BitmapDescriptorFactory.fromBitmap(bmp);
        iconos.put(cat, icono);
        return icono;
    }
}
