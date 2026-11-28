import { routes } from './app.routes';

describe('rutas', () => {
  it('tiene una vista por cada sección del panel', () => {
    const paths = routes.map((r) => r.path);
    expect(paths).toEqual(expect.arrayContaining(['', 'catalogo', 'pedidos', 'soporte', 'analitica', 'sistema']));
  });
});
