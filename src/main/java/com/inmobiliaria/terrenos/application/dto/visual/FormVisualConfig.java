package com.inmobiliaria.terrenos.application.dto.visual;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * Configuración visual del Form Builder (Entidades Dinámicas).
 * Basado en JSON Schema + UI Schema (react-jsonschema-form compatible).
 *
 * @author Kevin
 * @version 1.0.0
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "Configuración visual del Form Builder")
public class FormVisualConfig {

    @Schema(description = "Versión del schema", example = "1", defaultValue = "1")
    @Builder.Default
    private Integer version = 1;

    @NotBlank @Size(max = 100)
    @Schema(description = "Nombre de la entidad", example = "CaracteristicasTerreno", requiredMode = Schema.RequiredMode.REQUIRED)
    private String entityName;

    @Size(max = 200)
    @Schema(description = "Etiqueta plural", example = "Características de Terrenos")
    private String entityLabel;

    @Schema(description = "Descripción")
    private String description;

    @NotNull
    @Valid
    @Schema(description = "JSON Schema (Draft 2020-12)", requiredMode = Schema.RequiredMode.REQUIRED)
    private JsonSchema jsonSchema;

    @Valid
    @Schema(description = "UI Schema (react-jsonschema-form)")
    private UiSchema uiSchema;

    @Valid
    @Schema(description = "Opciones de formulario")
    private FormOptions formOptions;

    @Valid
    @Schema(description = "Configuración de persistencia")
    private PersistenceConfig persistence;

    // ===== JSON SCHEMA =====

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "JSON Schema simplificado")
    public static class JsonSchema {
        @Schema(description = "Tipo raíz", allowableValues = {"object"}, defaultValue = "object")
        @Builder.Default
        private String type = "object";

        @NotNull
        @Schema(description = "Propiedades (campos)", requiredMode = Schema.RequiredMode.REQUIRED)
        private Map<String, @Valid FieldSchema> properties;

        @Schema(description = "Campos requeridos")
        private List<String> required;

        @Schema(description = "Campos que no deben tener propiedades adicionales")
        @Builder.Default
        private Boolean additionalProperties = false;

        @Schema(description = "Definitions para reutilizar")
        private Map<String, @Valid FieldSchema> definitions;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Schema de un campo")
    public static class FieldSchema {
        @NotNull
        @Schema(description = "Tipo JSON", allowableValues = {"string", "number", "integer", "boolean", "array", "object"}, requiredMode = Schema.RequiredMode.REQUIRED)
        private String type;

        @Schema(description = "Formato (para string)", allowableValues = {"date", "date-time", "email", "uri", "uuid", "color"})
        private String format;

        @Schema(description = "Título visible", example = "Orientación")
        private String title;

        @Schema(description = "Descripción/ayuda", example = "Orientación cardinal del lote")
        private String description;

        @Schema(description = "Valor por defecto")
        private Object defaultValue;

        @Schema(description = "Enum para select")
        private List<Object> enumValues;

        @Schema(description = "Labels para enum")
        private Map<String, String> enumLabels;

        // Validaciones string
        @Schema(description = "Longitud mínima") private Integer minLength;
        @Schema(description = "Longitud máxima") private Integer maxLength;
        @Schema(description = "Regex pattern") private String pattern;

        // Validaciones number/integer
        @Schema(description = "Mínimo") private Double minimum;
        @Schema(description = "Máximo") private Double maximum;
        @Schema(description = "Múltiplo de") private Double multipleOf;

        // Array
        @Valid @Schema(description = "Schema de items") private FieldSchema items;
        @Schema(description = "Mínimo items") private Integer minItems;
        @Schema(description = "Máximo items") private Integer maxItems;
        @Schema(description = "Items únicos") private Boolean uniqueItems;

        // Object
        @Schema(description = "Propiedades anidadas") private Map<String, @Valid FieldSchema> properties;
        @Schema(description = "Requeridos anidados") private List<String> required;

        // Condicionales (JSON Schema draft 2020-12)
        @Schema(description = "If condition") private Object ifCondition;
        @Schema(description = "Then schema") private FieldSchema thenSchema;
        @Schema(description = "Else schema") private FieldSchema elseSchema;
    }

    // ===== UI SCHEMA =====

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "UI Schema para react-jsonschema-form")
    public static class UiSchema {
        @Schema(description = "Configuración por campo (key = path del campo)")
        private Map<String, @Valid FieldUiSchema> fields;

        @Schema(description = "Orden de campos en formulario")
        private List<String> fieldOrder;

        @Schema(description = "Layout", allowableValues = {"vertical", "horizontal", "grid"})
        @Builder.Default
        private String layout = "vertical";

        @Schema(description = "Columnas en grid layout")
        @Builder.Default
        private Integer gridColumns = 2;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "UI Schema de un campo")
    public static class FieldUiSchema {
        @Schema(description = "Widget a usar", allowableValues = {
            "text", "textarea", "number", "integer", "select", "multiselect",
            "radio", "checkbox", "checkboxes", "date", "datetime", "time",
            "color", "file", "hidden", "readonly", "autocomplete", "richtext",
            "signature", "rating", "slider", "switch", "tags", "relation"
        })
        private String widget;

        @Schema(description = "Opciones del widget")
        private Map<String, Object> widgetOptions;

        @Schema(description = "Placeholder", example = "Seleccione...")
        private String placeholder;

        @Schema(description = "Ayuda/tooltip")
        private String help;

        @Schema(description = "Ocultar label")
        @Builder.Default
        private Boolean hideLabel = false;

        @Schema(description = "Deshabilitado")
        @Builder.Default
        private Boolean disabled = false;

        @Schema(description = "Solo lectura")
        @Builder.Default
        private Boolean readonly = false;

        @Schema(description = "CSS classes")
        private String classNames;

        @Schema(description = "Ancho en grid (1-12)")
        @Min(1) @Max(12)
        private Integer width;

        @Schema(description = "Condicional de visibilidad (JSONLogic)")
        private Object showIf;

        @Schema(description = "Condicional de required (JSONLogic)")
        private Object requiredIf;

        @Schema(description = "Validación custom (expresión JSONLogic)")
        private Object validate;
    }

    // ===== FORM OPTIONS =====

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Opciones del formulario")
    public static class FormOptions {
        @Schema(description = "Validar al cambiar (live validation)")
        @Builder.Default
        private Boolean liveValidate = true;

        @Schema(description = "Validar al blur")
        @Builder.Default
        private Boolean validateOnBlur = true;

        @Schema(description = "Mostrar errores inline")
        @Builder.Default
        private Boolean inlineErrors = true;

        @Schema(description = "Auto-focus primer error")
        @Builder.Default
        private Boolean autoFocusError = true;

        @Schema(description = "Scroll a primer error")
        @Builder.Default
        private Boolean scrollToError = true;

        @Schema(description = "Permitir borrar formulario completo")
        @Builder.Default
        private Boolean allowClear = true;

        @Schema(description = "Confirmar antes de salir con cambios")
        @Builder.Default
        private Boolean confirmOnDirty = true;

        @Schema(description = "Guardar borrador automáticamente (segundos)")
        private Integer autoSaveInterval;
    }

    // ===== PERSISTENCE =====

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @Schema(description = "Configuración de persistencia")
    public static class PersistenceConfig {
        @NotBlank @Schema(description = "Nombre de tabla", example = "terreno_caracteristicas_ext", requiredMode = Schema.RequiredMode.REQUIRED)
        private String tableName;

        @Schema(description = "Campo FK a entidad padre", example = "terreno_id")
        @Builder.Default
        private String parentFk = "entity_id";

        @Schema(description = "Estrategia", allowableValues = {"jsonb_single", "jsonb_versioned", "eav"})
        @Builder.Default
        private String strategy = "jsonb_versioned";

        @Schema(description = "Índices GIN en campos consultados")
        private List<String> ginIndexFields;

        @Schema(description = "Campos para búsqueda full-text")
        private List<String> fullTextFields;

        @Schema(description = "Auditar cambios")
        @Builder.Default
        private Boolean audited = true;
    }
}