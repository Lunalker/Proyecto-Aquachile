import { StrictMode } from 'react';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import { cleanup, fireEvent, render, screen, waitFor } from '@testing-library/react';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import TutorialEspecialistas from '../TutorialEspecialistas';
import api from '../../services/api';

const authState = vi.hoisted(() => ({
  usuario: { usuario: 'analista.prueba', rol: 'ANALISTA' },
}));

vi.mock('../../context/AuthContext', () => ({
  useAuth: () => authState,
}));

vi.mock('../../services/api', () => ({
  default: {
    get: vi.fn(),
    put: vi.fn(),
  },
}));

function renderTutorial(props = {}) {
  return render(
    <MemoryRouter initialEntries={['/']}>
      <Routes>
        <Route path="*" element={(
          <>
            <div className="sidebar-menu"><nav>Menú de prueba</nav></div>
            <div className="kpi-grid">Indicadores de prueba</div>
            <TutorialEspecialistas {...props} />
          </>
        )} />
      </Routes>
    </MemoryRouter>
  );
}

describe('TutorialEspecialistas', () => {
  beforeEach(() => {
    authState.usuario = { usuario: 'analista.prueba', rol: 'ANALISTA' };
    api.get.mockResolvedValue({ data: { completado: false } });
    api.put.mockResolvedValue({ data: { completado: true } });
  });

  afterEach(() => {
    cleanup();
    vi.clearAllMocks();
  });

  it('muestra la bienvenida automática para una cuenta interna sin recorrido completado', async () => {
    renderTutorial();

    expect(await screen.findByRole('heading', { name: /bienvenido\/a al espacio de especialistas/i })).toBeInTheDocument();
    expect(api.get).toHaveBeenCalledWith('/auth/tutorial');
  });

  it('muestra la bienvenida bajo React StrictMode sin perder la respuesta inicial', async () => {
    render(
      <StrictMode>
        <MemoryRouter initialEntries={['/']}>
          <TutorialEspecialistas />
        </MemoryRouter>
      </StrictMode>
    );

    expect(await screen.findByRole('heading', { name: /bienvenido\/a al espacio de especialistas/i })).toBeInTheDocument();
  });

  it('permite avanzar y volver al paso anterior', async () => {
    renderTutorial();
    fireEvent.click(await screen.findByRole('button', { name: /comenzar recorrido/i }));

    expect(await screen.findByText('Paso 1 de 10')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Siguiente' }));
    expect(await screen.findByText('Paso 2 de 10')).toBeInTheDocument();
    fireEvent.click(screen.getByRole('button', { name: 'Anterior' }));
    expect(await screen.findByText('Paso 1 de 10')).toBeInTheDocument();
  });

  it('guarda la omisión y no vuelve a mostrar la bienvenida al consultar el estado persistido', async () => {
    const primeraVista = renderTutorial();
    fireEvent.click(await screen.findByRole('button', { name: /omitir tutorial/i }));
    await waitFor(() => expect(api.put).toHaveBeenCalledWith('/auth/tutorial', { completado: true }));
    expect(screen.queryByRole('heading', { name: /bienvenido\/a al espacio de especialistas/i })).not.toBeInTheDocument();

    primeraVista.unmount();
    api.get.mockResolvedValueOnce({ data: { completado: true } });
    renderTutorial();
    await waitFor(() => expect(api.get).toHaveBeenCalledTimes(2));
    expect(screen.queryByRole('heading', { name: /bienvenido\/a al espacio de especialistas/i })).not.toBeInTheDocument();
  });

  it('permite abrir otra vez el tutorial desde la opción del perfil', async () => {
    api.get.mockResolvedValue({ data: { completado: true } });
    const { rerender } = render(
      <MemoryRouter initialEntries={['/']}>
        <TutorialEspecialistas replayToken={0} />
      </MemoryRouter>
    );
    await waitFor(() => expect(api.get).toHaveBeenCalled());
    expect(screen.queryByRole('dialog')).not.toBeInTheDocument();

    rerender(
      <MemoryRouter initialEntries={['/']}>
        <TutorialEspecialistas replayToken={1} />
      </MemoryRouter>
    );
    expect(await screen.findByRole('heading', { name: /bienvenido\/a al espacio de especialistas/i })).toBeInTheDocument();
  });
});
