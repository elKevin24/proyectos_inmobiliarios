package com.inmobiliaria.terrenos.application.service;

import com.inmobiliaria.terrenos.application.dto.pago.PlanPagoResponse;
import com.inmobiliaria.terrenos.application.dto.venta.CreateVentaRequest;
import com.inmobiliaria.terrenos.application.dto.venta.UpdateVentaRequest;
import com.inmobiliaria.terrenos.application.dto.venta.VentaResponse;
import com.inmobiliaria.terrenos.application.port.in.GestionarVentaUseCase;
import com.inmobiliaria.terrenos.application.port.in.SincronizarContadoresProyectoUseCase;
import com.inmobiliaria.terrenos.application.port.out.ExecutionContextPort;
import com.inmobiliaria.terrenos.domain.entity.Apartado;
import com.inmobiliaria.terrenos.domain.entity.Cliente;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.entity.Venta;
import com.inmobiliaria.terrenos.domain.enums.EstadoApartado;
import com.inmobiliaria.terrenos.domain.enums.EstadoTerreno;
import com.inmobiliaria.terrenos.domain.enums.EstadoVenta;
import com.inmobiliaria.terrenos.domain.repository.ApartadoRepository;
import com.inmobiliaria.terrenos.domain.repository.ClienteRepository;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import com.inmobiliaria.terrenos.domain.repository.VentaRepository;
import com.inmobiliaria.terrenos.interfaces.mapper.VentaMapper;
import com.inmobiliaria.terrenos.shared.exception.BusinessException;
import com.inmobiliaria.terrenos.shared.exception.ResourceNotFoundException;
import com.inmobiliaria.terrenos.shared.exception.VentaException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Servicio de gestión (comandos) de ventas de terrenos (CQRS Command).
 *
 * @author Kevin
 * @version 2.1.0
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class VentaService implements GestionarVentaUseCase {

    private final VentaRepository ventaRepository;
    private final TerrenoRepository terrenoRepository;
    private final ApartadoRepository apartadoRepository;
    private final ClienteRepository clienteRepository;
    private final VentaMapper ventaMapper;
    private final SincronizarContadoresProyectoUseCase proyectoContadorService;
    private final VentaFinanciamientoService ventaFinanciamientoService;
    private final VentaResponseEnricher ventaResponseEnricher;
    private final ExecutionContextPort executionContextPort;

    private Long getTenantId() {
        return executionContextPort.requireTenantId();
    }

    @Override
    @Transactional
    public VentaResponse crearVenta(CreateVentaRequest request) {
        Long tenantId = getTenantId();
        log.info("Creando venta para terreno {} - Cliente ID: {}", request.getTerrenoId(), request.getClienteId());

        if (request.getEnganche() != null && request.getMontoTotal() != null
                && request.getEnganche().compareTo(request.getMontoTotal()) > 0) {
            throw new BusinessException("El enganche no puede ser mayor al monto total", HttpStatus.BAD_REQUEST);
        }

        Terreno terreno = terrenoRepository.findByIdAndTenantIdAndDeletedFalse(request.getTerrenoId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Terreno no encontrado con id: " + request.getTerrenoId()));

        Cliente cliente = clienteRepository.findByIdAndTenantIdAndDeletedFalse(request.getClienteId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Cliente no encontrado con id: " + request.getClienteId()));

        if (terreno.getEstado() == EstadoTerreno.VENDIDO) {
            throw VentaException.terrenoYaVendido();
        }

        Venta venta = construirVentaNueva(request, tenantId, cliente);
        completarApartadosAsociados(request.getApartadoId(), tenantId, terreno, venta);

        terreno.setEstado(EstadoTerreno.VENDIDO);
        terrenoRepository.save(terreno);
        proyectoContadorService.sincronizarContadores(terreno.getProyectoId());

        Venta ventaGuardada = ventaRepository.save(venta);
        log.info("Venta creada con id: {}", ventaGuardada.getId());

        PlanPagoResponse planCreado = ventaFinanciamientoService.crearPlanPagoSiAplica(ventaGuardada, request.getPlanPago());
        VentaResponse response = mapearRespuestaCreacion(ventaGuardada, terreno, planCreado);
        return ventaResponseEnricher.enriquecer(response);
    }

    @Override
    @Transactional
    public VentaResponse actualizarVenta(Long id, UpdateVentaRequest request) {
        Long tenantId = getTenantId();
        log.info("Actualizando venta {} para tenant: {}", id, tenantId);

        Venta venta = ventaRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada con id: " + id));

        validarActualizacion(venta, request);
        aplicarCamposActualizados(venta, request);
        venta.setUpdatedBy(executionContextPort.currentUsernameOrDefault("SYSTEM"));

        Venta ventaActualizada = ventaRepository.save(venta);
        log.info("Venta {} actualizada exitosamente", id);

        return ventaResponseEnricher.enriquecer(ventaMapper.toResponse(ventaActualizada));
    }

    @Override
    @Transactional
    public VentaResponse cambiarEstado(Long id, EstadoVenta nuevoEstado) {
        Long tenantId = getTenantId();
        log.info("Cambiando estado de venta {} a {} para tenant: {}", id, nuevoEstado, tenantId);

        if (nuevoEstado == EstadoVenta.CANCELADA || nuevoEstado == EstadoVenta.ANULADA) {
            return cancelarVenta(id, "Cambio de estado a " + nuevoEstado, nuevoEstado);
        }

        Venta venta = ventaRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada con id: " + id));

        venta.setEstado(nuevoEstado);
        venta.setUpdatedBy(executionContextPort.currentUsernameOrDefault("SYSTEM"));
        Venta ventaActualizada = ventaRepository.save(venta);

        log.info("Estado de venta {} cambiado a {}", id, nuevoEstado);
        return ventaResponseEnricher.enriquecer(ventaMapper.toResponse(ventaActualizada));
    }

    @Override
    @Transactional
    public VentaResponse cancelarVenta(Long id, String motivo) {
        return cancelarVenta(id, motivo, EstadoVenta.CANCELADA);
    }

    @Override
    @Transactional
    public void eliminarVenta(Long id) {
        Long tenantId = getTenantId();
        log.info("Eliminando venta {} para tenant: {}", id, tenantId);

        Venta venta = ventaRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada con id: " + id));

        venta.validarEliminacion();
        venta.softDelete();
        ventaRepository.save(venta);
        log.info("Venta {} eliminada exitosamente", id);
    }

    private VentaResponse cancelarVenta(Long id, String motivo, EstadoVenta estadoFinal) {
        Long tenantId = getTenantId();
        log.info("Cancelando venta {} para tenant: {}", id, tenantId);

        Venta venta = ventaRepository.findByIdAndTenantIdAndDeletedFalse(id, tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Venta no encontrada con id: " + id));

        String username = executionContextPort.currentUsernameOrDefault("SYSTEM");
        if (venta.getEstado() == EstadoVenta.CANCELADA || venta.getEstado() == EstadoVenta.ANULADA) {
            if (motivo != null && !motivo.isBlank()) {
                venta.agregarMotivoCancelacion(motivo);
                venta.setUpdatedBy(username);
                ventaRepository.save(venta);
            }
            return ventaResponseEnricher.enriquecer(ventaMapper.toResponse(venta));
        }

        ventaFinanciamientoService.liberarEstructuraFinanciera(tenantId, venta.getId());

        Terreno terreno = terrenoRepository.findByIdAndTenantIdAndDeletedFalse(venta.getTerrenoId(), tenantId)
                .orElseThrow(() -> new ResourceNotFoundException("Terreno no encontrado con id: " + venta.getTerrenoId()));

        venta.cancelar(estadoFinal, motivo, username);
        Venta ventaActualizada = ventaRepository.save(venta);

        if (terreno.getEstado() == EstadoTerreno.VENDIDO) {
            terreno.setEstado(EstadoTerreno.DISPONIBLE);
            terrenoRepository.save(terreno);
            proyectoContadorService.sincronizarContadores(terreno.getProyectoId());
        }

        log.info("Venta {} cancelada exitosamente", id);
        return ventaResponseEnricher.enriquecer(ventaMapper.toResponse(ventaActualizada));
    }

    private Venta construirVentaNueva(CreateVentaRequest request, Long tenantId, Cliente cliente) {
        Venta venta = ventaMapper.toEntity(request);
        venta.setTenantId(tenantId);
        venta.setClienteId(request.getClienteId());
        venta.setFechaVenta(LocalDate.now());
        venta.setEstado(EstadoVenta.PENDIENTE);
        venta.asignarMontos(request.getMontoTotal(), request.getEnganche(), request.getMontoFinanciado());
        venta.setFormaPago(request.getMetodoPago());
        venta.asignarComprador(cliente);
        venta.setFolio("V-" + LocalDate.now().getYear() + "-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());

        String currentUsername = executionContextPort.currentUsernameOrDefault("SYSTEM");
        venta.setUsuarioId(ventaFinanciamientoService.resolverUsuarioId(currentUsername));
        venta.setCreatedBy(currentUsername);
        venta.setUpdatedBy(currentUsername);
        return venta;
    }

    private void completarApartadosAsociados(Long apartadoId, Long tenantId, Terreno terreno, Venta venta) {
        if (apartadoId != null) {
            Apartado apartado = apartadoRepository.findByIdAndTenantIdAndDeletedFalse(apartadoId, tenantId)
                    .orElseThrow(() -> new ResourceNotFoundException("Apartado no encontrado con id: " + apartadoId));
            if (apartado.getEstado() != EstadoApartado.ACTIVO) {
                throw VentaException.apartadoNoVigente();
            }
            apartado.setEstado(EstadoApartado.COMPLETADO);
            apartadoRepository.save(apartado);
            return;
        }
        if (terreno.getEstado() == EstadoTerreno.APARTADO && apartadoRepository != null) {
            List<Apartado> apartados = apartadoRepository.findByTenantIdAndTerrenoIdAndDeletedFalse(tenantId, terreno.getId());
            if (apartados != null) {
                for (Apartado ap : apartados) {
                    if (ap.getEstado() == EstadoApartado.ACTIVO) {
                        ap.setEstado(EstadoApartado.COMPLETADO);
                        apartadoRepository.save(ap);
                        venta.setApartadoId(ap.getId());
                    }
                }
            }
        }
    }

    private VentaResponse mapearRespuestaCreacion(Venta ventaGuardada, Terreno terreno, PlanPagoResponse planCreado) {
        VentaResponse response = ventaMapper.toResponse(ventaGuardada);
        if (response != null) {
            if (response.getTerrenoNumeroLote() == null) {
                response.setTerrenoNumeroLote(terreno.getNumeroLote());
            }
            if (response.getTerrenoManzana() == null) {
                response.setTerrenoManzana(terreno.getManzana());
            }
            if (response.getProyectoId() == null) {
                response.setProyectoId(terreno.getProyectoId());
            }
            if (planCreado != null) {
                response.setPlanPago(planCreado);
            }
        }
        return response;
    }

    private void validarActualizacion(Venta venta, UpdateVentaRequest request) {
        if (venta.getEstado() == EstadoVenta.CANCELADA || venta.getEstado() == EstadoVenta.ANULADA) {
            throw new BusinessException("No se puede actualizar una venta cancelada o anulada", HttpStatus.CONFLICT);
        }
        if (request.getTerrenoId() != null && !request.getTerrenoId().equals(venta.getTerrenoId())) {
            throw new BusinessException("No se permite cambiar el terreno de una venta existente", HttpStatus.CONFLICT);
        }
        if (request.getApartadoId() != null && !request.getApartadoId().equals(venta.getApartadoId())) {
            throw new BusinessException("No se permite cambiar el apartado de una venta existente", HttpStatus.CONFLICT);
        }
    }

    private void aplicarCamposActualizados(Venta venta, UpdateVentaRequest request) {
        if (request.getCompradorNombre() != null) venta.setCompradorNombre(request.getCompradorNombre());
        if (request.getCompradorEmail() != null) venta.setCompradorEmail(request.getCompradorEmail());
        if (request.getCompradorTelefono() != null) venta.setCompradorTelefono(request.getCompradorTelefono());
        if (request.getCompradorDireccion() != null) venta.setCompradorDireccion(request.getCompradorDireccion());
        if (request.getCompradorRfc() != null) venta.setCompradorRfc(request.getCompradorRfc());
        if (request.getCompradorCurp() != null) venta.setCompradorCurp(request.getCompradorCurp());
        if (request.getPrecioTotal() != null) venta.setPrecioTotal(request.getPrecioTotal());
        if (request.getMontoApartadoAcreditado() != null) venta.setMontoApartadoAcreditado(request.getMontoApartadoAcreditado());
        if (request.getMontoFinal() != null) venta.setMontoFinal(request.getMontoFinal());
        if (request.getPorcentajeComision() != null) venta.setPorcentajeComision(request.getPorcentajeComision());
        if (request.getMontoComision() != null) venta.setMontoComision(request.getMontoComision());
        if (request.getFormaPago() != null) venta.setFormaPago(request.getFormaPago());
        if (request.getObservaciones() != null) venta.setObservaciones(request.getObservaciones());
    }
}
