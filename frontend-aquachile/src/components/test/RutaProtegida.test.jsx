import { describe, expect, it, vi, beforeEach } from 'vitest';
import { render, screen } from '@testing-library/react';
import { MemoryRouter, Routes, Route } from 'react-router-dom';
import RutaProtegida from '../RutaProtegida';
import * as AuthContext from '../../context/AuthContext';

vi.mock('../../context/AuthContext', () => ({
  useAuth: vi.fn(),
}));

describe('RutaProtegida', () => {
  beforeEach(() => {
    vi.clearAllMocks();
  });

  const renderRutas = (rutaInicial = '/privado', roles = ['ANALISTA']) =>
    render(
      <MemoryRouter initialEntries={[rutaInicial]}>
        <Routes>
          <Route path="/login" element={<div>Pantalla Login</div>} />
          <Route path="/jefatura" element={<div>Panel Jefatura</div>} />
          <Route path="/solicitudes" element={<div>Lista Solicitudes</div>} />
          <Route path="/" element={<div>Inicio Analista</div>} />
          <Route element={<RutaProtegida roles={roles} />}>
            <Route path="/privado" element={<div>Contenido Autorizado</div>} />
          </Route>
        </Routes>
      </MemoryRouter>
    );

  it('muestra estado de carga mientras se verifica la sesión', () => {
    AuthContext.useAuth.mockReturnValue({ usuario: null, cargando: true });
    renderRutas();
    expect(screen.getByRole('status')).toHaveTextContent(/verificando sesión/i);
  });

  it('redirige a /login cuando no hay usuario autenticado', () => {
    AuthContext.useAuth.mockReturnValue({ usuario: null, cargando: false });
    renderRutas();
    expect(screen.getByText('Pantalla Login')).toBeInTheDocument();
  });

  it('redirige según el rol cuando el usuario no tiene permiso para la ruta', () => {
    AuthContext.useAuth.mockReturnValue({ usuario: { rol: 'JEFATURA' }, cargando: false });
    renderRutas('/privado', ['ANALISTA']);
    expect(screen.getByText('Panel Jefatura')).toBeInTheDocument();
  });

  it('redirige a /solicitudes si un EVALUADOR entra a ruta exclusiva de ANALISTA', () => {
    AuthContext.useAuth.mockReturnValue({ usuario: { rol: 'EVALUADOR' }, cargando: false });
    renderRutas('/privado', ['ANALISTA']);
    expect(screen.getByText('Lista Solicitudes')).toBeInTheDocument();
  });

  it('renderiza el contenido protegido cuando el rol está autorizado', () => {
    AuthContext.useAuth.mockReturnValue({ usuario: { rol: 'ANALISTA' }, cargando: false });
    renderRutas('/privado', ['ANALISTA']);
    expect(screen.getByText('Contenido Autorizado')).toBeInTheDocument();
  });
});