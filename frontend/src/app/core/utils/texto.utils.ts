/**
 * Normaliza un texto para búsquedas insensibles a mayúsculas, espacios extremos y tildes (NFD).
 */
export function normalizarTextoBusqueda(valor?: string): string {
  return (valor ?? '')
    .trim()
    .toLowerCase()
    .normalize('NFD')
    .replace(/[\u0300-\u036f]/g, '');
}
