import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { useLocation, useNavigate } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import api from '../services/api';
import { obtenerClaveLocalTutorial, obtenerPasosTutorial } from '../constants/tutorialEspecialistas';
import './TutorialEspecialistas.css';

const TIEMPO_ESPERA_ELEMENTO = 220;
const INTENTOS_ELEMENTO = 12;

function obtenerRutaPaso(paso, indice, pasos, rutasResueltas) {
  if (rutasResueltas[indice]) return rutasResueltas[indice];
  if (paso.pathFromStep !== undefined) {
    return rutasResueltas[paso.pathFromStep] || pasos[paso.pathFromStep]?.path || null;
  }
  return paso.path || null;
}

function buscarEnlaceVisible(selector) {
  if (!selector) return null;
  return [...document.querySelectorAll(selector)].find((elemento) => {
    const href = elemento.getAttribute('href');
    const rect = elemento.getBoundingClientRect();
    return href && rect.width > 0 && rect.height > 0;
  }) || null;
}

export default function TutorialEspecialistas({ replayToken = 0 }) {
  const { usuario } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const pasos = useMemo(() => obtenerPasosTutorial(usuario?.rol), [usuario?.rol]);
  const claveLocal = obtenerClaveLocalTutorial(usuario);

  const [vista, setVista] = useState(null);
  const [indice, setIndice] = useState(0);
  const [rutasResueltas, setRutasResueltas] = useState({});
  const [resaltado, setResaltado] = useState(null);
  const [posicionTarjeta, setPosicionTarjeta] = useState(null);
  const objetivoRef = useRef(null);

  const guardarFinalizacion = useCallback(async () => {
    if (claveLocal) {
      try {
        window.localStorage.setItem(claveLocal, 'completado');
      } catch {
        // La preferencia principal se conserva en el backend.
      }
    }
    try {
      await api.put('/auth/tutorial', { completado: true });
    } catch (error) {
      // El respaldo local evita repetir el aviso en este navegador si el backend no está disponible.
      console.warn('No se pudo sincronizar la preferencia del tutorial con el servidor.', error);
    }
  }, [claveLocal]);

  useEffect(() => {
    if (!usuario || pasos.length === 0) return undefined;
    // El efecto puede ejecutarse dos veces en StrictMode durante desarrollo; cada ejecución
    // mantiene su propio indicador para no perder la respuesta tras la limpieza anterior.
    let activo = true;

    async function comprobarPrimeraEjecucion() {
      try {
        const respuesta = await api.get('/auth/tutorial');
        if (activo && !respuesta.data?.completado) setVista('bienvenida');
      } catch (error) {
        let completadoLocal = false;
        if (claveLocal) {
          try {
            completadoLocal = window.localStorage.getItem(claveLocal) === 'completado';
          } catch {
            completadoLocal = false;
          }
        }
        if (activo && !completadoLocal) setVista('bienvenida');
        if (activo) console.warn('No se pudo consultar la preferencia del tutorial.', error);
      }
    }

    comprobarPrimeraEjecucion();
    return () => { activo = false; };
  }, [usuario, pasos.length, claveLocal]);

  useEffect(() => {
    if (replayToken > 0) {
      setIndice(0);
      setRutasResueltas({});
      setResaltado(null);
      setVista('bienvenida');
    }
  }, [replayToken]);

  const omitirTutorial = useCallback(() => {
    void guardarFinalizacion();
    setVista(null);
    setResaltado(null);
  }, [guardarFinalizacion]);

  const comenzarTutorial = useCallback(() => {
    setIndice(0);
    setRutasResueltas({});
    setVista('recorrido');
  }, []);

  const finalizarTutorial = useCallback(() => {
    void guardarFinalizacion();
    setVista('finalizado');
    setResaltado(null);
  }, [guardarFinalizacion]);

  const avanzar = useCallback(() => {
    if (indice >= pasos.length - 1) {
      finalizarTutorial();
      return;
    }

    const siguienteIndice = indice + 1;
    const siguientePaso = pasos[siguienteIndice];

    if (siguientePaso?.fromLinkSelector) {
      const enlace = buscarEnlaceVisible(siguientePaso.fromLinkSelector);
      const href = enlace?.getAttribute('href');
      if (!href) {
        setIndice(siguienteIndice + (siguientePaso.omitirSiNoHayEnlace ? 1 : 0));
        return;
      }
      setRutasResueltas((actuales) => ({ ...actuales, [siguienteIndice]: href }));
    }

    if (siguientePaso?.pathFromStep !== undefined) {
      const rutaOrigen = rutasResueltas[siguientePaso.pathFromStep] || pasos[siguientePaso.pathFromStep]?.path;
      if (!rutaOrigen) {
        setIndice(siguienteIndice + (siguientePaso.omitirSiNoHayRuta ? 1 : 0));
        return;
      }
      setRutasResueltas((actuales) => ({ ...actuales, [siguienteIndice]: rutaOrigen }));
    }

    setIndice(siguienteIndice);
  }, [finalizarTutorial, indice, pasos, rutasResueltas]);

  const retroceder = useCallback(() => {
    if (indice > 0) setIndice((actual) => actual - 1);
  }, [indice]);

  useEffect(() => {
    if (vista !== 'recorrido') return undefined;
    const paso = pasos[indice];
    if (!paso) {
      finalizarTutorial();
      return undefined;
    }

    let intentos = 0;
    let temporizador = null;
    let cancelado = false;
    setResaltado(null);
    setPosicionTarjeta(null);
    objetivoRef.current = null;

    const ruta = obtenerRutaPaso(paso, indice, pasos, rutasResueltas);
    if (!ruta) {
      if (paso.omitirSiNoHayRuta) setIndice((actual) => actual + 1);
      return undefined;
    }

    if (location.pathname !== ruta) {
      navigate(ruta);
      return undefined;
    }

    const selector = window.innerWidth <= 790 && paso.mobileSelector
      ? paso.mobileSelector
      : paso.selector;

    temporizador = window.setInterval(() => {
      if (cancelado) return;
      const elemento = document.querySelector(selector);
      const rect = elemento?.getBoundingClientRect();
      if (elemento && rect && rect.width > 0 && rect.height > 0) {
        window.clearInterval(temporizador);
        objetivoRef.current = elemento;
        if (typeof elemento.scrollIntoView === 'function') {
          elemento.scrollIntoView({ behavior: 'smooth', block: 'center', inline: 'nearest' });
        }
        window.setTimeout(() => {
          if (!cancelado) actualizarPosicion(elemento);
        }, 180);
        return;
      }

      intentos += 1;
      if (intentos >= INTENTOS_ELEMENTO) {
        window.clearInterval(temporizador);
        if (paso.omitirSiNoExiste) setIndice((actual) => actual + 1);
        else setResaltado(null);
      }
    }, TIEMPO_ESPERA_ELEMENTO);

    function actualizarPosicion(elemento) {
      if (!elemento || !elemento.isConnected) return;
      const caja = elemento.getBoundingClientRect();
      const margen = 12;
      const anchoTarjeta = Math.min(390, window.innerWidth - 32);
      const altoEstimado = 250;
      let left = Math.min(Math.max(16, caja.left), window.innerWidth - anchoTarjeta - 16);
      let top = caja.bottom + margen;
      if (top + altoEstimado > window.innerHeight - 12) {
        top = Math.max(12, caja.top - altoEstimado - margen);
      }
      if (caja.height >= window.innerHeight - 32) top = 16;
      setResaltado({
        top: Math.max(6, caja.top - 5),
        left: Math.max(6, caja.left - 5),
        width: Math.max(12, caja.width + 10),
        height: Math.max(12, caja.height + 10),
      });
      setPosicionTarjeta({ top, left, width: anchoTarjeta });
    }

    const actualizar = () => actualizarPosicion(objetivoRef.current);
    window.addEventListener('resize', actualizar);
    window.addEventListener('scroll', actualizar, true);

    return () => {
      cancelado = true;
      if (temporizador) window.clearInterval(temporizador);
      window.removeEventListener('resize', actualizar);
      window.removeEventListener('scroll', actualizar, true);
    };
  }, [vista, indice, pasos, rutasResueltas, location.pathname, navigate, finalizarTutorial]);

  useEffect(() => {
    if (!['bienvenida', 'recorrido'].includes(vista)) return undefined;
    const cerrarConEscape = (event) => {
      if (event.key === 'Escape') omitirTutorial();
    };
    window.addEventListener('keydown', cerrarConEscape);
    return () => window.removeEventListener('keydown', cerrarConEscape);
  }, [vista, omitirTutorial]);

  if (!vista || pasos.length === 0) return null;

  if (vista === 'bienvenida') {
    return (
      <div className="tour-layer tour-layer-centered" role="presentation">
        <section className="tour-dialog" role="dialog" aria-modal="true" aria-labelledby="tour-welcome-title">
          <div className="tour-brand-mark" aria-hidden="true">A</div>
          <p className="tour-eyebrow">AQUACHILE · PLATAFORMA INTERNA</p>
          <h2 id="tour-welcome-title">Bienvenido/a al espacio de especialistas</h2>
          <p className="tour-description">
            Te guiaremos por las herramientas disponibles para tu rol de {usuario?.rol === 'ANALISTA' ? 'Analista' : 'Evaluador'}.
            El recorrido es breve y puedes omitirlo o volver a consultarlo desde tu perfil.
          </p>
          <div className="tour-dialog-actions">
            <button type="button" className="tour-button tour-button-primary" onClick={comenzarTutorial}>Comenzar recorrido</button>
            <button type="button" className="tour-button tour-button-quiet" onClick={omitirTutorial}>Omitir tutorial</button>
          </div>
        </section>
      </div>
    );
  }

  if (vista === 'finalizado') {
    return (
      <div className="tour-layer tour-layer-centered" role="presentation">
        <section className="tour-dialog" role="dialog" aria-modal="true" aria-labelledby="tour-complete-title">
          <div className="tour-complete-icon" aria-hidden="true">✓</div>
          <p className="tour-eyebrow">RECORRIDO COMPLETADO</p>
          <h2 id="tour-complete-title">Ya puedes continuar con tu trabajo</h2>
          <p className="tour-description">Has revisado las principales herramientas disponibles para tu rol. Puedes volver a ver este recorrido desde la opción ubicada junto a tu perfil.</p>
          <div className="tour-dialog-actions">
            <button type="button" className="tour-button tour-button-primary" onClick={() => setVista(null)}>Finalizar</button>
          </div>
        </section>
      </div>
    );
  }

  const pasoActual = pasos[indice];
  if (!pasoActual) return null;

  return (
    <div className="tour-layer tour-layer-spotlight" role="presentation">
      {resaltado ? (
        <div
          className="tour-spotlight"
          style={{ top: resaltado.top, left: resaltado.left, width: resaltado.width, height: resaltado.height }}
          aria-hidden="true"
        />
      ) : <div className="tour-dim" aria-hidden="true" />}
      <section
        className="tour-step-card"
        style={posicionTarjeta || { top: '50%', left: '50%', transform: 'translate(-50%, -50%)' }}
        role="dialog"
        aria-modal="true"
        aria-labelledby="tour-step-title"
      >
        <div className="tour-step-topline">
          <span className="tour-eyebrow">RECORRIDO PARA {usuario?.rol}</span>
          <button type="button" className="tour-close" onClick={omitirTutorial} aria-label="Cerrar tutorial">×</button>
        </div>
        <div className="tour-progress-copy">Paso {indice + 1} de {pasos.length}</div>
        <div className="tour-progress-track" aria-label={`Progreso: paso ${indice + 1} de ${pasos.length}`}>
          <span style={{ width: `${((indice + 1) / pasos.length) * 100}%` }} />
        </div>
        <h2 id="tour-step-title">{pasoActual.titulo}</h2>
        <p className="tour-description">{pasoActual.descripcion}</p>
        <div className="tour-step-actions">
          <button type="button" className="tour-button tour-button-quiet" onClick={omitirTutorial}>Omitir tutorial</button>
          <div className="tour-step-navigation">
            <button type="button" className="tour-button tour-button-secondary" onClick={retroceder} disabled={indice === 0}>Anterior</button>
            <button type="button" className="tour-button tour-button-primary" onClick={avanzar}>{indice === pasos.length - 1 ? 'Finalizar' : 'Siguiente'}</button>
          </div>
        </div>
      </section>
    </div>
  );
}
