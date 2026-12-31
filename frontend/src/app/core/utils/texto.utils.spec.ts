import { normalizarTextoBusqueda } from './texto.utils';

describe('normalizarTextoBusqueda', () => {
  it('devuelve cadena vacía ante undefined, cadena vacía o solo espacios', () => {
    expect(normalizarTextoBusqueda()).toBe('');
    expect(normalizarTextoBusqueda('')).toBe('');
    expect(normalizarTextoBusqueda('   \t\n  ')).toBe('');
  });

  it('recorta espacios extremos y convierte a minúsculas', () => {
    expect(normalizarTextoBusqueda('  María.GARCIA@Example.COM  ')).toBe('maria.garcia@example.com');
  });

  it('elimina diacríticos NFD incluyendo vocales acentuadas, diéresis y ñ', () => {
    expect(normalizarTextoBusqueda('ÁÉÍÓÚ ÜÑ áéíóú üñ')).toBe('aeiou un aeiou un');
  });
});
