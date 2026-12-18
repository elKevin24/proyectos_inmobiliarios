package com.inmobiliaria.terrenos.infrastructure.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Feature flags para Visual Builders.
 *
 * @author Kevin
 * @version 1.0.0
 */
@Configuration
@ConfigurationProperties(prefix = "app.visual-builders")
public class VisualConfigFeatureFlag {

    private boolean enabled = true;
    private boolean pipelineBuilder = true;
    private boolean planoEditor = true;
    private boolean dashboardBuilder = true;
    private boolean formBuilder = true;
    private boolean workflowBuilder = true;

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isPipelineBuilder() {
        return pipelineBuilder;
    }

    public void setPipelineBuilder(boolean pipelineBuilder) {
        this.pipelineBuilder = pipelineBuilder;
    }

    public boolean isPlanoEditor() {
        return planoEditor;
    }

    public void setPlanoEditor(boolean planoEditor) {
        this.planoEditor = planoEditor;
    }

    public boolean isDashboardBuilder() {
        return dashboardBuilder;
    }

    public void setDashboardBuilder(boolean dashboardBuilder) {
        this.dashboardBuilder = dashboardBuilder;
    }

    public boolean isFormBuilder() {
        return formBuilder;
    }

    public void setFormBuilder(boolean formBuilder) {
        this.formBuilder = formBuilder;
    }

    public boolean isWorkflowBuilder() {
        return workflowBuilder;
    }

    public void setWorkflowBuilder(boolean workflowBuilder) {
        this.workflowBuilder = workflowBuilder;
    }

    public boolean isBuilderEnabled(String builderType) {
        if (!enabled) return false;
        return switch (builderType.toUpperCase()) {
            case "PIPELINE" -> pipelineBuilder;
            case "PLANO" -> planoEditor;
            case "DASHBOARD" -> dashboardBuilder;
            case "FORM" -> formBuilder;
            case "WORKFLOW" -> workflowBuilder;
            default -> false;
        };
    }
}