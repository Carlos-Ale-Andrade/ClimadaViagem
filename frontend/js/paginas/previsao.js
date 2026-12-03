import { consultarClima, salvarViagem } from '../servicos/api.js';
import { escapar, dataCurta, dataBR, horaTexto, graus } from '../util/formatacao.js';
import { desenharDetalheDia } from './detalheDia.js';

/**
 * Tela de previsão. Recebe tudo pela URL (ver buscar.js):
 *   #previsao?cidade=...&lat=...&lon=...&fuso=...&chegada=AAAA-MM-DD&hora=15&dias=5
 * Rota sem label: não aparece no menu de baixo.
 */
async function previsao(app, p) {
    const viagem = {
        cidade: p.get('cidade'),
        regiao: p.get('regiao') || null,
        pais: p.get('pais') || null,
        latitude: Number(p.get('lat')),
        longitude: Number(p.get('lon')),
        fusoHorario: p.get('fuso') || null,
        dataChegada: p.get('chegada'),
        horaChegada: Number(p.get('hora') ?? 12),
        dias: Number(p.get('dias')),
    };

    // Link aberto sem parâmetros (ex.: digitado à mão): volta para a busca
    if (!viagem.cidade || !viagem.dataChegada || !viagem.dias || Number.isNaN(viagem.latitude)) {
        window.location.hash = '#buscar';
        return;
    }

    app.innerHTML = `<p class="carregando">Buscando o clima de ${escapar(viagem.cidade)}…</p>`;

    let clima;
    try {
        clima = await consultarClima({
            lat: viagem.latitude, lon: viagem.longitude, fuso: viagem.fusoHorario,
            chegada: viagem.dataChegada, hora: viagem.horaChegada, dias: viagem.dias,
        });
    } catch (e) {
        app.innerHTML = `
            <a class="voltar" href="#buscar">← Nova busca</a>
            <div class="mensagem-erro">${escapar(e.message)}</div>`;
        return;
    }

    // Link da própria tela de previsão, com ou sem o parâmetro "dia" (usado na visão detalhada)
    const linkDia = dia => {
        const parametros = new URLSearchParams(p);
        if (dia) parametros.set('dia', dia); else parametros.delete('dia');
        return `#previsao?${parametros}`;
    };

    // Com ?dia=AAAA-MM-DD mostramos a visão detalhada, hora a hora, daquele dia
    const diaDetalhe = p.get('dia');
    if (diaDetalhe && clima.horasPorDia[diaDetalhe]) {
        desenharDetalheDia(app, clima, diaDetalhe, viagem.cidade, linkDia);
        return;
    }

    const local = [viagem.regiao, viagem.pais].filter(Boolean).join(', ');
    const rotuloFonte = fonte => fonte === 'PREVISAO'
        ? '<span class="selo">Previsão</span>'
        : '<span class="selo historico">Média histórica</span>';

    const c = clima.naChegada;
    const cartaoChegada = c ? `
        <section class="chegada">
            <div class="rotulo">Na chegada · ${dataCurta(clima.chegada)} às ${horaTexto(clima.horaChegada)}</div>
            <div class="icone-grande">${c.icone}</div>
            <div class="temp-grande">${graus(c.temperatura)}</div>
            <div>${escapar(c.condicao)}</div>
            <div class="detalhes">
                <span>💧 ${c.chanceChuva ?? '--'}% chuva</span>
                <span>🌧️ ${c.precipitacao ?? '--'} mm</span>
            </div>
            ${rotuloFonte(clima.fonteChegada)}
        </section>` : '';

    const faixaHoras = clima.horas.map(h => `
        <div class="hora ${h.hora === clima.horaChegada ? 'destaque' : ''}">
            <div class="h">${horaTexto(h.hora)}</div>
            <div class="i">${h.icone}</div>
            <div class="t">${graus(h.temperatura)}</div>
            <div class="c">💧${h.chanceChuva ?? '--'}%</div>
        </div>`).join('');

    const listaDias = clima.dias.map(d => `
        <a class="dia" href="${linkDia(d.data)}">
            <div>
                <div class="data">${dataCurta(d.data)}</div>
                <div class="cond">${escapar(d.condicao)}</div>
                ${rotuloFonte(d.fonte)}
            </div>
            <div class="icone">${d.icone}</div>
            <div class="temps">
                <span class="max">${graus(d.tempMax)}</span> <span class="min">${graus(d.tempMin)}</span>
                <div class="chuva">💧 ${d.chanceChuva ?? '--'}%</div>
            </div>
        </a>`).join('');

    app.innerHTML = `
        <div class="pilha">
            <div class="topo-previsao">
                <a class="voltar" href="#buscar">← Nova busca</a>
                <h2>${escapar(viagem.cidade)}</h2>
                <span class="suave">${escapar(local)}</span>
                <span class="suave">${dataBR(viagem.dataChegada)} · ${viagem.dias} ${viagem.dias === 1 ? 'dia' : 'dias'}</span>
            </div>

            ${clima.aviso ? `<div class="aviso">⚠️ ${escapar(clima.aviso)}</div>` : ''}
            ${cartaoChegada}

            ${clima.horas.length ? `
            <section class="cartao">
                <h3>Hora a hora no dia da chegada ${rotuloFonte(clima.fonteChegada)}</h3>
                <div class="horas">${faixaHoras}</div>
                <a class="link-detalhe" href="${linkDia(clima.chegada)}">Ver detalhes hora a hora →</a>
            </section>` : ''}

            <section class="cartao">
                <h3>Dia a dia da estadia</h3>
                <p class="suave dica-toque">Toque em um dia para ver a previsão hora a hora.</p>
                ${listaDias}
            </section>

            <section class="cartao">
                <h3>O que levar</h3>
                <ul class="dicas">${clima.dicas.map(d => `<li>${escapar(d)}</li>`).join('')}</ul>
            </section>

            <button class="botao" id="btn-salvar">Salvar esta viagem</button>
        </div>
    `;

    // Rola a faixa de horas até a hora da chegada
    const destaque = app.querySelector('.hora.destaque');
    if (destaque) destaque.scrollIntoView({ inline: 'center', block: 'nearest' });

    const botaoSalvar = app.querySelector('#btn-salvar');
    botaoSalvar.addEventListener('click', async () => {
        botaoSalvar.disabled = true;
        try {
            await salvarViagem(viagem);
            botaoSalvar.textContent = 'Viagem salva ✓ (veja na aba Viagens)';
        } catch (e) {
            botaoSalvar.disabled = false;
            alert(e.message);
        }
    });
}

export default {
    url: '#previsao',
    label: '',   // sem label = não aparece na navbar
    icon: '',
    pagina: previsao,
};
