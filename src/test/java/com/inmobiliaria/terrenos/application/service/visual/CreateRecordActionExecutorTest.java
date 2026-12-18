package com.inmobiliaria.terrenos.application.service.visual;

import com.inmobiliaria.terrenos.application.dto.apartado.ApartadoResponse;
import com.inmobiliaria.terrenos.application.dto.apartado.CreateApartadoRequest;
import com.inmobiliaria.terrenos.application.dto.visual.PipelineVisualConfig;
import com.inmobiliaria.terrenos.application.port.in.ApartadoUseCase;
import com.inmobiliaria.terrenos.application.port.in.PipelineExecuteUseCase;
import com.inmobiliaria.terrenos.domain.entity.Terreno;
import com.inmobiliaria.terrenos.domain.repository.TerrenoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreateRecordActionExecutorTest {

    @Mock
    private ApartadoUseCase apartadoUseCase;

    @Mock
    private TerrenoRepository terrenoRepository;

    private CreateRecordActionExecutor executor;
    private PipelineExecuteUseCase.ExecutionContext context;

    @BeforeEach
    void setUp() {
        executor = new CreateRecordActionExecutor(apartadoUseCase, terrenoRepository);
        context = new PipelineExecuteUseCase.ExecutionContext(
                1L, 7L, "vendedor@test.com", "corr-1", null, null, Map.of());
    }

    private PipelineVisualConfig.ActionConfig action(Map<String, Object> params) {
        return PipelineVisualConfig.ActionConfig.builder()
                .id("crear-apartado")
                .type("CREATE_RECORD")
                .params(params)
                .blocking(true)
                .build();
    }

    @Test
    void creaApartadoReal_usaContextoDelKanban() {
        when(apartadoUseCase.crearApartado(any(CreateApartadoRequest.class)))
                .thenReturn(ApartadoResponse.builder().id(99L).build());
        var ctx = new PipelineExecuteUseCase.ExecutionContext(1L, 7L, "v@test.com", "c1", null, null,
                Map.of("clienteNombre", "Juan Pérez", "montoApartado", 5000));

        Object result = executor.execute(
                action(Map.of("recordType", "APARTADO")), "TERRENO", 42L, ctx);

        assertInstanceOf(Map.class, result);
        assertEquals(99L, ((Map<?, ?>) result).get("apartadoId"));

        ArgumentCaptor<CreateApartadoRequest> captor = ArgumentCaptor.forClass(CreateApartadoRequest.class);
        verify(apartadoUseCase).crearApartado(captor.capture());
        assertEquals(42L, captor.getValue().getTerrenoId());
        assertEquals("Juan Pérez", captor.getValue().getClienteNombre());
        assertEquals(0, new BigDecimal("5000").compareTo(captor.getValue().getMontoApartado()));
    }

    @Test
    void sinMonto_usaDiezPorCientoDelPrecio() {
        when(apartadoUseCase.crearApartado(any(CreateApartadoRequest.class)))
                .thenReturn(ApartadoResponse.builder().id(100L).build());
        Terreno terreno = Terreno.builder()
                .precioBase(new BigDecimal("100000"))
                .precioFinal(new BigDecimal("100000"))
                .build();
        when(terrenoRepository.findById(42L)).thenReturn(Optional.of(terreno));

        executor.execute(action(Map.of("recordType", "APARTADO")), "TERRENO", 42L, context);

        ArgumentCaptor<CreateApartadoRequest> captor = ArgumentCaptor.forClass(CreateApartadoRequest.class);
        verify(apartadoUseCase).crearApartado(captor.capture());
        assertEquals(0, new BigDecimal("10000").compareTo(captor.getValue().getMontoApartado()));
    }

    @Test
    void recordTypeNoSoportado_fallaSinCrear() {
        assertThrows(IllegalArgumentException.class, () ->
                executor.execute(action(Map.of("recordType", "VENTA")), "TERRENO", 42L, context));
        verify(apartadoUseCase, never()).crearApartado(any());
    }
}
