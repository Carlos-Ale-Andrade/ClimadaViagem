import { listarViagens, excluirViagem } from '../servicos/api.js';
import { escapar, dataBR, horaTexto, hojeISO } from '../util/formatacao.js';

// Ícone da navbar (mala de viagem)
const ICONE = `<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><rect x="3" y="7" width="18" height="13" rx="2"/><path d="M9 7V5a2 2 0 0 1 2-2h2a2 2 0 0 1 2 2v2"/></svg>`;

async function viagens(app) {
    app.innerHTML = `<h2>Minhas viagens</h2><p class="carregando">Carregando…</p>`;

    let lista;
    try {
        lista = await listarViagens();
    } catch (e) {
        app.innerHTML = `<h2>Minhas viagens</h2><div class="mensagem-erro">${escapar(e.message)}</div>`;
        return;
    }

    if (lista.length === 0) {
        app.innerHTML = `
            <h2>Minhas viagens</h2>
            <div class="vazio">
                <p>Você ainda não salvou nenhuma viagem.</p>
                <p><a href="#buscar">Buscar o clima de um destino</a></p>
            </div>`;
        return;
    }

    const hoje = hojeISO();
    app.innerHTML = `
        <h2>Minhas viagens</h2>
        <div class="lista-viagens">
            ${lista.map(v => {
                const local = [v.regiao, v.pais].filter(Boolean).join(', ');
                const passada = v.dataChegada < hoje;   // datas ISO podem ser comparadas como texto
                return `
                <article class="cartao viagem-card ${passada ? 'passada' : ''}" data-id="${v.id}">
                    <div>
                        <div class="nome">${escapar(v.cidade)}</div>
                        <div class="suave">${escapar(local)}</div>
                        <div class="suave">
                            Chegada ${dataBR(v.dataChegada)} às ${horaTexto(v.horaChegada)} ·
                            ${v.dias} ${v.dias === 1 ? 'dia' : 'dias'}${passada ? ' · já passou' : ''}
                        </div>
                    </div>
                    <div class="acoes">
                        <button class="botao" data-acao="ver" ${passada ? 'disabled' : ''}>Ver clima</button>
                        <button class="botao botao-perigo" data-acao="excluir">Excluir</button>
                    </div>
                </article>`;
            }).join('')}
        </div>
    `;

    app.querySelectorAll('.viagem-card').forEach(cartao => {
        const viagem = lista.find(v => v.id === Number(cartao.dataset.id));

        cartao.querySelector('[data-acao="ver"]').addEventListener('click', () => {
            const parametros = new URLSearchParams({
                cidade: viagem.cidade, regiao: viagem.regiao ?? '', pais: viagem.pais ?? '',
                lat: viagem.latitude, lon: viagem.longitude, fuso: viagem.fusoHorario ?? '',
                chegada: viagem.dataChegada, hora: viagem.horaChegada, dias: viagem.dias,
            });
            window.location.hash = `#previsao?${parametros}`;
        });

        cartao.querySelector('[data-acao="excluir"]').addEventListener('click', async () => {
            if (!confirm(`Excluir a viagem para ${viagem.cidade}?`)) return;
            try {
                await excluirViagem(viagem.id);
                viagens(app);   // recarrega a lista
            } catch (e) {
                alert(e.message);
            }
        });
    });
}

export default {
    url: '#viagens',
    label: 'Viagens',
    icon: ICONE,
    pagina: viagens,
};
