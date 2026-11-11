package com.inmobiliaria.terrenos.domain.entity;

import com.inmobiliaria.terrenos.domain.enums.EstadoVenta;
import com.inmobiliaria.terrenos.shared.exception.VentaException;
import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import org.hibernate.annotations.SQLRestriction;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Entidad JPA para Ventas de terrenos
 *
 * @author Kevin
 * @version 1.0.0
 */
@Entity
@Table(name = "ventas")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@SQLRestriction("deleted = false")
public class Venta extends TenantBaseEntity {

    @Column(name = "terreno_id", nullable = false)
    private Long terrenoId;

    @Column(name = "apartado_id")
    private Long apartadoId;

    @Column(name = "cotizacion_id")
    private Long cotizacionId;

    @Column(name = "cliente_id")
    private Long clienteId;

    @Column(name = "usuario_id")
    private Long usuarioId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "terreno_id", insertable = false, updatable = false)
    private Terreno terreno;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "apartado_id", insertable = false, updatable = false)
    private Apartado apartado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", insertable = false, updatable = false)
    private Usuario usuario;

    // Datos del comprador (desnormalizados para histórico)
    @Column(name = "comprador_nombre", nullable = false, length = 200)
    private String compradorNombre;

    @Column(name = "comprador_email", length = 150)
    private String compradorEmail;

    @Column(name = "comprador_telefono", length = 20)
    private String compradorTelefono;

    @Column(name = "comprador_direccion", length = 255)
    private String compradorDireccion;

    @Column(name = "comprador_rfc", length = 13)
    private String compradorRfc;

    @Column(name = "comprador_curp", length = 18)
    private String compradorCurp;

    @Column(name = "folio", nullable = false, length = 50)
    private String folio;

    @Column(name = "fecha_venta", nullable = false)
    private LocalDate fechaVenta;

    @Column(name = "fecha_escrituracion")
    private LocalDate fechaEscrituracion;

    @Column(name = "precio_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal precioTotal;

    @Column(name = "monto_apartado_acreditado", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal montoApartadoAcreditado = BigDecimal.ZERO;

    @Column(name = "monto_final", nullable = false, precision = 12, scale = 2)
    private BigDecimal montoFinal;

    @Column(name = "porcentaje_comision", precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal porcentajeComision = BigDecimal.ZERO;

    @Column(name = "monto_comision", precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal montoComision = BigDecimal.ZERO;

    @Column(name = "forma_pago", length = 30)
    private String formaPago;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private EstadoVenta estado = EstadoVenta.PENDIENTE;

    @Column(columnDefinition = "TEXT")
    private String observaciones;

    @Column(name = "created_by", length = 100)
    private String createdBy;

    @Column(name = "updated_by", length = 100)
    private String updatedBy;

    public void asignarMontos(BigDecimal total, BigDecimal enganche, BigDecimal montoFinanciado) {
        this.precioTotal = total;
        this.montoApartadoAcreditado = enganche != null ? enganche : BigDecimal.ZERO;
        BigDecimal finalCalculado = montoFinanciado;
        if (finalCalculado == null && total != null) {
            finalCalculado = total.subtract(this.montoApartadoAcreditado).max(BigDecimal.ZERO);
        }
        this.montoFinal = finalCalculado;
    }

    public void asignarComprador(Cliente cliente) {
        if (cliente == null) {
            return;
        }
        this.compradorNombre = cliente.getNombreCompleto();
        this.compradorEmail = cliente.getEmail();
        this.compradorTelefono = cliente.getTelefono() != null ? cliente.getTelefono() : "";
        this.compradorDireccion = cliente.getDireccion();
        this.compradorRfc = cliente.getRfc();
        this.compradorCurp = cliente.getCurp();
    }

    public void agregarMotivoCancelacion(String motivo) {
        if (motivo == null || motivo.isBlank()) {
            return;
        }
        String motivoCancelacion = "Motivo cancelación: " + motivo;
        if (this.observaciones == null || this.observaciones.isBlank()) {
            this.observaciones = motivoCancelacion;
        } else {
            this.observaciones = this.observaciones + "\n" + motivoCancelacion;
        }
    }

    public void cancelar(EstadoVenta estadoFinal, String motivo, String updatedByUser) {
        this.estado = estadoFinal;
        agregarMotivoCancelacion(motivo);
        this.updatedBy = updatedByUser;
    }

    public void validarEliminacion() {
        if (this.estado != EstadoVenta.CANCELADA) {
            throw VentaException.soloEliminarCanceladas();
        }
    }
}
