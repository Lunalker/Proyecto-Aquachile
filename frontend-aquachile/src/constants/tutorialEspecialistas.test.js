import { describe, expect, it } from 'vitest';
import { obtenerClaveLocalTutorial, obtenerPasosTutorial } from './tutorialEspecialistas';

describe('contenido del tutorial para especialistas', () => {
  it('genera un recorrido propio para ANALISTA con sus módulos habilitados', () => {
    const pasos = obtenerPasosTutorial('ANALISTA');
    const rutas = pasos.map((paso) => paso.path).filter(Boolean);
    const titulos = pasos.map((paso) => paso.titulo);

    expect(rutas).toContain('/ofertas');
    expect(rutas).toContain('/calendario');
    expect(titulos).toContain('Currículum y análisis asistido');
    expect(titulos).toContain('Revisión de resultados de IA');
    expect(titulos).not.toContain('Registro de la evaluación');
  });

  it('genera un recorrido propio para EVALUADOR sin módulos exclusivos del ANALISTA', () => {
    const pasos = obtenerPasosTutorial('EVALUADOR');
    const rutas = pasos.map((paso) => paso.path).filter(Boolean);
    const titulos = pasos.map((paso) => paso.titulo);

    expect(rutas).toContain('/solicitudes');
    expect(rutas).not.toContain('/ofertas');
    expect(rutas).not.toContain('/');
    expect(titulos).toContain('Registro de la evaluación');
    expect(titulos).toContain('Resultados documentales validados');
    expect(titulos).not.toContain('Gestión de ofertas laborales');
    expect(titulos).not.toContain('Revisión de resultados de IA');
  });

  it('no crea un recorrido para roles que no son internos', () => {
    expect(obtenerPasosTutorial('CANDIDATO')).toEqual([]);
    expect(obtenerPasosTutorial(undefined)).toEqual([]);
  });

  it('mantiene una clave local distinta para cada usuario autenticado', () => {
    const analista = obtenerClaveLocalTutorial({ usuario: 'Analista.Demo' });
    const evaluador = obtenerClaveLocalTutorial({ usuario: 'evaluador.demo' });

    expect(analista).not.toBe(evaluador);
    expect(obtenerClaveLocalTutorial({ usuario: 'Analista.Demo' })).toBe(analista);
    expect(obtenerClaveLocalTutorial(null)).toBeNull();
  });
});
