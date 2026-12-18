package com.inmobiliaria.terrenos.interfaces.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.application.dto.visual.DashboardResolveResponse;
import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.dto.visual.VisualConfigDto;
import com.inmobiliaria.terrenos.application.port.in.DashboardResolveUseCase;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import com.inmobiliaria.terrenos.application.port.in.VisualConfigUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@ExtendWith(MockitoExtension.class)
class VisualConfigControllerTest {

    @Mock
    private VisualConfigUseCase visualConfigUseCase;

    @Mock
    private PipelineExecuteUseCase pipelineExecuteUseCase;

    @Mock
    private DashboardResolveUseCase dashboardResolveUseCase;

    @Mock
    private ExecutionContextPort executionContextPort;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        VisualConfigController controller = new VisualConfigController(
                visualConfigUseCase, pipelineExecuteUseCase, dashboardResolveUseCase,
                executionContextPort, new ObjectMapper());
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private VisualConfigDto pipelineDto() {
        return VisualConfigDto.builder()
                .id(1L)
                .tenantId(1L)
                .configType("PIPELINE")
                .configKey("default")
                .version(1)
                .isActive(true)
                .configJson(Map.of(
                        "version", 1,
                        "stages", List.of(
                                Map.of("id", "DISPONIBLE", "name", "Disponible", "order", 0, "isInitial", true),
                                Map.of("id", "APARTADO", "name", "Apartado", "order", 1)),
                        "transitions", List.of(
                                Map.of("id", "d-a", "fromStage", "DISPONIBLE", "toStage", "APARTADO"))))
                .build();
    }

    @Test
    void getPipelineDefault_devuelveExistente() throws Exception {
        when(visualConfigUseCase.getActiveConfig("PIPELINE", "default")).thenReturn(pipelineDto());

        mockMvc.perform(get("/api/v1/visual-config/pipeline/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configType").value("PIPELINE"))
                .andExpect(jsonPath("$.configKey").value("default"));
    }

    @Test
    void getPipelineDefault_creaPlantillaSiNoExiste() throws Exception {
        when(visualConfigUseCase.getActiveConfig("PIPELINE", "default"))
                .thenThrow(new ResourceNotFoundException("no existe"));
        when(visualConfigUseCase.upsertConfig(any(VisualConfigDto.class))).thenReturn(pipelineDto());

        mockMvc.perform(get("/api/v1/visual-config/pipeline/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configKey").value("default"));

        verify(visualConfigUseCase).upsertConfig(argThat(dto ->
                "PIPELINE".equals(dto.getConfigType()) && "default".equals(dto.getConfigKey())));
    }

    @Test
    void getPlanoConfig_creaPlantillaSiNoExiste() throws Exception {
        when(visualConfigUseCase.getActiveConfig("PLANO", "proyecto-42"))
                .thenThrow(new ResourceNotFoundException("no existe"));
        when(visualConfigUseCase.upsertConfig(any(VisualConfigDto.class)))
                .thenReturn(VisualConfigDto.builder()
                        .configType("PLANO").configKey("proyecto-42").version(1).isActive(true).build());

        mockMvc.perform(get("/api/v1/visual-config/plano/proyecto/42"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configType").value("PLANO"))
                .andExpect(jsonPath("$.configKey").value("proyecto-42"));
    }

    @Test
    void savePlanoConfig_guardaConKeyDelProyecto() throws Exception {
        when(visualConfigUseCase.upsertConfig(any(VisualConfigDto.class)))
                .thenReturn(VisualConfigDto.builder()
                        .configType("PLANO").configKey("proyecto-42").version(2).isActive(true).build());

        mockMvc.perform(post("/api/v1/visual-config/plano/proyecto/42")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"version":1,
                                 "layers":[{"id":"lotes","name":"Lotes","type":"polygon","order":10,"dataSource":"terrenos"}],
                                 "stateStyles":{"DISPONIBLE":{"fillColor":"#00FF00"}}}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.configKey").value("proyecto-42"))
                .andExpect(jsonPath("$.version").value(2));

        verify(visualConfigUseCase).upsertConfig(argThat(dto ->
                "PLANO".equals(dto.getConfigType()) && "proyecto-42".equals(dto.getConfigKey())));
    }

    @Test
    void executeTransition_delegaEnElMotor() throws Exception {
        when(visualConfigUseCase.getActiveConfig("PIPELINE", "default")).thenReturn(pipelineDto());
        lenient().when(executionContextPort.requireTenantId()).thenReturn(1L);
        lenient().when(executionContextPort.currentUserId()).thenReturn(Optional.of(7L));
        lenient().when(executionContextPort.currentUsernameOrDefault(anyString())).thenReturn("admin@test.com");
        lenient().when(executionContextPort.clientIpAddress()).thenReturn(Optional.empty());
        lenient().when(executionContextPort.userAgent()).thenReturn(Optional.empty());

        when(pipelineExecuteUseCase.executeTransition(
                eq("TERRENO"), eq(42L), eq("DISPONIBLE"), eq("APARTADO"),
                any(PipelineVisualConfig.class), any(PipelineExecuteUseCase.ExecutionContext.class)))
                .thenReturn(new PipelineExecuteUseCase.TransitionResult(
                        true, "APARTADO", "DISPONIBLE",
                        new PipelineExecuteUseCase.ExecutedAction[0], new String[0], new String[0]));

        mockMvc.perform(post("/api/v1/visual-config/pipeline/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"entityType":"TERRENO","entityId":42,"fromStage":"DISPONIBLE",
                                 "toStage":"APARTADO","configKey":"default",
                                 "context":{"clienteNombre":"Juan","montoApartado":5000}}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.newStage").value("APARTADO"));
    }

    @Test
    void getDashboardDefault_creaPlantillaCuandoNoExiste() throws Exception {
        when(visualConfigUseCase.getActiveConfig("DASHBOARD", "default"))
                .thenThrow(new ResourceNotFoundException("VisualConfig", "configKey", "default"));
        when(visualConfigUseCase.upsertConfig(any(VisualConfigDto.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(get("/api/v1/visual-config/dashboard/default"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configType").value("DASHBOARD"))
                .andExpect(jsonPath("$.configKey").value("default"));

        verify(visualConfigUseCase).upsertConfig(argThat(dto ->
                "DASHBOARD".equals(dto.getConfigType()) && "default".equals(dto.getConfigKey())));
    }

    @Test
    void resolveDashboard_delegaEnDashboardEngine() throws Exception {
        when(dashboardResolveUseCase.resolveDashboard("default"))
                .thenReturn(DashboardResolveResponse.builder()
                        .configKey("default")
                        .widgets(List.of(DashboardResolveResponse.ResolvedWidgetData.builder()
                                .widgetId("kpi-ventas")
                                .title("Ventas")
                                .type("kpi")
                                .data(Map.of("totalVentas", 10))
                                .cached(true)
                                .build()))
                        .build());

        mockMvc.perform(post("/api/v1/visual-config/dashboard/default/resolve"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.configKey").value("default"))
                .andExpect(jsonPath("$.widgets[0].widgetId").value("kpi-ventas"))
                .andExpect(jsonPath("$.widgets[0].cached").value(true));
    }

    @Test
    void listDashboardMetrics_retornaCatalogoSeguro() throws Exception {
        when(dashboardResolveUseCase.listAvailableMetrics())
                .thenReturn(List.of(DashboardResolveResponse.MetricDefinition.builder()
                        .id("ventas-resumen")
                        .name("Resumen de Ventas")
                        .category("kpi")
                        .build()));

        mockMvc.perform(get("/api/v1/visual-config/dashboard/metrics"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value("ventas-resumen"));
    }
}
