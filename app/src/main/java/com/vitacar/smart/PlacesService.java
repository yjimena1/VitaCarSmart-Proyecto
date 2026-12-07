package com.vitacar.smart;

import android.content.Context;
import android.content.pm.PackageInfo;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.location.Location;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Cliente mínimo de Google Places API (New) por REST, sin librerías adicionales.
 *
 *  - Nearby Search:  POST https://places.googleapis.com/v1/places:searchNearby
 *  - Text Search:    POST https://places.googleapis.com/v1/places:searchText
 *
 * La clave sale de BuildConfig.PLACES_API_KEY (generada por Gradle desde local.properties).
 * Si la clave tiene restricción "Aplicaciones Android", Google exige enviar el paquete y la
 * huella SHA-1 del certificado; se envían en las cabeceras X-Android-Package / X-Android-Cert.
 *
 * Todo el trabajo de red se hace en un hilo secundario; los callbacks llegan al hilo principal.
 */
public final class PlacesService {

    public static final int ERROR_SIN_CONEXION = 1;
    public static final int ERROR_SIN_API_KEY = 2;
    public static final int ERROR_HTTP = 3;
    public static final int ERROR_RESPUESTA = 4;

    public interface Callback {
        void onExito(List<LugarServicio> lugares);

        /** @param codigoHttp código HTTP si tipo == ERROR_HTTP; 0 en los demás casos. */
        void onError(int tipo, int codigoHttp, String detalle);
    }

    private static final String URL_NEARBY = "https://places.googleapis.com/v1/places:searchNearby";
    private static final String URL_TEXTO = "https://places.googleapis.com/v1/places:searchText";
    private static final String CAMPOS = "places.id,places.displayName,places.formattedAddress,"
            + "places.location,places.rating,places.userRatingCount,places.currentOpeningHours";

    private final Context appContext;
    private final ExecutorService hilo = Executors.newSingleThreadExecutor();
    private final Handler principal = new Handler(Looper.getMainLooper());

    public PlacesService(Context context) {
        this.appContext = context.getApplicationContext();
    }

    public void cerrar() {
        hilo.shutdownNow();
    }

    public void buscar(CategoriaServicio categoria, double lat, double lng, int radioMetros, Callback callback) {
        final String clave = BuildConfig.PLACES_API_KEY;
        if (clave == null || clave.isEmpty()) {
            callback.onError(ERROR_SIN_API_KEY, 0, null);
            return;
        }
        hilo.execute(() -> {
            try {
                String cuerpo = construirCuerpo(categoria, lat, lng, radioMetros);
                String url = categoria.esBusquedaPorTexto() ? URL_TEXTO : URL_NEARBY;
                Respuesta r = post(url, clave, cuerpo);
                if (r.codigo >= 200 && r.codigo < 300) {
                    List<LugarServicio> lugares = parsear(r.cuerpo, categoria, lat, lng,
                            categoria.esBusquedaPorTexto() ? radioMetros * 2f : Float.MAX_VALUE);
                    principal.post(() -> callback.onExito(lugares));
                } else {
                    String detalle = extraerMensajeError(r.cuerpo);
                    principal.post(() -> callback.onError(ERROR_HTTP, r.codigo, detalle));
                }
            } catch (IOException e) {
                principal.post(() -> callback.onError(ERROR_SIN_CONEXION, 0, e.getMessage()));
            } catch (JSONException e) {
                principal.post(() -> callback.onError(ERROR_RESPUESTA, 0, e.getMessage()));
            } catch (RuntimeException e) {
                principal.post(() -> callback.onError(ERROR_RESPUESTA, 0, e.getMessage()));
            }
        });
    }

    private String construirCuerpo(CategoriaServicio cat, double lat, double lng, int radio) throws JSONException {
        JSONObject centro = new JSONObject().put("latitude", lat).put("longitude", lng);
        JSONObject circulo = new JSONObject().put("center", centro).put("radius", (double) radio);
        JSONObject area = new JSONObject().put("circle", circulo);
        JSONObject cuerpo = new JSONObject().put("languageCode", "es");
        if (cat.esBusquedaPorTexto()) {
            cuerpo.put("textQuery", cat.textoBusqueda);
            cuerpo.put("locationBias", area);
        } else {
            JSONArray tipos = new JSONArray();
            for (String t : cat.tiposPlaces) tipos.put(t);
            cuerpo.put("includedTypes", tipos);
            cuerpo.put("maxResultCount", 20);
            cuerpo.put("rankPreference", "DISTANCE");
            cuerpo.put("locationRestriction", area);
        }
        return cuerpo.toString();
    }

    private static final class Respuesta {
        final int codigo;
        final String cuerpo;

        Respuesta(int codigo, String cuerpo) {
            this.codigo = codigo;
            this.cuerpo = cuerpo;
        }
    }

    private Respuesta post(String direccion, String clave, String cuerpo) throws IOException {
        HttpURLConnection con = (HttpURLConnection) new URL(direccion).openConnection();
        try {
            con.setRequestMethod("POST");
            con.setConnectTimeout(10_000);
            con.setReadTimeout(15_000);
            con.setDoOutput(true);
            con.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            con.setRequestProperty("X-Goog-Api-Key", clave);
            con.setRequestProperty("X-Goog-FieldMask", CAMPOS);
            // Necesarias si la clave está restringida a "Aplicaciones Android".
            con.setRequestProperty("X-Android-Package", appContext.getPackageName());
            String sha1 = huellaSha1();
            if (sha1 != null) con.setRequestProperty("X-Android-Cert", sha1);

            try (OutputStream out = con.getOutputStream()) {
                out.write(cuerpo.getBytes(StandardCharsets.UTF_8));
            }
            int codigo = con.getResponseCode();
            InputStream in = codigo >= 400 ? con.getErrorStream() : con.getInputStream();
            return new Respuesta(codigo, in == null ? "" : leer(in));
        } finally {
            con.disconnect();
        }
    }

    private static String leer(InputStream in) throws IOException {
        StringBuilder sb = new StringBuilder();
        try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            String linea;
            while ((linea = br.readLine()) != null) sb.append(linea).append('\n');
        }
        return sb.toString();
    }

    private static String extraerMensajeError(String cuerpo) {
        try {
            String m = new JSONObject(cuerpo).getJSONObject("error").optString("message", "");
            return m.length() > 220 ? m.substring(0, 220) + "…" : m;
        } catch (JSONException e) {
            return "";
        }
    }

    private static List<LugarServicio> parsear(String json, CategoriaServicio cat, double lat, double lng,
                                               float maxDistancia) throws JSONException {
        List<LugarServicio> lista = new ArrayList<>();
        JSONArray lugares = new JSONObject(json).optJSONArray("places");
        if (lugares == null) return lista; // Google omite "places" cuando no hay resultados.

        for (int i = 0; i < lugares.length(); i++) {
            JSONObject p = lugares.getJSONObject(i);
            JSONObject loc = p.optJSONObject("location");
            if (loc == null || !loc.has("latitude") || !loc.has("longitude")) continue; // sin coordenadas reales: se descarta

            double pLat = loc.getDouble("latitude");
            double pLng = loc.getDouble("longitude");
            float[] dist = new float[1];
            Location.distanceBetween(lat, lng, pLat, pLng, dist);
            if (dist[0] > maxDistancia) continue;

            JSONObject nombreObj = p.optJSONObject("displayName");
            String nombre = nombreObj == null ? null : nombreObj.optString("text", null);
            String direccion = p.optString("formattedAddress", null);
            Double rating = p.has("rating") ? p.optDouble("rating") : null;
            int cantidad = p.optInt("userRatingCount", 0);
            Boolean abierto = null;
            JSONObject horario = p.optJSONObject("currentOpeningHours");
            if (horario != null && horario.has("openNow")) abierto = horario.optBoolean("openNow");

            lista.add(new LugarServicio(p.optString("id", null), nombre, direccion, pLat, pLng,
                    rating, cantidad, abierto, cat, dist[0]));
        }
        Collections.sort(lista, (a, b) -> Float.compare(a.distanciaMetros, b.distanciaMetros));
        return lista;
    }

    /** Huella SHA-1 del certificado con que está firmada la app (hex en mayúsculas, sin ":"). */
    private String huellaSha1() {
        try {
            PackageManager pm = appContext.getPackageManager();
            String paquete = appContext.getPackageName();
            Signature[] firmas;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                PackageInfo pi = pm.getPackageInfo(paquete, PackageManager.GET_SIGNING_CERTIFICATES);
                SigningInfo si = pi.signingInfo;
                if (si == null) return null;
                firmas = si.hasMultipleSigners() ? si.getApkContentsSigners() : si.getSigningCertificateHistory();
            } else {
                @SuppressWarnings("deprecation")
                PackageInfo pi = pm.getPackageInfo(paquete, PackageManager.GET_SIGNATURES);
                @SuppressWarnings("deprecation")
                Signature[] s = pi.signatures;
                firmas = s;
            }
            if (firmas == null || firmas.length == 0) return null;
            byte[] digest = MessageDigest.getInstance("SHA-1").digest(firmas[0].toByteArray());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) sb.append(String.format(Locale.US, "%02X", b));
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }
}
