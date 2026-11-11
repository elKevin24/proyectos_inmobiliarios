import { useEffect, useState } from 'react';
import { useNavigate, useLocation } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import toast from 'react-hot-toast';
import useVentaStore from '../store/ventaStore';
import useTerrenoStore from '../store/terrenoStore';
import clienteStore from '../store/clienteStore';
import '../styles/Ventas.css';
import { calculateMontoFinanciado } from '../utils/calculations';

function VentaForm() {
  const navigate = useNavigate();
  const location = useLocation();
  const { createVenta, isLoading } = useVentaStore();
  const { fetchTerrenos } = useTerrenoStore();
  const { clientes, fetchClientes } = clienteStore();
  const { register, handleSubmit, watch, setValue, formState: { errors } } = useForm({
    mode: 'onChange',
    defaultValues: {
      terrenoId: '',
      clienteId: '',
      montoTotal: '',
      enganche: '',
      metodoPago: 'EFECTIVO',
      tipoPlan: 'CREDITO',
      numeroCuotas: '12',
      frecuenciaPago: 'MENSUAL',
      tasaInteres: '0',
      diaPago: '1',
      observaciones: '',
    },
  });

  const [terrenosDisponibles, setTerrenosDisponibles] = useState([]);
  const [submitError, setSubmitError] = useState('');

  // Datos del apartado si viene desde conversión
  const apartadoData = location.state || null;

  useEffect(() => {
    loadData();
  }, []);

  const loadData = async () => {
    try {
      await fetchClientes();
      const allTerrenos = await fetchTerrenos();
      // Solo mostrar terrenos disponibles (o el terreno apartado en conversión)
      const disponibles = allTerrenos.filter(
        t => t.estado === 'DISPONIBLE' || t.id === Number(apartadoData?.terrenoId)
      );
      setTerrenosDisponibles(disponibles);

      // Si viene desde apartado, pre-llenar campos
      if (apartadoData) {
        if (apartadoData.terrenoId) {
          setValue('terrenoId', apartadoData.terrenoId, { shouldValidate: true });
        }
        if (apartadoData.clienteId) {
          setValue('clienteId', apartadoData.clienteId, { shouldValidate: true });
        }
        if (apartadoData.montoApartado) {
          setValue('enganche', apartadoData.montoApartado, { shouldValidate: true });
        }
      }
    } catch (error) {
      console.error('Error loading data:', error);
      setSubmitError('Error al cargar terrenos o clientes');
    }
  };

  const terrenoId = watch('terrenoId');

  useEffect(() => {
    if (terrenoId) {
      const terreno = terrenosDisponibles.find(t => t.id === parseInt(terrenoId, 10));
      if (terreno && terreno.precioFinal !== undefined && terreno.precioFinal !== null) {
        setValue('montoTotal', terreno.precioFinal, { shouldValidate: true, shouldDirty: true });
      }
    }
  }, [terrenoId, terrenosDisponibles, setValue]);

  const montoTotal = watch('montoTotal') || 0;
  const enganche = watch('enganche') || 0;
  const montoFinanciado = calculateMontoFinanciado(montoTotal, enganche);

  const onSubmit = async (data) => {
    try {
      setSubmitError('');
      const parsedMontoTotal = parseFloat(data.montoTotal);
      const parsedEnganche = parseFloat(data.enganche);
      const computedMontoFinanciado = calculateMontoFinanciado(parsedMontoTotal, parsedEnganche);
      const parsedTasaInteres = parseFloat(data.tasaInteres);

      const ventaData = {
        terrenoId: parseInt(data.terrenoId, 10),
        clienteId: parseInt(data.clienteId, 10),
        montoTotal: parsedMontoTotal,
        enganche: parsedEnganche,
        montoFinanciado: computedMontoFinanciado,
        metodoPago: data.metodoPago,
        observaciones: data.observaciones || null,
        // Incluir apartadoId si viene desde conversión
        apartadoId: apartadoData?.apartadoId || null,
        // Datos del plan de pago si hay financiamiento
        planPago: computedMontoFinanciado > 0 ? {
          tipoPlan: data.tipoPlan || 'CREDITO',
          numeroCuotas: parseInt(data.numeroCuotas, 10) || 12,
          frecuenciaPago: data.frecuenciaPago || 'MENSUAL',
          tasaInteres: Number.isFinite(parsedTasaInteres) ? parsedTasaInteres : 0,
          diaPago: parseInt(data.diaPago, 10) || 1
        } : null
      };

      await createVenta(ventaData);
      toast.success('Venta creada exitosamente');
      navigate('/ventas');
    } catch (error) {
      console.error('Error creating venta:', error);
      const message = error.response?.data?.message || 'Error al crear la venta';
      setSubmitError(message);
      toast.error(message);
    }
  };

  return (
    <div className="ventas-container">
      <div className="page-header">
        <div>
          <h1>Nueva Venta</h1>
          <p>Registra una nueva transacción de venta</p>
        </div>
      </div>

      {submitError && <div className="alert alert-error">{submitError}</div>}

      <form noValidate onSubmit={handleSubmit(onSubmit)} className="form-container">
        <h3>Información de la Venta</h3>
        <div className="form-grid">
          <div className="form-group">
            <label htmlFor="terrenoId">Terreno *</label>
            <select
              id="terrenoId"
              {...register('terrenoId', { required: 'El terreno es requerido' })}
            >
              <option value="">Seleccionar terreno</option>
              {terrenosDisponibles.map(terreno => (
                <option key={terreno.id} value={terreno.id}>
                  Lote {terreno.numero || terreno.numeroLote} - {terreno.area}m² - ${Number(terreno.precioFinal).toLocaleString('es-MX')}
                </option>
              ))}
            </select>
            {errors.terrenoId && <span data-testid="error-terreno" className="error-message">{errors.terrenoId.message}</span>}
          </div>

          <div className="form-group">
            <label htmlFor="clienteId">Cliente *</label>
            <select
              id="clienteId"
              {...register('clienteId', { required: 'El cliente es requerido' })}
            >
              <option value="">Seleccionar cliente</option>
              {clientes.map(cliente => (
                <option key={cliente.id} value={cliente.id}>
                  {cliente.nombre} {cliente.apellidos || cliente.apellido || ''} - {cliente.email}
                </option>
              ))}
            </select>
            {errors.clienteId && <span data-testid="error-cliente" className="error-message">{errors.clienteId.message}</span>}
          </div>

          <div className="form-group">
            <label htmlFor="montoTotal">Monto Total *</label>
            <input
              id="montoTotal"
              type="number"
              step="0.01"
              {...register('montoTotal', {
                required: 'El monto total es requerido',
                min: { value: 0, message: 'El monto debe ser mayor a 0' },
                deps: ['enganche']
              })}
              placeholder="500000.00"
            />
            {errors.montoTotal && <span className="error-message">{errors.montoTotal.message}</span>}
          </div>

          <div className="form-group">
            <label htmlFor="enganche">Enganche *</label>
            <input
              id="enganche"
              type="number"
              step="0.01"
              {...register('enganche', {
                required: 'El enganche es requerido',
                min: { value: 0, message: 'El enganche debe ser mayor o igual a 0' },
                validate: (val) => {
                  const numEnganche = Number(val);
                  const numTotal = Number(montoTotal);
                  if (numEnganche > numTotal) {
                    return 'El enganche no puede ser mayor al monto total';
                  }
                  return true;
                },
                deps: ['montoTotal']
              })}
              placeholder="100000.00"
            />
            {errors.enganche && <span data-testid="error-enganche" className="error-message">{errors.enganche.message}</span>}
          </div>

          <div className="form-group">
            <label htmlFor="metodoPago">Método de Pago del Enganche *</label>
            <select
              id="metodoPago"
              {...register('metodoPago', { required: 'El método de pago es requerido' })}
            >
              <option value="EFECTIVO">Efectivo</option>
              <option value="TRANSFERENCIA">Transferencia</option>
              <option value="CHEQUE">Cheque</option>
              <option value="TARJETA_CREDITO">Tarjeta de Crédito</option>
              <option value="TARJETA_DEBITO">Tarjeta de Débito</option>
            </select>
            {errors.metodoPago && <span className="error-message">{errors.metodoPago.message}</span>}
          </div>
        </div>

        <div className="monto-info" data-testid="monto-info">
          <div className="info-item">
            <span className="label">Monto Total:</span>
            <span className="value">${Number(montoTotal).toLocaleString('es-MX', { minimumFractionDigits: 2 })}</span>
          </div>
          <div className="info-item">
            <span className="label">Enganche:</span>
            <span className="value">${Number(enganche).toLocaleString('es-MX', { minimumFractionDigits: 2 })}</span>
          </div>
          <div className="info-item highlight">
            <span className="label">Monto a Financiar:</span>
            <span className="value" data-testid="monto-financiado">${Number(montoFinanciado).toLocaleString('es-MX', { minimumFractionDigits: 2 })}</span>
          </div>
        </div>

        {montoFinanciado > 0 && (
          <>
            <h3 data-testid="plan-financiamiento">Plan de Financiamiento</h3>
            <div className="form-grid">
              <div className="form-group">
                <label htmlFor="tipoPlan">Tipo de Plan</label>
                <select
                  id="tipoPlan"
                  {...register('tipoPlan')}
                >
                  <option value="CREDITO">Crédito</option>
                  <option value="APARTADO_CON_FINANCIAMIENTO">Apartado con Financiamiento</option>
                </select>
              </div>

              <div className="form-group">
                <label htmlFor="numeroCuotas">Número de Cuotas</label>
                <input
                  id="numeroCuotas"
                  type="number"
                  {...register('numeroCuotas')}
                  placeholder="12"
                  defaultValue="12"
                />
              </div>

              <div className="form-group">
                <label htmlFor="frecuenciaPago">Frecuencia de Pago</label>
                <select
                  id="frecuenciaPago"
                  {...register('frecuenciaPago')}
                >
                  <option value="SEMANAL">Semanal</option>
                  <option value="QUINCENAL">Quincenal</option>
                  <option value="MENSUAL">Mensual</option>
                  <option value="BIMESTRAL">Bimestral</option>
                  <option value="TRIMESTRAL">Trimestral</option>
                  <option value="SEMESTRAL">Semestral</option>
                  <option value="ANUAL">Anual</option>
                </select>
              </div>

              <div className="form-group">
                <label htmlFor="tasaInteres">Tasa de Interés Anual (%)</label>
                <input
                  id="tasaInteres"
                  type="number"
                  step="0.01"
                  {...register('tasaInteres')}
                  placeholder="10.00"
                  defaultValue="0"
                />
              </div>

              <div className="form-group">
                <label htmlFor="diaPago">Día de Pago</label>
                <input
                  id="diaPago"
                  type="number"
                  min="1"
                  max="31"
                  {...register('diaPago')}
                  placeholder="1"
                  defaultValue="1"
                />
              </div>
            </div>
          </>
        )}

        <div className="form-grid single-column">
          <div className="form-group">
            <label htmlFor="observaciones">Observaciones</label>
            <textarea
              id="observaciones"
              {...register('observaciones')}
              placeholder="Notas adicionales sobre la venta..."
              rows={4}
            />
          </div>
        </div>

        <div className="form-actions">
          <button
            type="button"
            onClick={() => navigate('/ventas')}
            className="btn btn-secondary"
          >
            Cancelar
          </button>
          <button
            type="submit"
            className="btn btn-primary"
            disabled={isLoading}
          >
            {isLoading ? 'Creando...' : 'Crear Venta'}
          </button>
        </div>
      </form>
    </div>
  );
}

export default VentaForm;
