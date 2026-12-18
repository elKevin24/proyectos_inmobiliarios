package com.inmobiliaria.terrenos.domain.repository;

import com.inmobiliaria.terrenos.domain.entity.VisualConfig;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositorio para configuraciones visuales.
 *
 * @author Kevin
 * @version 1.0.0
 */
@Repository
public interface VisualConfigRepository extends JpaRepository<VisualConfig, Long> {

    /**
     * Busca la configuración activa por tenant, tipo y key.
     */
    @Query("SELECT v FROM VisualConfig v WHERE v.tenantId = :tenantId AND v.configType = :configType AND v.configKey = :configKey AND v.isActive = true AND v.deleted = false")
    Optional<VisualConfig> findActiveByTenantIdAndConfigTypeAndConfigKey(
            @Param("tenantId") Long tenantId,
            @Param("configType") String configType,
            @Param("configKey") String configKey);

    /**
     * Busca todas las configuraciones activas por tenant y tipo.
     */
    @Query("SELECT v FROM VisualConfig v WHERE v.tenantId = :tenantId AND v.configType = :configType AND v.isActive = true AND v.deleted = false ORDER BY v.configKey")
    List<VisualConfig> findActiveByTenantIdAndConfigType(
            @Param("tenantId") Long tenantId,
            @Param("configType") String configType);

    /**
     * Busca todas las configuraciones por tenant (incluye inactivas para historial).
     */
    @Query("SELECT v FROM VisualConfig v WHERE v.tenantId = :tenantId AND v.deleted = false ORDER BY v.configType, v.configKey, v.version DESC")
    List<VisualConfig> findByTenantIdOrderByTypeKeyVersion(
            @Param("tenantId") Long tenantId);

    /**
     * Busca configuraciones por tenant con paginación.
     */
    Page<VisualConfig> findByTenantIdAndDeletedFalse(
            @Param("tenantId") Long tenantId,
            Pageable pageable);

    /**
     * Desactiva configuraciones previas del mismo tenant+tipo+key (para versionado).
     */
    @Modifying
    @Query("UPDATE VisualConfig v SET v.isActive = false WHERE v.tenantId = :tenantId AND v.configType = :configType AND v.configKey = :configKey AND v.isActive = true")
    void deactivatePreviousVersions(
            @Param("tenantId") Long tenantId,
            @Param("configType") String configType,
            @Param("configKey") String configKey);

    /**
     * Versión máxima registrada para tenant+tipo+key (0 si no existe ninguna).
     * La nueva versión al guardar es max + 1 (respeta UNIQUE(tenant,type,key,version)).
     */
    @Query("SELECT COALESCE(MAX(v.version), 0) FROM VisualConfig v WHERE v.tenantId = :tenantId AND v.configType = :configType AND v.configKey = :configKey")
    Integer findMaxVersion(
            @Param("tenantId") Long tenantId,
            @Param("configType") String configType,
            @Param("configKey") String configKey);

    /**
     * Verifica si existe una configuración activa para el tenant+tipo+key.
     */
    @Query("SELECT CASE WHEN COUNT(v) > 0 THEN true ELSE false END FROM VisualConfig v WHERE v.tenantId = :tenantId AND v.configType = :configType AND v.configKey = :configKey AND v.isActive = true AND v.deleted = false")
    boolean existsActiveByTenantIdAndConfigTypeAndConfigKey(
            @Param("tenantId") Long tenantId,
            @Param("configType") String configType,
            @Param("configKey") String configKey);

    /**
     * Elimina lógicamente (soft delete) una configuración.
     */
    @Modifying
    @Query("UPDATE VisualConfig v SET v.deleted = true, v.updatedAt = CURRENT_TIMESTAMP WHERE v.id = :id AND v.tenantId = :tenantId")
    void softDeleteByIdAndTenantId(
            @Param("id") Long id,
            @Param("tenantId") Long tenantId);
}