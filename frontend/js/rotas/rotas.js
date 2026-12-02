import buscar from '../paginas/buscar.js';
import previsao from '../paginas/previsao.js';
import viagens from '../paginas/viagens.js';

// Mapa central de rotas: o roteador (main.js) e a navbar usam esta mesma lista.
// A ordem define a ordem dos itens no menu de baixo.
const mapaderotas = [
    buscar,
    viagens,
    previsao,   // sem label: não aparece no menu
];

export { mapaderotas };
