package com.agrolab.agente_service.application.service;

import com.agrolab.agente_service.application.port.input.AgenteUseCase;
import com.agrolab.agente_service.application.port.output.AgenteRepositoryPort;
import com.agrolab.agente_service.application.port.output.LlmClientPort;
import com.agrolab.agente_service.domain.model.DatosLectura;
import com.agrolab.agente_service.domain.model.Recomendacion;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class AgenteService implements AgenteUseCase {

    private static final Set<String> ACCIONES_FISICAS =
            Set.of("Regar", "Ventilar", "Proteger del Sol", "Tapar");
    private static final long HORAS_VENTANA_REPETICION = 24;
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter FORMATO_MES = DateTimeFormatter.ofPattern("yyyy-MM");

    private final LlmClientPort llmClient;
    private final AgenteRepositoryPort repository;

    public AgenteService(LlmClientPort llmClient, AgenteRepositoryPort repository) {
        this.llmClient = llmClient;
        this.repository = repository;
    }

    @Override
    public Recomendacion generarRecomendacion(DatosLectura datos) {
        // 1. El LLM (o el motor experto) genera la recomendacion base
        Recomendacion recomendacionBase = llmClient.obtenerRecomendacionDelLlm(datos);

        // 2. Verificar si la misma accion fisica ya se ejecuto o recomendo recientemente
        Optional<Recomendacion> ultimaOpt = repository.findUltimaPorCultivo(datos.cultivoId());
        boolean repetida = false;
        String advertencia = null;

        if (ultimaOpt.isPresent()) {
            Recomendacion ultima = ultimaOpt.get();
            boolean mismaAccion = ultima.accionSugerida() != null
                    && ultima.accionSugerida().equalsIgnoreCase(recomendacionBase.accionSugerida());
            boolean accionFisica = recomendacionBase.accionSugerida() != null
                    && ACCIONES_FISICAS.contains(recomendacionBase.accionSugerida());
            boolean reciente = ultima.fecha() != null
                    && ultima.fecha().isAfter(LocalDateTime.now().minusHours(HORAS_VENTANA_REPETICION));

            if (mismaAccion && accionFisica && (ultima.ejecutada() || reciente)) {
                repetida = true;
                advertencia = String.format(
                        "La accion \"%s\" ya fue %s el %s. Para evitar repetir una labor innecesaria, " +
                        "el sistema no permite volver a ejecutarla hasta que cambien las condiciones. " +
                        "Verifica la humedad y la temperatura actuales antes de insistir.",
                        recomendacionBase.accionSugerida(),
                        ultima.ejecutada() ? "ejecutada" : "recomendada",
                        ultima.fecha().format(FORMATO_FECHA)
                );
            }
        }

        String textoFinal = recomendacionBase.recomendacion();
        if (repetida) {
            textoFinal = "ADVERTENCIA: " + advertencia + "\n\n" + textoFinal;
        }

        // 3. Enriquecer con ID, fecha y banderas de control
        Recomendacion recomendacionFinal = new Recomendacion(
                null,
                datos.cultivoId(),
                datos.tipoCultivo(),
                datos.faseCultivo(),
                datos.temperatura(),
                datos.humedadAmbiental(),
                datos.humedadSuelo(),
                textoFinal,
                recomendacionBase.accionSugerida(),
                LocalDateTime.now(),
                false,
                repetida,
                advertencia,
                "PENDIENTE",
                null
        );

        // 4. Guardar en base de datos
        return repository.save(recomendacionFinal);
    }

    @Override
    public List<Recomendacion> listarHistorial() {
        return listarHistorial(null);
    }

    @Override
    public List<Recomendacion> listarHistorial(String mes) {
        rechazarPendientesVencidas();
        List<Recomendacion> historial = repository.findAll();
        if (mes == null || mes.isBlank()) {
            return historial;
        }
        return historial.stream()
                .filter(r -> r.fecha() != null && mes.equals(r.fecha().format(FORMATO_MES)))
                .toList();
    }

    @Override
    public Recomendacion obtenerRecomendacion(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RuntimeException("Recomendacion no encontrada"));
    }

    @Override
    public Recomendacion marcarEjecutada(Long id) {
        rechazarPendientesVencidas();
        Recomendacion actual = obtenerRecomendacion(id);
        if (!"PENDIENTE".equals(actual.estado())) {
            return actual;
        }
        return repository.marcarEjecutada(id);
    }

    @Override
    public Recomendacion rechazar(Long id, String justificacion) {
        if (justificacion == null || justificacion.isBlank()) {
            throw new IllegalArgumentException("Para rechazar la recomendacion debes indicar el motivo.");
        }
        Recomendacion r = obtenerRecomendacion(id);
        if (!"PENDIENTE".equals(r.estado())) {
            return r;
        }
        Recomendacion rechazada = new Recomendacion(
                r.id(), r.cultivoId(), r.tipoCultivo(), r.faseCultivo(),
                r.temperatura(), r.humedadAmbiental(), r.humedadSuelo(),
                r.recomendacion(), r.accionSugerida(), r.fecha(),
                false, r.accionRepetida(), r.advertencia(),
                "RECHAZADA", justificacion.trim());
        return repository.save(rechazada);
    }

    /**
     * Si el agricultor no responde en 1 minuto, la recomendacion se registra como
     * rechazada. La accion sugerida NO se ejecuta: esa conducta queda solo para
     * las alertas del administrador.
     */
    @Override
    @Scheduled(fixedDelay = 10000)
    public void rechazarPendientesVencidas() {
        LocalDateTime ahora = LocalDateTime.now();
        for (Recomendacion r : repository.findAll()) {
            if (!"PENDIENTE".equals(r.estado()) || r.fecha() == null) {
                continue;
            }
            if (ahora.isAfter(r.fecha().plusMinutes(1))) {
                repository.save(new Recomendacion(
                        r.id(), r.cultivoId(), r.tipoCultivo(), r.faseCultivo(),
                        r.temperatura(), r.humedadAmbiental(), r.humedadSuelo(),
                        r.recomendacion(), r.accionSugerida(), r.fecha(),
                        false, r.accionRepetida(), r.advertencia(),
                        "RECHAZADA", "Sin respuesta en 1 minuto."));
            }
        }
    }
}
