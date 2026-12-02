package com.agrolab.web_frontend.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Clima de una zona: el real de Open-Meteo o el que el administrador simula en /admin/simulador.
 */
@Component
public class ClimaClient {

    public static final String SIN_DATO = "--";
    private static final long VIGENCIA_MS = 60_000;

    private record Guardado(Map<String, Object> clima, long hasta) {
    }

    // shortcut: la simulacion vive en memoria y se pierde al reiniciar; pasar a Redis si hay varias instancias.
    private final Map<String, Map<String, Object>> simulados = new ConcurrentHashMap<>();
    private final Map<String, Guardado> reales = new ConcurrentHashMap<>();
    private final RestClient restClient = RestClient.builder()
            .baseUrl("https://api.open-meteo.com").requestFactory(HttpTiempos.de(5, 10)).build();

    public Map<String, Object> actual(Map<String, Object> zona) {
        Map<String, Object> simulado = simulados.get(String.valueOf(zona.get("provincia")));
        return simulado != null ? simulado : real(zona);
    }

    public Map<String, Map<String, Object>> simulados() {
        return Map.copyOf(simulados);
    }

    public void simular(String provincia, double temperatura, int humedad) {
        simulados.put(provincia, Map.of("temperatura", temperatura, "humedad", humedad, "simulado", true));
    }

    public void usarReal(String provincia) {
        simulados.remove(provincia);
    }

    private Map<String, Object> real(Map<String, Object> zona) {
        String clave = zona.get("latitud") + "," + zona.get("longitud");
        Guardado previo = reales.get(clave);
        if (previo != null && previo.hasta() > System.currentTimeMillis()) {
            return previo.clima();
        }
        try {
            Map<?, ?> respuesta = restClient.get()
                    .uri("/v1/forecast?latitude={lat}&longitude={lon}&current=temperature_2m,relative_humidity_2m",
                            zona.get("latitud"), zona.get("longitud"))
                    .retrieve().body(Map.class);
            Map<?, ?> datos = (Map<?, ?>) respuesta.get("current");
            Map<String, Object> clima = Map.of(
                    "temperatura", datos.get("temperature_2m"),
                    "humedad", datos.get("relative_humidity_2m"),
                    "simulado", false);
            reales.put(clave, new Guardado(clima, System.currentTimeMillis() + VIGENCIA_MS));
            return clima;
        } catch (Exception e) {
            return Map.of("temperatura", SIN_DATO, "humedad", SIN_DATO, "simulado", false);
        }
    }
}
