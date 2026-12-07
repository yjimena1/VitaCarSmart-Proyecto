package com.vitacar.smart;

/**
 * Categorías de lugares que se pueden buscar en el mapa.
 * Gasolineras, talleres y "otros servicios" usan tipos oficiales de Google Places
 * (búsqueda por cercanía). Las vulcanizadoras no tienen un tipo propio en Places,
 * por eso se buscan por texto.
 */
public enum CategoriaServicio {

    GASOLINERAS(R.string.cat_gasolineras, R.drawable.ic_fuel, R.color.vc_primary,
            new String[]{"gas_station"}, null),
    TALLERES(R.string.cat_talleres, R.drawable.ic_build, R.color.vc_dark,
            new String[]{"car_repair"}, null),
    VULCANIZADORAS(R.string.cat_vulcanizadoras, R.drawable.ic_tire, R.color.vc_warning,
            null, "vulcanizadora gomería"),
    OTROS(R.string.cat_otros, R.drawable.ic_place, R.color.vc_success,
            new String[]{"car_wash", "parking"}, null);

    public final int nombre;
    public final int icono;
    public final int color;
    /** Tipos de Google Places (Nearby Search). null si la categoría se busca por texto. */
    public final String[] tiposPlaces;
    /** Texto de búsqueda (Text Search). null si la categoría se busca por tipo. */
    public final String textoBusqueda;

    CategoriaServicio(int nombre, int icono, int color, String[] tiposPlaces, String textoBusqueda) {
        this.nombre = nombre;
        this.icono = icono;
        this.color = color;
        this.tiposPlaces = tiposPlaces;
        this.textoBusqueda = textoBusqueda;
    }

    public boolean esBusquedaPorTexto() {
        return textoBusqueda != null;
    }
}
