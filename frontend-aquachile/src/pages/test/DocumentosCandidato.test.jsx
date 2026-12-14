import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import DocumentosCandidato from '../DocumentosCandidato';
import api, * as apiService from '../../services/api';
import * as AuthContext from '../../context/AuthContext';

vi.mock('../../services/api', () => ({
  default: { get: vi.fn(), post: vi.fn(), delete: vi.fn() },
  analizarCvCandidato: vi.fn(),
  analizarCvPostulacion: vi.fn(),
  crearRequisitoCargo: vi.fn(),
  descargarCvPostulacion: vi.fn(),
  eliminarRequisitoCargo: vi.fn(),
  guardarValidacionAnalisis: vi.fn(),
  guardarValidacionPostulacion: vi.fn(),
  listarPostulacionesCandidato: vi.fn(),
  listarRequisitosCargo: vi.fn(),
  obtenerAnalisisCv: vi.fn(),
  obtenerAnalisisPostulacion: vi.fn(),
  obtenerCvPostulacion: vi.fn(),
}));

vi.mock('../../context/AuthContext', () => ({ useAuth: vi.fn() }));

function renderizar(state = { nombre: 'Camila Soto' }) {
  return render(
    <MemoryRouter initialEntries={[{ pathname: '/documentos/3', state }]}>
      <Routes>
        <Route path="/documentos/:idCandidato" element={<DocumentosCandidato />} />
      </Routes>
    </MemoryRouter>
  );
}

const meta = {
  id: 12,
  candidatoId: 3,
  nombreArchivo: 'CV_demo.pdf',
  tipoContenido: 'application/pdf',
  tamanoBytes: 2100,
  fechaCarga: '2026-11-07T15:30:00',
};

const analisisMock = {
  estadoRevision: 'PENDIENTE_REVISION',
  fechaGeneracion: '2026-12-10T10:00:00',
  modeloUtilizado: 'llama-3.3-70b-versatile',
  cargoPostula: 'Jefe de Planta',
  observacionesAnalista: 'Pendiente confirmar certificación.',
  datosActuales: {
    tituloProfesional: 'Ingeniero en Acuicultura',
    resumenProfesionalObjetivo: 'Profesional con experiencia en centros de cultivo.',
    matrizRequisitos: [
      {
        requisitoId: 1,
        requisito: 'Experiencia en salmonicultura',
        obligatorio: true,
        resultadoAnalisis: 'ENCONTRADO',
        estadoRevisionItem: 'PENDIENTE',
        observacionEvidencia: 'Acredita 3 años en planta. Pregunta sugerida: ¿Qué dotación lideró?',
        evidencia: { pagina: 1, estadoVerificacion: 'VERIFICADA', fragmento: 'Jefe de turno en planta Quellón' },
      },
      {
        requisitoId: 2,
        requisito: 'Normativa HACCP',
        obligatorio: false,
        resultadoAnalisis: 'REQUIERE_VERIFICACION',
        estadoRevisionItem: 'PENDIENTE',
        observacionEvidencia: 'Menciona calidad sin certificado adjunto.',
        evidencia: null,
      },
      {
        requisitoId: 3,
        requisito: 'Licencia Clase D',
        obligatorio: true,
        resultadoAnalisis: 'NO_IDENTIFICADO_EN_CV',
        estadoRevisionItem: 'PENDIENTE',
        observacionEvidencia: 'No aparece en el documento.',
        evidencia: null,
      },
    ],
    experienciasLaborales: [
      {
        cargo: 'Supervisor de Producción',
        empresa: 'Salmones Sur',
        periodo: '2022 - 2025',
        duracionCalculada: '36 meses',
        estadoRevisionItem: 'PENDIENTE',
        funciones: ['Control de procesos', 'Gestión de turnos'],
        evidencia: { pagina: 1, estadoVerificacion: 'VERIFICADA', fragmento: 'Supervisor en planta' },
      },
    ],
    formacionAcademica: [
      {
        titulo: 'Ingeniero en Acuicultura',
        institucion: 'Universidad Austral',
        periodo: '2016 - 2021',
        estadoAcademico: 'Titulado',
        evidencia: { pagina: 2, fragmento: 'Titulado en 2021' },
      },
    ],
    habilidadesTecnicas: [{ nombre: 'SAP', evidencia: { pagina: 2 } }],
    competenciasDeclaradas: [{ nombre: 'Liderazgo', evidencia: { pagina: 1 } }],
    certificacionesYLicencias: [{ nombre: 'HACCP', vigencia: 'Vigente' }],
    datosFaltantesOAmbiguos: [{ antecedente: 'Disponibilidad', motivo: 'No indicada en CV' }],
  },
};

describe('Módulo de CV auténticos - DocumentosCandidato', () => {
  beforeEach(() => {
    vi.clearAllMocks();
    AuthContext.useAuth.mockReturnValue({ usuario: { rol: 'ANALISTA' } });
    apiService.listarPostulacionesCandidato.mockResolvedValue([]);
    apiService.obtenerAnalisisCv.mockResolvedValue(null);
    apiService.listarRequisitosCargo.mockResolvedValue([]);
    URL.createObjectURL = vi.fn(() => 'blob:http://localhost/cv-mock');
    URL.revokeObjectURL = vi.fn();
    window.confirm = vi.fn(() => true);
  });

  function mockGetPorDefecto(docData = null, solicitudes = []) {
    api.get.mockImplementation((url) => {
      if (url === '/candidatos/3') {
        return Promise.resolve({ data: { id: 3, nombre: 'Camila Soto', cargoPostula: 'Jefe de Planta' } });
      }
      if (url === '/solicitudes') return Promise.resolve({ data: solicitudes });
      if (url === '/documentos/candidatos/3/descargar') {
        return Promise.resolve({ data: new Uint8Array([1, 2, 3]) });
      }
      if (url === '/documentos/candidatos/3/ficha-pdf') {
        return Promise.resolve({ data: new Uint8Array([4, 5, 6]) });
      }
      if (url === '/documentos/candidatos/3') {
        return docData
          ? Promise.resolve({ data: docData })
          : Promise.reject({ response: { status: 404 } });
      }
      return Promise.resolve({ data: null });
    });
  }

  it('muestra el formulario al Analista si no existe un CV y el nombre del candidato', async () => {
    mockGetPorDefecto(null);
    renderizar();

    expect(await screen.findByText(/todavía no tiene un CV adjunto/i)).toBeInTheDocument();
    expect(screen.getByText(/Camila Soto/i)).toBeInTheDocument();
    expect(screen.getByLabelText(/seleccionar documento pdf o word/i)).toBeInTheDocument();
  });

  it('sube un CV real mediante FormData, muestra el resultado y genera Ficha PDF', async () => {
    mockGetPorDefecto(null);
    api.post.mockResolvedValueOnce({ data: meta });
    const user = userEvent.setup();
    renderizar();

    const selector = await screen.findByLabelText(/seleccionar documento pdf o word/i);
    const cv = new File(['%PDF-1.4contenido ficticio'], 'CV_demo.pdf', { type: 'application/pdf' });
    await user.upload(selector, cv);
    await user.click(screen.getByRole('button', { name: /subir cv/i }));

    await waitFor(() => {
      expect(api.post).toHaveBeenCalledWith('/documentos/candidatos/3', expect.any(FormData));
      expect(screen.getByRole('status')).toHaveTextContent(/guardado correctamente/i);
    });

    await user.click(screen.getByRole('button', { name: /generar y descargar ficha pdf/i }));
    await waitFor(() => {
      expect(api.get).toHaveBeenCalledWith('/documentos/candidatos/3/ficha-pdf', { responseType: 'blob' });
      expect(screen.getByRole('status')).toHaveTextContent(/ficha pdf generada/i);
    });
  });

  it('impide seleccionar un archivo con extensión no permitida o mayor a 5 MB', async () => {
    mockGetPorDefecto(null);
    const user = userEvent.setup({ applyAccept: false });
    renderizar();

    const selector = await screen.findByLabelText(/seleccionar documento pdf o word/i);
    await user.upload(selector, new File(['texto'], 'nota.txt', { type: 'text/plain' }));
    expect(screen.getByRole('alert')).toHaveTextContent(/solo se aceptan documentos/i);
    expect(screen.getByRole('button', { name: /subir cv/i })).toBeDisabled();

    const archivoGrande = new File(['x'], 'pesado.pdf', { type: 'application/pdf' });
    Object.defineProperty(archivoGrande, 'size', { value: 6 * 1024 * 1024 });
    await user.upload(selector, archivoGrande);
    expect(screen.getByRole('alert')).toHaveTextContent(/entre 1 byte y 5 MB/i);
  });

  it('permite gestionar criterios del cargo, analizar con IA y validar antecedentes humanos', async () => {
    mockGetPorDefecto(meta);
    api.post.mockResolvedValueOnce({
      data: [
        {
          id: 1,
          categoria: 'EXPERIENCIA',
          nombreRequisito: 'Experiencia en salmonicultura',
          experienciaMinimaMeses: 24,
          obligatorio: true,
        },
      ],
    });
    apiService.crearRequisitoCargo.mockResolvedValueOnce({
      id: 2,
      categoria: 'CERTIFICACION',
      nombreRequisito: 'Normativa HACCP',
      descripcion: 'Certificación vigente',
      experienciaMinimaMeses: 6,
      obligatorio: false,
    });
    apiService.eliminarRequisitoCargo.mockResolvedValueOnce({});
    apiService.analizarCvCandidato.mockResolvedValueOnce(analisisMock);
    apiService.guardarValidacionAnalisis.mockResolvedValueOnce({
      ...analisisMock,
      estadoRevision: 'EN_REVISION',
    });

    const user = userEvent.setup();
    renderizar();

    expect(await screen.findByText('CV_demo.pdf')).toBeInTheDocument();

    // Cargar plantilla base del cargo
    await user.click(screen.getByRole('button', { name: /cargar plantilla base del cargo/i }));
    expect(await screen.findByText('Experiencia en salmonicultura')).toBeInTheDocument();

    // Agregar criterio personalizado
    await user.selectOptions(screen.getByLabelText(/dimensión \/ categoría/i), 'CERTIFICACION');
    await user.type(screen.getByLabelText(/criterio o requisito \*/i), 'Normativa HACCP');
    await user.type(screen.getByLabelText(/exp\. mínima en meses/i), '6');
    await user.type(screen.getByLabelText(/detalle verificable/i), 'Certificación vigente');
    await user.click(screen.getByLabelText(/criterio obligatorio/i));
    await user.click(screen.getByRole('button', { name: /agregar criterio/i }));
    expect(await screen.findByText('Normativa HACCP')).toBeInTheDocument();

    // Quitar criterio
    const botonesQuitar = screen.getAllByRole('button', { name: /quitar/i });
    await user.click(botonesQuitar[1]);

    // Ejecutar análisis con IA
    await user.click(screen.getByRole('button', { name: /analizar cv con ia/i }));
    expect(await screen.findByText(/semáforo de contraste contra criterios del cargo/i)).toBeInTheDocument();
    expect(screen.getByText(/¿Qué dotación lideró\?/i)).toBeInTheDocument();

    // Editar revisión humana y guardar borrador
    await user.selectOptions(screen.getByLabelText(/estado de cumplimiento normativa haccp/i), 'ENCONTRADO');
    await user.clear(screen.getByLabelText(/cargo experiencia 1/i));
    await user.type(screen.getByLabelText(/cargo experiencia 1/i), 'Jefe de Turno Planta');
    await user.type(screen.getByLabelText(/observaciones y notas de verificación/i), ' Verificado.');

    await user.click(screen.getByRole('button', { name: /guardar borrador de revisión/i }));
    await waitFor(() => {
      expect(apiService.guardarValidacionAnalisis).toHaveBeenCalledWith(
        '3',
        expect.objectContaining({ confirmarValidacion: false })
      );
    });

    // Validar definitivamente
    apiService.guardarValidacionAnalisis.mockResolvedValueOnce({
      ...analisisMock,
      estadoRevision: 'VALIDADO',
      usuarioValidador: 'analista.demo',
    });
    await user.click(screen.getByRole('button', { name: /validar antecedentes para evaluador/i }));
    expect(await screen.findByText(/^Validado por analista$/)).toBeInTheDocument();
  });

  it('carga postulaciones con carpeta privada, hash SHA-256 y bloquea edición si ya tiene solicitud', async () => {
    apiService.listarPostulacionesCandidato.mockResolvedValue([
      { id: 50, ofertaCargo: 'Jefe de Planta', candidatoNombre: 'Camila Soto' },
      { id: 51, ofertaCargo: 'Supervisor Calidad', candidatoNombre: 'Camila Soto' },
    ]);
    apiService.obtenerCvPostulacion.mockResolvedValue({
      id: 90,
      postulacionId: 50,
      nombreOriginal: 'CV_Postulacion50.pdf',
      tipoMime: 'application/pdf',
      tamanoBytes: 512,
      fechaCarga: '2026-12-01T09:00:00',
      hashSha256: 'abcdef1234567890abcdef1234567890',
      nombreContenedor: 'POST-50-CAMILA-SOTO',
      analizableIa: false,
      motivoNoAnalizable: 'Archivo escaneado sin texto seleccionable.',
    });
    apiService.obtenerAnalisisPostulacion.mockResolvedValue(null);
    apiService.descargarCvPostulacion.mockResolvedValue({ data: new Uint8Array([9, 8, 7]) });
    mockGetPorDefecto(null, [{ id: 8, candidato: { id: 3 } }]);

    const user = userEvent.setup();
    renderizar();

    expect(await screen.findByText('CV_Postulacion50.pdf')).toBeInTheDocument();
    expect(screen.getByText('POST-50-CAMILA-SOTO')).toBeInTheDocument();
    expect(screen.getByText(/archivo escaneado sin texto seleccionable/i)).toBeInTheDocument();
    expect(screen.getByText(/informe documental cerrado \(solo lectura\)/i)).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /descargar cv/i }));
    await waitFor(() => {
      expect(apiService.descargarCvPostulacion).toHaveBeenCalledWith(50);
    });
  });

  it('permite descargar y eliminar el CV al Analista', async () => {
    mockGetPorDefecto(meta);
    api.delete.mockResolvedValueOnce({});
    const user = userEvent.setup();
    renderizar();

    expect(await screen.findByText('CV_demo.pdf')).toBeInTheDocument();
    expect(screen.getByRole('heading', { name: /reemplazar currículum/i })).toBeInTheDocument();

    await user.click(screen.getByRole('button', { name: /descargar cv/i }));
    await waitFor(() => {
      expect(api.get).toHaveBeenCalledWith('/documentos/candidatos/3/descargar', { responseType: 'blob' });
      expect(URL.createObjectURL).toHaveBeenCalled();
    });

    await user.click(screen.getByRole('button', { name: /eliminar cv/i }));
    await waitFor(() => {
      expect(window.confirm).toHaveBeenCalled();
      expect(api.delete).toHaveBeenCalledWith('/documentos/candidatos/3');
      expect(screen.getByRole('status')).toHaveTextContent(/el cv se eliminó y su análisis quedó invalidado/i);
      expect(screen.getByText(/todavía no tiene un CV adjunto/i)).toBeInTheDocument();
    });
  });

  it('el Evaluador puede consultar y descargar el archivo, pero no subir ni eliminar', async () => {
    AuthContext.useAuth.mockReturnValue({ usuario: { rol: 'EVALUADOR' } });
    mockGetPorDefecto(meta);
    renderizar();

    expect(await screen.findByText('CV_demo.pdf')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: /descargar cv/i })).toBeInTheDocument();
    expect(screen.queryByLabelText(/seleccionar documento/i)).not.toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /eliminar cv/i })).not.toBeInTheDocument();
    expect(screen.getByRole('link', { name: /volver/i })).toHaveAttribute('href', '/solicitudes');
  });
});