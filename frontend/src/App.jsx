import { useEffect } from 'react';
import { BrowserRouter, Routes, Route, Navigate } from 'react-router-dom';
import useAuthStore from './store/authStore';

// Layout
import Layout from './components/Layout';
import ProtectedRoute from './components/ProtectedRoute';

// Auth Pages
import Login from './pages/Login';
import Register from './pages/Register';

// Main Pages
import Dashboard from './pages/Dashboard';
import TerrenosList from './pages/TerrenosList';
import TerrenoForm from './pages/TerrenoForm';
import TerrenoDetail from './pages/TerrenoDetail';
import VentasList from './pages/VentasList';
import VentaForm from './pages/VentaForm';
import VentaDetail from './pages/VentaDetail';
import PagoForm from './pages/PagoForm';
import ProyectosList from './pages/ProyectosList';
import ProyectoDetail from './pages/ProyectoDetail';
import ProyectoForm from './pages/ProyectoForm';
import ProyectoPlano from './pages/ProyectoPlano';
import PlanoValidatorPage from './pages/PlanoValidatorPage';
import ClientesList from './pages/ClientesList';
import ClienteForm from './pages/ClienteForm';
import ClienteDetail from './pages/ClienteDetail';
import ApartadosList from './pages/ApartadosList';
import ApartadoForm from './pages/ApartadoForm';
import ApartadoDetail from './pages/ApartadoDetail';
import CotizacionesList from './pages/CotizacionesList';
import CotizacionForm from './pages/CotizacionForm';
import CotizacionDetail from './pages/CotizacionDetail';
import PlanesPagoList from './pages/PlanesPagoList';
import PlanPagoDetail from './pages/PlanPagoDetail';
import PlanPagoForm from './pages/PlanPagoForm';
import PagosList from './pages/PagosList';
import FasesList from './pages/FasesList';
import FaseForm from './pages/FaseForm';
import AuditoriaPage from './pages/AuditoriaPage';
import PipelineKanbanPage from './pages/PipelineKanbanPage';
import PipelineBuilderPage from './pages/PipelineBuilderPage';
import PlanoEditorPage from './pages/PlanoEditorPage';
import DashboardBuilderPage from './pages/DashboardBuilderPage';

import { Toaster } from 'react-hot-toast';
import './App.css';

function App() {
  const { initialize } = useAuthStore();

  useEffect(() => {
    // Initialize auth state from localStorage
    initialize();

    // Initialize theme
    const savedTheme = localStorage.getItem('theme') || 'light';
    document.documentElement.setAttribute('data-theme', savedTheme);
  }, [initialize]);

  return (
    <BrowserRouter>
      <Toaster position="top-right" toastOptions={{ duration: 4000 }} />
      <Routes>
        {/* Public Routes */}
        <Route path="/login" element={<Login />} />
        <Route path="/register" element={<Register />} />

        {/* Protected Routes */}
        <Route
          path="/"
          element={
            <ProtectedRoute>
              <Layout />
            </ProtectedRoute>
          }
        >
          <Route index element={<Dashboard />} />

          {/* Proyectos */}
          <Route path="proyectos" element={<ProyectosList />} />
          <Route path="proyectos/nuevo" element={<ProyectoForm />} />
          <Route path="proyectos/:id" element={<ProyectoDetail />} />
          <Route path="proyectos/:id/editar" element={<ProyectoForm />} />
          <Route path="proyectos/:id/plano" element={<ProyectoPlano />} />
          <Route path="proyectos/:id/plano/editor" element={<PlanoEditorPage />} />
          <Route path="proyectos/:id/validar-plano" element={<PlanoValidatorPage />} />

          {/* Terrenos */}
          <Route path="terrenos" element={<TerrenosList />} />
          <Route path="terrenos/nuevo" element={<TerrenoForm />} />
          <Route path="terrenos/:id" element={<TerrenoDetail />} />
          <Route path="terrenos/:id/editar" element={<TerrenoForm />} />

          {/* Clientes */}
          <Route path="clientes" element={<ClientesList />} />
          <Route path="clientes/nuevo" element={<ClienteForm />} />
          <Route path="clientes/:id" element={<ClienteDetail />} />
          <Route path="clientes/:id/editar" element={<ClienteForm />} />

          {/* Ventas */}
          <Route path="ventas" element={<VentasList />} />
          <Route path="ventas/nueva" element={<VentaForm />} />
          <Route path="ventas/:id" element={<VentaDetail />} />
          <Route path="ventas/:ventaId/pagos/nuevo" element={<PagoForm />} />

          {/* Apartados */}
          <Route path="apartados" element={<ApartadosList />} />
          <Route path="apartados/nuevo" element={<ApartadoForm />} />
          <Route path="apartados/:id" element={<ApartadoDetail />} />

          {/* Cotizaciones */}
          <Route path="cotizaciones" element={<CotizacionesList />} />
          <Route path="cotizaciones/nueva" element={<CotizacionForm />} />
          <Route path="cotizaciones/:id" element={<CotizacionDetail />} />

          {/* Planes de Pago */}
          <Route path="planes-pago" element={<PlanesPagoList />} />
          <Route path="planes-pago/nuevo" element={<PlanPagoForm />} />
          <Route path="planes-pago/:id" element={<PlanPagoDetail />} />
          <Route path="planes-pago/:id/editar" element={<PlanPagoForm />} />

          {/* Pagos */}
          <Route path="pagos" element={<PagosList />} />

          {/* Fases */}
          <Route path="proyectos/:proyectoId/fases" element={<FasesList />} />
          <Route path="proyectos/:proyectoId/fases/nueva" element={<FaseForm />} />
          <Route path="proyectos/:proyectoId/fases/:id/editar" element={<FaseForm />} />

          {/* Auditoría */}
          <Route path="auditoria" element={<AuditoriaPage />} />

          {/* Visual-First Fase 1: Pipeline Kanban + Builder */}
          <Route path="pipeline" element={<PipelineKanbanPage />} />
          <Route path="pipeline/builder" element={<PipelineBuilderPage />} />

          {/* Visual-First Fase 3: Dashboard Builder */}
          <Route path="dashboard/builder" element={<DashboardBuilderPage />} />
        </Route>

        {/* Redirect any unknown route to home */}
        <Route path="*" element={<Navigate to="/" replace />} />
      </Routes>
    </BrowserRouter>
  );
}

export default App;
