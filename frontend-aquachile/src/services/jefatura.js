import api from './api';

export async function obtenerDashboardJefatura(filtros = {}) {
  const respuesta = await api.get('/jefatura/dashboard', { params: filtros });
  return respuesta.data;
}
