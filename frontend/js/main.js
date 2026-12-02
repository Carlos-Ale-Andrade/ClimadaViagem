import { mapaderotas } from './rotas/rotas.js';
import { navbar, marcarAtivo } from './navbar/navbar.js';

const app = document.getElementById('app');
navbar(mapaderotas);

/**
 * Roteador por hash (igual ao projeto de referência).
 * A URL pode ter parâmetros depois do "?", por exemplo:
 *   #previsao?lat=38.7&lon=-9.1&chegada=2026-12-10&dias=5
 * Assim a página de previsão sobrevive a um "recarregar" e o link pode ser compartilhado.
 */
function renderizarPagina() {
    const hash = window.location.hash || '#buscar';
    const [caminho, textoParametros = ''] = hash.split('?');
    const parametros = new URLSearchParams(textoParametros);

    const rota = mapaderotas.find(r => r.url === caminho) ?? mapaderotas[0];
    marcarAtivo(rota.url);
    window.scrollTo(0, 0);
    rota.pagina(app, parametros);
}

window.addEventListener('hashchange', renderizarPagina);
renderizarPagina();
