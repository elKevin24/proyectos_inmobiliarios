package com.inmobiliaria.terrenos.interfaces.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.inmobiliaria.terrenos.application.dto.visual.DashboardResolveResponse;
import com.inmobiliaria.terrenos.application.dto.visual.DashboardVisualConfig;
import com.inmobiliaria.terrenos.application.dto.visual.ExecutePipelineRequest;
import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.dto.visual.PlanoVisualConfig;
import com.inmobiliaria.terrenos.application.dto.visual.VisualConfigDto;
import com.inmobiliaria.terrenos.application.port.in.DashboardResolveUseCase;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import com.inmobiliaria.terrenos.application.port.in.VisualConfigUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.application.service.visual.DashboardDefaultTemplate;
import com.inmobiliaria.terrenos.application.service.visual.PipelineDefaultTemplate;
import com.inmobiliaria.terrenos.application.service.visual.PlanoDefaultTemplate;
import com.inmobiliaria.terrenos.shared.dto.PagedResponse;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import com.inmobiliaria.terrenos.shared.exception.VisualConfigException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

/**
 * Controller para gestión de configuraciones visuales (Pipeline, Plano, Dashboard, Form, Workflow).
 *
 * @author Kevin
 * @version 1.0.0
 */
@RestController
@RequestMapping("/api/v1/visual-config")
@RequiredArgsConstructor
@Slf4j
@Tag(name = "Visual Config", description = "Gestión de configuraciones visuales por tenant (Pipeline Builder, Plano Editor, Dashboard Builder, Form Builder, Workflow Builder)")
public class VisualConfigController {

    private final VisualConfigUseCase visualConfigUseCase;
    private final PipelineExecuteUseCase pipelineExecuteUseCase;
    private final DashboardResolveUseCase dashboardResolveUseCase;
    private final ExecutionContextPort executionContextPort;
    private final ObjectMapper objectMapper;

    @Operation(summary = "Obtener configuración activa por tipo y key")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Configuración encontrada",
                content = @Content(schema = @Schema(implementation = VisualConfigDto.class))),
        @ApiResponse(responseCode = "404", description = "Configuración no encontrada")
    })
    @GetMapping("/{configType}/{configKey}")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'TERRENO_VER', 'APARTADO_VER', 'VENTA_VER', 'ADMIN')")
    public ResponseEntity<VisualConfigDto> getActiveConfig(
            @Parameter(description = "Tipo de configuración", example = "PIPELINE", schema = @Schema(allowableValues = {"PIPELINE", "PLANO", "DASHBOARD", "FORM", "WORKFLOW"}))
            @PathVariable String configType,
            @Parameter(description = "Clave de configuración", example = "ventas-default")
            @PathVariable String configKey) {

        log.debug("GET /visual-config/{}/{}", configType, configKey);
        VisualConfigDto config = visualConfigUseCase.getActiveConfig(configType.toUpperCase(), configKey);
        return ResponseEntity.ok(config);
    }

    @Operation(summary = "Obtener todas las configuraciones activas por tipo")
    @ApiResponse(responseCode = "200", description = "Lista de configuraciones",
            content = @Content(schema = @Schema(implementation = VisualConfigDto.class)))
    @GetMapping("/{configType}")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'TERRENO_VER', 'APARTADO_VER', 'VENTA_VER', 'ADMIN')")
    public ResponseEntity<List<VisualConfigDto>> getActiveConfigsByType(
            @Parameter(description = "Tipo de configuración", example = "PIPELINE")
            @PathVariable String configType) {

        log.debug("GET /visual-config/{}", configType);
        List<VisualConfigDto> configs = visualConfigUseCase.getActiveConfigsByType(configType.toUpperCase());
        return ResponseEntity.ok(configs);
    }

    @Operation(summary = "Obtener todas las configuraciones del tenant (con historial de versiones)")
    @ApiResponse(responseCode = "200", description = "Lista completa de configuraciones",
            content = @Content(schema = @Schema(implementation = VisualConfigDto.class)))
    @GetMapping
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'ADMIN')")
    public ResponseEntity<List<VisualConfigDto>> getAllConfigs() {
        log.debug("GET /visual-config (all)");
        List<VisualConfigDto> configs = visualConfigUseCase.getAllConfigsByTenant();
        return ResponseEntity.ok(configs);
    }

    @Operation(summary = "Obtener configuraciones paginadas")
    @ApiResponse(responseCode = "200", description = "Respuesta paginada",
            content = @Content(schema = @Schema(implementation = PagedResponse.class)))
    @GetMapping("/page")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'ADMIN')")
    public ResponseEntity<PagedResponse<VisualConfigDto>> getConfigsPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String configType) {

        log.debug("GET /visual-config/page?page={}&size={}&type={}", page, size, configType);
        PagedResponse<VisualConfigDto> response = visualConfigUseCase.getConfigsByTenant(page, size, configType);
        return ResponseEntity.ok(response);
    }

    @Operation(summary = "Crear o actualizar configuración (upsert con versionado)")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Configuración creada/actualizada",
                content = @Content(schema = @Schema(implementation = VisualConfigDto.class))),
        @ApiResponse(responseCode = "400", description = "Configuración inválida")
    })
    @PostMapping
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_CREAR', 'VISUAL_CONFIG_EDITAR', 'ADMIN')")
    public ResponseEntity<VisualConfigDto> upsertConfig(
            @Valid @RequestBody VisualConfigDto configDto) {

        log.info("POST /visual-config: type={}, key={}", configDto.getConfigType(), configDto.getConfigKey());
        VisualConfigDto saved = visualConfigUseCase.upsertConfig(configDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @Operation(summary = "Eliminar configuración (soft delete)")
    @ApiResponses({
        @ApiResponse(responseCode = "204", description = "Configuración eliminada"),
        @ApiResponse(responseCode = "404", description = "Configuración no encontrada")
    })
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_ELIMINAR', 'ADMIN')")
    public ResponseEntity<Void> deleteConfig(@PathVariable Long id) {
        log.info("DELETE /visual-config/{}", id);
        visualConfigUseCase.deleteConfig(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Validar configuración contra schema")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Resultado de validación"),
        @ApiResponse(responseCode = "400", description = "Error en validación")
    })
    @PostMapping("/validate")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'VISUAL_CONFIG_CREAR', 'ADMIN')")
    public ResponseEntity<VisualConfigUseCase.ValidationResult> validateConfig(
            @RequestParam String configType,
            @RequestBody Object configJson) {

        log.debug("POST /visual-config/validate: type={}", configType);
        VisualConfigUseCase.ValidationResult result = visualConfigUseCase.validateConfig(configType.toUpperCase(), configJson);
        return ResponseEntity.ok(result);
    }

    // ===== Fase 1: Pipeline Kanban =====

    @Operation(summary = "Obtener pipeline por defecto (Kanban)",
            description = "Devuelve el pipeline 'default' del tenant; lo crea con la plantilla inicial si no existe")
    @GetMapping("/pipeline/default")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'TERRENO_VER', 'APARTADO_VER', 'VENTA_VER', 'ADMIN')")
    public ResponseEntity<VisualConfigDto> getPipelineDefault() {
        log.debug("GET /visual-config/pipeline/default");
        try {
            return ResponseEntity.ok(visualConfigUseCase.getActiveConfig(
                    PipelineDefaultTemplate.DEFAULT_TYPE, PipelineDefaultTemplate.DEFAULT_KEY));
        } catch (ResourceNotFoundException e) {
            VisualConfigDto dto = VisualConfigDto.builder()
                    .configType(PipelineDefaultTemplate.DEFAULT_TYPE)
                    .configKey(PipelineDefaultTemplate.DEFAULT_KEY)
                    .configJson(PipelineDefaultTemplate.defaultPipeline())
                    .description("Pipeline comercial por defecto (Kanban de terrenos)")
                    .build();
            return ResponseEntity.ok(visualConfigUseCase.upsertConfig(dto));
        }
    }

    @Operation(summary = "Ejecutar transición del pipeline (Kanban drag & drop)",
            description = "Valida la transición contra el pipeline configurado, ejecuta sus acciones "
                    + "(CREATE_RECORD APARTADO, NOTIFY, WEBHOOK, UPDATE_FIELD...) y aplica el nuevo estado. "
                    + "El resultado de negocio viaja en el cuerpo (success/errors/warnings).")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Resultado de la transición"),
        @ApiResponse(responseCode = "404", description = "Terreno o pipeline no encontrado")
    })
    @PostMapping("/pipeline/execute")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_EJECUTAR', 'APARTADO_CREAR', 'APARTADO_EDITAR', "
            + "'VENTA_CREAR', 'TERRENO_EDITAR', 'ADMIN')")
    public ResponseEntity<PipelineExecuteUseCase.TransitionResult> executeTransition(
            @Valid @RequestBody ExecutePipelineRequest request) {
        String configKey = request.getConfigKey() != null && !request.getConfigKey().isBlank()
                ? request.getConfigKey().trim() : PipelineDefaultTemplate.DEFAULT_KEY;
        log.info("POST /visual-config/pipeline/execute: {}#{} {} -> {} (pipeline {})",
                request.getEntityType(), request.getEntityId(),
                request.getFromStage(), request.getToStage(), configKey);

        VisualConfigDto dto = visualConfigUseCase.getActiveConfig(
                PipelineDefaultTemplate.DEFAULT_TYPE, configKey);
        PipelineVisualConfig config = toPipeline(dto);

        PipelineExecuteUseCase.ExecutionContext context = new PipelineExecuteUseCase.ExecutionContext(
                executionContextPort.requireTenantId(),
                executionContextPort.currentUserId().orElse(null),
                executionContextPort.currentUsernameOrDefault("system"),
                UUID.randomUUID().toString(),
                executionContextPort.clientIpAddress().orElse(null),
                executionContextPort.userAgent().orElse(null),
                request.getContext());

        PipelineExecuteUseCase.TransitionResult result = pipelineExecuteUseCase.executeTransition(
                request.getEntityType(), request.getEntityId(),
                request.getFromStage(), request.getToStage(), config, context);
        return ResponseEntity.ok(result);
    }

    // ===== Fase 2: Plano por proyecto =====

    @Operation(summary = "Obtener configuración visual del plano de un proyecto",
            description = "Devuelve la config PLANO del proyecto (key proyecto-{id}); la crea con la plantilla por defecto si no existe")
    @GetMapping("/plano/proyecto/{proyectoId}")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'TERRENO_VER', 'PROYECTO_VER', 'ADMIN')")
    public ResponseEntity<VisualConfigDto> getPlanoConfig(
            @Parameter(description = "ID del proyecto", example = "42")
            @PathVariable Long proyectoId) {
        String key = PlanoDefaultTemplate.configKeyForProyecto(proyectoId);
        log.debug("GET /visual-config/plano/proyecto/{} (key={})", proyectoId, key);
        try {
            return ResponseEntity.ok(visualConfigUseCase.getActiveConfig(PlanoDefaultTemplate.TYPE_PLANO, key));
        } catch (ResourceNotFoundException e) {
            VisualConfigDto dto = VisualConfigDto.builder()
                    .configType(PlanoDefaultTemplate.TYPE_PLANO)
                    .configKey(key)
                    .configJson(PlanoDefaultTemplate.defaultPlano())
                    .description("Plano interactivo del proyecto " + proyectoId)
                    .build();
            return ResponseEntity.ok(visualConfigUseCase.upsertConfig(dto));
        }
    }

    @Operation(summary = "Guardar configuración visual del plano de un proyecto",
            description = "Persiste una nueva versión de la config PLANO del proyecto validando capas")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Nueva versión creada"),
        @ApiResponse(responseCode = "400", description = "Configuración inválida")
    })
    @PostMapping("/plano/proyecto/{proyectoId}")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_CREAR', 'VISUAL_CONFIG_EDITAR', 'TERRENO_CREAR', 'TERRENO_EDITAR', 'ADMIN')")
    public ResponseEntity<VisualConfigDto> savePlanoConfig(
            @Parameter(description = "ID del proyecto", example = "42")
            @PathVariable Long proyectoId,
            @Valid @RequestBody PlanoVisualConfig config) {
        String key = PlanoDefaultTemplate.configKeyForProyecto(proyectoId);
        log.info("POST /visual-config/plano/proyecto/{} - layers: {}", proyectoId,
                config.getLayers() != null ? config.getLayers().size() : 0);
        VisualConfigDto dto = VisualConfigDto.builder()
                .configType(PlanoDefaultTemplate.TYPE_PLANO)
                .configKey(key)
                .configJson(config)
                .description("Plano interactivo del proyecto " + proyectoId)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(visualConfigUseCase.upsertConfig(dto));
    }

    // ===== Fase 3: Dashboard Builder =====

    @Operation(summary = "Obtener dashboard por defecto",
            description = "Devuelve la config DASHBOARD 'default' del tenant; la crea con la plantilla inicial si no existe")
    @GetMapping("/dashboard/default")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'REPORTE_VER', 'ADMIN')")
    public ResponseEntity<VisualConfigDto> getDashboardDefault() {
        log.debug("GET /visual-config/dashboard/default");
        try {
            return ResponseEntity.ok(visualConfigUseCase.getActiveConfig(
                    DashboardDefaultTemplate.TYPE_DASHBOARD, DashboardDefaultTemplate.DEFAULT_KEY));
        } catch (ResourceNotFoundException e) {
            VisualConfigDto dto = VisualConfigDto.builder()
                    .configType(DashboardDefaultTemplate.TYPE_DASHBOARD)
                    .configKey(DashboardDefaultTemplate.DEFAULT_KEY)
                    .configJson(DashboardDefaultTemplate.defaultDashboard())
                    .description("Dashboard ejecutivo por defecto")
                    .build();
            return ResponseEntity.ok(visualConfigUseCase.upsertConfig(dto));
        }
    }

    @Operation(summary = "Guardar configuración de dashboard",
            description = "Persiste una nueva versión de la config DASHBOARD identificada por configKey")
    @ApiResponses({
        @ApiResponse(responseCode = "201", description = "Nueva versión de dashboard creada"),
        @ApiResponse(responseCode = "400", description = "Configuración inválida")
    })
    @PostMapping("/dashboard/{configKey}")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_CREAR', 'VISUAL_CONFIG_EDITAR', 'ADMIN')")
    public ResponseEntity<VisualConfigDto> saveDashboardConfig(
            @Parameter(description = "Clave del dashboard", example = "default")
            @PathVariable String configKey,
            @Valid @RequestBody DashboardVisualConfig config) {
        log.info("POST /visual-config/dashboard/{} - widgets: {}", configKey,
                config.getWidgets() != null ? config.getWidgets().size() : 0);
        VisualConfigDto dto = VisualConfigDto.builder()
                .configType(DashboardDefaultTemplate.TYPE_DASHBOARD)
                .configKey(configKey)
                .configJson(config)
                .description("Dashboard configurado: " + configKey)
                .build();
        return ResponseEntity.status(HttpStatus.CREATED).body(visualConfigUseCase.upsertConfig(dto));
    }

    @Operation(summary = "Resolver datos de widgets de un dashboard guardado",
            description = "Evalúa cada widget contra el catálogo seguro multi-tenant (con caché Redis)")
    @PostMapping("/dashboard/{configKey}/resolve")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'REPORTE_VER', 'ADMIN')")
    public ResponseEntity<DashboardResolveResponse> resolveDashboard(
            @Parameter(description = "Clave del dashboard", example = "default")
            @PathVariable String configKey) {
        log.debug("POST /visual-config/dashboard/{}/resolve", configKey);
        return ResponseEntity.ok(dashboardResolveUseCase.resolveDashboard(configKey));
    }

    @Operation(summary = "Previsualizar resolución de widgets de un dashboard en edición")
    @PostMapping("/dashboard/resolve-preview")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'VISUAL_CONFIG_EDITAR', 'REPORTE_VER', 'ADMIN')")
    public ResponseEntity<DashboardResolveResponse> resolveDashboardPreview(
            @Valid @RequestBody DashboardVisualConfig config) {
        log.debug("POST /visual-config/dashboard/resolve-preview");
        return ResponseEntity.ok(dashboardResolveUseCase.resolveConfig(config, "preview"));
    }

    @Operation(summary = "Listar métricas seguras disponibles para widgets del Dashboard Builder")
    @GetMapping("/dashboard/metrics")
    @PreAuthorize("hasAnyAuthority('VISUAL_CONFIG_VER', 'REPORTE_VER', 'ADMIN')")
    public ResponseEntity<List<DashboardResolveResponse.MetricDefinition>> listDashboardMetrics() {
        log.debug("GET /visual-config/dashboard/metrics");
        return ResponseEntity.ok(dashboardResolveUseCase.listAvailableMetrics());
    }

    private PipelineVisualConfig toPipeline(VisualConfigDto dto) {
        Object raw = dto.getConfigJson();
        try {
            if (raw instanceof String str) {
                return objectMapper.readValue(str, PipelineVisualConfig.class);
            }
            return objectMapper.convertValue(raw, PipelineVisualConfig.class);
        } catch (Exception e) {
            throw VisualConfigException.invalida(
                    "El pipeline almacenado no es legible: " + e.getMessage());
        }
    }
}