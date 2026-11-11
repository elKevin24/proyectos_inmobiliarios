package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.cliente.ClienteHistorialResponse;
import com.inmobiliaria.terrenos.application.dto.cliente.ClienteResponse;
import com.inmobiliaria.terrenos.application.dto.cliente.CreateClienteRequest;
import com.inmobiliaria.terrenos.application.dto.cliente.UpdateClienteRequest;
import com.inmobiliaria.terrenos.domain.enums.EstadoCliente;
import com.inmobiliaria.terrenos.shared.dto.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;

/**
 * Puerto de entrada para gestión de clientes e historial CRM (ISP).
 */
public interface ClienteUseCase {

    PagedResponse<ClienteResponse> listarClientesPaginado(Pageable pageable);

    PagedResponse<ClienteResponse> listarClientesPorEstadoPaginado(EstadoCliente estado, Pageable pageable);

    List<ClienteResponse> listarClientes();

    List<ClienteResponse> listarClientesPorEstado(EstadoCliente estado);

    List<ClienteResponse> buscarClientesPorNombre(String nombre);

    List<ClienteResponse> listarClientesActivos();

    ClienteResponse obtenerCliente(Long id);

    ClienteResponse crearCliente(CreateClienteRequest request);

    ClienteResponse actualizarCliente(Long id, UpdateClienteRequest request);

    void eliminarCliente(Long id);

    ClienteHistorialResponse obtenerHistorialCliente(Long id);
}
