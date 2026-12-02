import { buscarCidades } from '../servicos/api.js';
import { escapar, hojeISO } from '../util/formatacao.js';

// Ícone (SVG simples, sem biblioteca externa) mostrado na navbar
const ICONE = `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><circle cx="11" cy="11" r="7"/><path d="m21 21-4.3-4.3"/></svg>`;

function buscar(app) {
    // Cidade que o usuário escolheu na lista de sugestões (null = ainda não escolheu)
    let cidadeEscolhida = null;
    let temporizador = null;

    const horas = Array.from({ length: 24 }, (_, h) =>
        `<option value="${h}" ${h === 12 ? 'selected' : ''}>${String(h).padStart(2, '0')}:00</option>`).join('');

    app.innerHTML = `
        <div class="container-buscar">
            <h2 class="titulo-buscar">Para onde você vai viajar?</h2>
            <p class="suave">Veja o clima na chegada, hora a hora e dia a dia da sua estadia.</p>

            <div class="campo" id="area-cidade">
                <label for="input-cidade">Cidade de destino</label>
                <input type="text" id="input-cidade" placeholder="Ex.: Lisboa, Paris, Tóquio" autocomplete="off">
                <ul class="sugestoes" id="sugestoes"></ul>
            </div>

            <div class="campo">
                <label for="input-chegada">Data de chegada</label>
                <input type="date" id="input-chegada" value="${hojeISO(7)}" min="${hojeISO()}" max="${hojeISO(365)}">
            </div>

            <div class="linha-campos">
                <div class="campo">
                    <label for="input-hora">Hora de chegada</label>
                    <select id="input-hora">${horas}</select>
                </div>
                <div class="campo">
                    <label for="input-dias">Dias de estadia</label>
                    <input type="number" id="input-dias" value="3" min="1" max="30" inputmode="numeric">
                </div>
            </div>

            <div class="mensagem-erro" id="erro" hidden></div>
            <button class="botao" id="btn-ver" disabled>Ver clima</button>
        </div>
    `;

    const inputCidade = app.querySelector('#input-cidade');
    const listaSugestoes = app.querySelector('#sugestoes');
    const areaCidade = app.querySelector('#area-cidade');
    const botao = app.querySelector('#btn-ver');
    const caixaErro = app.querySelector('#erro');

    function mostrarErro(mensagem) {
        caixaErro.textContent = mensagem ?? '';
        caixaErro.hidden = !mensagem;
    }

    // Digitou: espera 400 ms parado e então busca (evita uma chamada a cada letra)
    inputCidade.addEventListener('input', () => {
        clearTimeout(temporizador);
        mostrarErro(null);
        const texto = inputCidade.value.trim();
        if (texto.length < 2) {
            listaSugestoes.innerHTML = '';
            return;
        }
        temporizador = setTimeout(() => pesquisar(texto), 400);
    });

    async function pesquisar(texto) {
        try {
            const cidades = await buscarCidades(texto);
            if (cidades.length === 0) {
                listaSugestoes.innerHTML = `<li class="suave">Nenhuma cidade encontrada.</li>`;
                return;
            }
            listaSugestoes.innerHTML = cidades.map((c, i) => `
                <li><button class="sugestao" data-indice="${i}">
                    ${escapar(c.nome)}
                    <small>${escapar([c.regiao, c.pais].filter(Boolean).join(', '))}</small>
                </button></li>`).join('');

            listaSugestoes.querySelectorAll('.sugestao').forEach(btn =>
                btn.addEventListener('click', () => escolher(cidades[btn.dataset.indice])));
        } catch (e) {
            mostrarErro(e.message);
        }
    }

    function escolher(cidade) {
        cidadeEscolhida = cidade;
        const local = [cidade.regiao, cidade.pais].filter(Boolean).join(', ');
        areaCidade.innerHTML = `
            <label>Cidade de destino</label>
            <div class="cidade-escolhida">
                <span><strong>${escapar(cidade.nome)}</strong><br><small class="suave">${escapar(local)}</small></span>
                <button id="trocar" type="button">Trocar</button>
            </div>`;
        areaCidade.querySelector('#trocar').addEventListener('click', () => buscar(app));
        botao.disabled = false;
    }

    botao.addEventListener('click', () => {
        const chegada = app.querySelector('#input-chegada').value;
        const dias = Number(app.querySelector('#input-dias').value);
        if (!chegada) return mostrarErro('Informe a data de chegada.');
        if (!Number.isInteger(dias) || dias < 1 || dias > 30) return mostrarErro('A estadia deve ter entre 1 e 30 dias.');

        // Vai para a tela de previsão levando tudo na URL
        const parametros = new URLSearchParams({
            cidade: cidadeEscolhida.nome,
            regiao: cidadeEscolhida.regiao ?? '',
            pais: cidadeEscolhida.pais ?? '',
            lat: cidadeEscolhida.latitude,
            lon: cidadeEscolhida.longitude,
            fuso: cidadeEscolhida.fusoHorario ?? '',
            chegada,
            hora: app.querySelector('#input-hora').value,
            dias,
        });
        window.location.hash = `#previsao?${parametros}`;
    });
}

export default {
    url: '#buscar',
    label: 'Buscar',
    icon: ICONE,
    pagina: buscar,
};
