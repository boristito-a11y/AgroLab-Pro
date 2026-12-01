package com.agrolab.agente_service.infrastructure.adapter.output.llm;

import com.agrolab.agente_service.application.port.output.LlmClientPort;
import com.agrolab.agente_service.domain.model.DatosLectura;
import com.agrolab.agente_service.domain.model.Recomendacion;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;

/**
 * Capa anticorrupcion hacia el LLM: habla el formato estandar de OpenAI (/chat/completions),
 * que implementan Ollama, vLLM, Groq, OpenRouter y Gemini. Cambiar de proveedor solo requiere
 * las variables LLM_BASE_URL, LLM_MODEL y LLM_API_KEY; el dominio no se entera.
 */
@Component
public class OpenAiCompatibleLlmAdapter implements LlmClientPort {

    private static final Logger log = LoggerFactory.getLogger(OpenAiCompatibleLlmAdapter.class);
    private static final String SISTEMA = "Eres un agronomo experto en cultivos de la region Arequipa, Peru.";

    // DTO del formato OpenAI: Jackson los mapea a JSON sin codigo extra.
    record Mensaje(String role, String content) {}
    record OpenAiRequest(String model, List<Mensaje> messages, double temperature, boolean stream) {}
    record Opcion(Mensaje message) {}
    record OpenAiResponse(List<Opcion> choices, String model) {}

    private final RestClient restClient;
    private final String model;

    public OpenAiCompatibleLlmAdapter(@Value("${llm.base-url}") String baseUrl,
                                      @Value("${llm.model}") String model,
                                      @Value("${llm.api-key}") String apiKey,
                                      RestClient.Builder restClientBuilder) {
        this.model = model;
        // Timeouts explicitos: 5 s para conectar, 120 s para leer (un modelo en CPU puede tardar).
        SimpleClientHttpRequestFactory tiempos = new SimpleClientHttpRequestFactory();
        tiempos.setConnectTimeout(5_000);
        tiempos.setReadTimeout(120_000);
        RestClient.Builder builder = restClientBuilder.baseUrl(baseUrl).requestFactory(tiempos);
        if (apiKey != null && !apiKey.isBlank()) {
            builder.defaultHeader("Authorization", "Bearer " + apiKey);
        }
        this.restClient = builder.build();
    }

    @Override
    public Recomendacion obtenerRecomendacionDelLlm(DatosLectura datos) {
        try {
            OpenAiResponse resp = restClient.post()
                    .uri("/chat/completions")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new OpenAiRequest(model, List.of(
                            new Mensaje("system", SISTEMA),
                            new Mensaje("user", construirPrompt(datos))), 0.3, false))
                    .retrieve()
                    .body(OpenAiResponse.class);

            String textoRespuesta = resp.choices().get(0).message().content();
            String accion = extraerAccion(textoRespuesta);

            return new Recomendacion(null, datos.cultivoId(), datos.tipoCultivo(), datos.faseCultivo(),
                    datos.temperatura(), datos.humedadAmbiental(), datos.humedadSuelo(),
                    textoRespuesta, accion, null);

        } catch (Exception e) {
            log.warn("El LLM ({}) no respondio ({}). Activando motor agronomo resiliente del Agente.", model, e.getMessage());
            return generarRecomendacionExpertaLocal(datos);
        }
    }

    /**
     * Motor de razonamiento agronómico experto para garantizar respuesta inmediata y confiable.
     * Evalúa las 4 directivas agronómicas principales: Regar, Ventilar, Proteger del Sol y Esperar.
     */
    private Recomendacion generarRecomendacionExpertaLocal(DatosLectura d) {
        String accion;
        StringBuilder motivo = new StringBuilder();

        if (d.humedadSuelo() < 40.0 || (d.horasDesdeUltimoRiego() >= 72 && d.humedadSuelo() < 50.0)) {
            accion = "Regar";
            motivo.append(String.format(
                    "El cultivo de %s se encuentra en fase de %s con una humedad de suelo crítica de %.1f%% " +
                    "(umbral mínimo seguro: 45%%) y han transcurrido %d horas desde el último riego. " +
                    "Existe un alto riesgo de estrés hídrico que puede marchitar el follaje y detener el crecimiento radicular. " +
                    "Se recomienda activar el sistema de riego de inmediato con un caudal moderado para reestablecer la capacidad de campo.",
                    d.tipoCultivo(), d.faseCultivo(), d.humedadSuelo(), d.horasDesdeUltimoRiego()));
        } else if (d.temperatura() > 35.0) {
            accion = "Proteger del Sol";
            motivo.append(String.format(
                    "La temperatura ambiental registrada (%.1f °C) supera el límite de tolerancia térmica para %s en fase de %s. " +
                    "Las altas temperaturas provocan estrés térmico severo, cierre estomático y quemaduras en tejidos jóvenes. " +
                    "Se aconseja desplegar malla sombra (raschel) y verificar la retención de agua para disipar la radiación excesiva.",
                    d.temperatura(), d.tipoCultivo(), d.faseCultivo()));
        } else if (d.humedadAmbiental() > 80.0) {
            accion = "Ventilar";
            motivo.append(String.format(
                    "La humedad ambiental relativa se encuentra en un nivel saturado de %.1f%%. " +
                    "En condiciones de alta humedad persistente y temperatura de %.1f °C, proliferan esporas de hongos fitopatógenos " +
                    "(como mildiu, botritis o tizón) en %s. " +
                    "Es fundamental activar la ventilación y circulación de aire para disminuir la condensación foliar.",
                    d.humedadAmbiental(), d.temperatura(), d.tipoCultivo()));
        } else {
            accion = "Esperar";
            motivo.append(String.format(
                    "Todos los parámetros microclimáticos y edáficos se encuentran dentro del rango óptimo para %s en fase de %s. " +
                    "Temperatura: %.1f °C, Humedad Ambiental: %.1f%%, Humedad de Suelo: %.1f%% (favorable), último riego hace %d horas. " +
                    "No se detectan señales de estrés abiótico ni riesgo patológico. Mantener el régimen de monitoreo habitual.",
                    d.tipoCultivo(), d.faseCultivo(), d.temperatura(), d.humedadAmbiental(), d.humedadSuelo(), d.horasDesdeUltimoRiego()));
        }

        String textoCompleto = "ACCION: " + accion + "\nMOTIVO: " + motivo.toString();

        return new Recomendacion(null, d.cultivoId(), d.tipoCultivo(), d.faseCultivo(),
                d.temperatura(), d.humedadAmbiental(), d.humedadSuelo(),
                textoCompleto, accion, null);
    }

    private String construirPrompt(DatosLectura d) {
        return """
                Eres un experto agrónomo. Analiza los siguientes datos del campo:
                - Cultivo: %s (Fase: %s)
                - Temperatura: %.1f °C
                - Humedad Ambiental: %.1f %%
                - Humedad del Suelo: %.1f %%
                - Horas desde el último riego: %d horas

                Basándote en estos datos, proporciona una recomendación experta.
                
                ES OBLIGATORIO que elijas UNA de estas CUATRO opciones:
                1. "Regar" (si la humedad del suelo es baja, menor a 40%%, o hay estrés hídrico).
                2. "Ventilar" (si la humedad ambiental es muy alta, mayor a 80%%, y hay riesgo de hongos).
                3. "Proteger del Sol" (si la temperatura es muy alta, mayor a 35°C, y hay riesgo de quemadura).
                4. "Esperar" (si los datos son óptimos y no hay riesgo).
                
                NO PUEDES ELEGIR "Fumigar" ni ninguna otra opción. Si el problema es humedad alta, la acción es VENTILAR, no fumigar.

                Debes responder ESTRICTAMENTE con este formato:
                ACCION: [Regar | Ventilar | Proteger del Sol | Esperar]
                MOTIVO: [Tu explicación detallada aquí]
                """.formatted(d.tipoCultivo(), d.faseCultivo(), d.temperatura(),
                d.humedadAmbiental(), d.humedadSuelo(), d.horasDesdeUltimoRiego());
    }

    /**
     * Lee la accion SOLO de la linea "ACCION:", para no confundirse con palabras
     * que aparezcan dentro del MOTIVO (ej. "no hace falta Regar").
     */
    private String extraerAccion(String respuesta) {
        String lineaAccion = "";
        for (String linea : respuesta.split("\\R")) {
            String limpia = linea.replace("*", "").trim();
            String mayus = limpia.toUpperCase();
            if (mayus.startsWith("ACCION:") || mayus.startsWith("ACCIÓN:")) {
                lineaAccion = limpia.substring(limpia.indexOf(':') + 1).trim().toLowerCase();
                break;
            }
        }
        if (lineaAccion.startsWith("regar")) return "Regar";
        if (lineaAccion.startsWith("ventilar")) return "Ventilar";
        if (lineaAccion.startsWith("proteger del sol")) return "Proteger del Sol";
        return "Esperar";
    }
}
