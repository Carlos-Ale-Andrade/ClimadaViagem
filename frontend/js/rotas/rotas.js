import buscar from '../paginas/buscar.js';
import previsao from '../paginas/previsao.js';

// Mapa central de rotas: o roteador (main.js) e a navbar usam esta mesma lista.
const mapaderotas = [
    buscar,
    previsao,
];

export { mapaderotas };
