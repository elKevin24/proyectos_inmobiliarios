package com.inmobiliaria.terrenos.application.service.visual;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import com.inmobiliaria.terrenos.application.port.in.SincronizarContadoresProyectoUseCase;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PipelineEngineTest {

    private static final Long TENANT_ID = 10L;
    private static final Long TERRENO_ID = 1L;
    private static final Long PROYECTO_ID = 5L;

    @Mock
    private TerrenoRepository terrenoRepository;

    @Mock
    private SincronizarContadoresProyectoUseCase proyectoContadorService;

    @Mock
    private ActionExecutorRegistry actionExecutorRegistry;

    private PipelineEngine engine;
    private PipelineVisualConfig config;
    private Terreno terreno;
    private PipelineExecuteUseCase.ExecutionContext context;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper();
        engine = new PipelineEngine(mapper, terrenoRepository, proyectoContadorService,
                actionExecutorRegistry, new JsonLogicEvaluator(mapper));
        config = PipelineDefaultTemplate.defaultPipeline();

        terreno = Terreno.builder()
                .proyectoId(PROYECTO_ID)
                .numeroLote("L1")
                .manzana("A")
                .area(new BigDecimal("200.00"))
                .precioBase(new BigDecimal("100000"))
                .estado(EstadoTerreno.DISPONIBLE)
                .build();
        terreno.setId(TERRENO_ID);
        terreno.setTenantId(TENANT_ID);

        context = new PipelineExecuteUseCase.ExecutionContext(
                TENANT_ID, 7L, "vendedor@test.com", "corr-1", null, null, Map.of());

        lenient().when(terrenoRepository.findByIdAndTenantIdAndDeletedFalse(TERRENO_ID, TENANT_ID))
                .thenReturn(Optional.of(terreno));
    }

    private void executorOk() {
        ActionExecutorRegistry.ActionExecutor ok = (action, entityType, entityId, ctx) ->
                Map.of("ok", true, "type", action.getType());
        when(actionExecutorRegistry.getExecutor(anyString())).thenReturn(ok);
    }

    @Test
    void disponibleAApartado_aplicaEstadoYAcciones() {
        executorOk();

        PipelineExecuteUseCase.TransitionResult result = engine.executeTransition(
                "TERRENO", TERRENO_ID, "DISPONIBLE", "APARTADO", config, context);

        assertTrue(result.success(), () -> "errors: " + String.join(";", result.errors()));
        assertEquals("APARTADO", result.newStage());
        assertEquals(EstadoTerreno.APARTADO, terreno.getEstado());
        assertTrue(result.executedActions().length >= 2);
        verify(proyectoContadorService).sincronizarContadores(PROYECTO_ID);
        verify(terrenoRepository, atLeastOnce()).save(terreno);
    }

    @Test
    void transicionNoPermitida_fallaSinCambiarEstado() {
        PipelineExecuteUseCase.TransitionResult result = engine.executeTransition(
                "TERRENO", TERRENO_ID, "DISPONIBLE", "VENDIDO", config, context);

        assertFalse(result.success());
        assertEquals(EstadoTerreno.DISPONIBLE, terreno.getEstado());
        assertTrue(result.errors().length > 0);
    }

    @Test
    void etapaOrigenDistintaALaActual_falla() {
        PipelineExecuteUseCase.TransitionResult result = engine.executeTransition(
                "TERRENO", TERRENO_ID, "APARTADO", "VENDIDO", config, context);

        assertFalse(result.success());
        assertEquals(EstadoTerreno.DISPONIBLE, terreno.getEstado());
        assertTrue(result.errors().length > 0
                && result.errors()[0].contains("etapa actual"));
    }

    @Test
    void accionBloqueanteFalla_abortaTransicion() {
        ActionExecutorRegistry.ActionExecutor fails = (action, entityType, entityId, ctx) -> {
            throw new IllegalStateException("boom");
        };
        when(actionExecutorRegistry.getExecutor(anyString())).thenReturn(fails);

        PipelineExecuteUseCase.TransitionResult result = engine.executeTransition(
                "TERRENO", TERRENO_ID, "DISPONIBLE", "APARTADO", config, context);

        assertFalse(result.success());
        assertEquals(EstadoTerreno.DISPONIBLE, terreno.getEstado());
        assertTrue(result.errors().length > 0);
    }

    @Test
    void wipAlcanzado_fallaSinCambiarEstado() {
        config.getStages().stream()
                .filter(s -> "APARTADO".equals(s.getId()))
                .forEach(s -> s.setWipLimit(1));
        when(terrenoRepository.findByTenantIdAndEstadoAndDeletedFalse(TENANT_ID, EstadoTerreno.APARTADO))
                .thenReturn(java.util.List.of(new Terreno(), new Terreno()));

        PipelineExecuteUseCase.TransitionResult result = engine.executeTransition(
                "TERRENO", TERRENO_ID, "DISPONIBLE", "APARTADO", config, context);

        assertFalse(result.success());
        assertEquals(EstadoTerreno.DISPONIBLE, terreno.getEstado());
        assertTrue(result.errors().length > 0 && result.errors()[0].contains("WIP"));
    }

    @Test
    void campoRequeridoAusente_fallaYConContexto_pasa() {
        config.getStages().stream()
                .filter(s -> "APARTADO".equals(s.getId()))
                .forEach(s -> s.setRequiredFields(java.util.List.of("clienteNombre")));
        executorOk();

        PipelineExecuteUseCase.TransitionResult sinDato = engine.executeTransition(
                "TERRENO", TERRENO_ID, "DISPONIBLE", "APARTADO", config, context);
        assertFalse(sinDato.success());
        assertEquals(EstadoTerreno.DISPONIBLE, terreno.getEstado());

        var conContexto = new PipelineExecuteUseCase.ExecutionContext(
                TENANT_ID, 7L, "vendedor@test.com", "corr-1", null, null,
                Map.of("clienteNombre", "Juan"));
        PipelineExecuteUseCase.TransitionResult conDato = engine.executeTransition(
                "TERRENO", TERRENO_ID, "DISPONIBLE", "APARTADO", config, conContexto);
        assertTrue(conDato.success(), () -> "errors: " + String.join(";", conDato.errors()));
        assertEquals(EstadoTerreno.APARTADO, terreno.getEstado());
    }

    @Test
    void accionNoBloqueanteFalla_continuaConWarning() {
        ActionExecutorRegistry.ActionExecutor mixed = (action, entityType, entityId, ctx) -> {
            if ("NOTIFY".equals(action.getType())) {
                throw new IllegalStateException("sin correo");
            }
            return Map.of("ok", true);
        };
        when(actionExecutorRegistry.getExecutor(anyString())).thenReturn(mixed);

        PipelineExecuteUseCase.TransitionResult result = engine.executeTransition(
                "TERRENO", TERRENO_ID, "DISPONIBLE", "APARTADO", config, context);

        assertTrue(result.success(), () -> "errors: " + String.join(";", result.errors()));
        assertEquals(EstadoTerreno.APARTADO, terreno.getEstado());
        assertTrue(result.warnings().length > 0);
    }
}
