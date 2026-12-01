package com.agrolab.web_frontend.util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Catalogo unico del departamento de Arequipa y sus 8 provincias.
 * Lima ya no forma parte del sistema.
 */
public final class ArequipaProvincias {

    public static final String DEPARTAMENTO = "Arequipa";

    public static final List<String> NOMBRES = List.of(
            "Arequipa",
            "Camaná",
            "Caravelí",
            "Castilla",
            "Caylloma",
            "Condesuyos",
            "Islay",
            "La Unión"
    );

    private static final Map<String, double[]> COORDENADAS = new LinkedHashMap<>();

    static {
        COORDENADAS.put("Arequipa", new double[]{-16.4090, -71.5375});
        COORDENADAS.put("Camaná", new double[]{-16.6239, -72.7111});
        COORDENADAS.put("Caravelí", new double[]{-15.7725, -73.3653});
        COORDENADAS.put("Castilla", new double[]{-15.7194, -72.4842});
        COORDENADAS.put("Caylloma", new double[]{-15.6378, -71.6025});
        COORDENADAS.put("Condesuyos", new double[]{-15.8200, -72.9000});
        COORDENADAS.put("Islay", new double[]{-17.0219, -72.0147});
        COORDENADAS.put("La Unión", new double[]{-15.2000, -72.9000});
    }

    private ArequipaProvincias() {
    }

    public static List<Map<String, Object>> opciones() {
        List<Map<String, Object>> opciones = new ArrayList<>();
        for (String nombre : NOMBRES) {
            double[] coordenadas = COORDENADAS.get(nombre);
            Map<String, Object> opcion = new LinkedHashMap<>();
            opcion.put("nombre", nombre);
            opcion.put("latitud", coordenadas[0]);
            opcion.put("longitud", coordenadas[1]);
            opciones.add(opcion);
        }
        return opciones;
    }

    public static boolean esValida(String provincia) {
        return provincia != null && NOMBRES.contains(provincia.trim());
    }
}
