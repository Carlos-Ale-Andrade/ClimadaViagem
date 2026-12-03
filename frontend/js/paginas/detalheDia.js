import { escapar, dataCurta, horaTexto, graus } from '../util/formatacao.js';

/**
 * Visão detalhada, hora a hora, de UM dia da estadia.
 * É chamada pela tela de previsão quando a URL tem o parâmetro "dia".
 *
 * @param app       elemento #app onde a tela é desenhada
 * @param clima     resposta de /api/clima (contém "horasPorDia" e "dias")
 * @param dia       data exibida (AAAA-MM-DD)
 * @param linkDia   função que gera o link (#previsao?...) para outro dia (ou para a visão geral, com null)
 */
export function desenharDetalheDia(app, clima, dia, cidade, linkDia) {
    const horas = clima.horasPorDia[dia] ?? [];
    const indice = clima.dias.findIndex(d => d.data === dia);
    const resumo = clima.dias[indice];
    const ehChegada = dia === clima.chegada;

    const anterior = indice > 0 ? clima.dias[indice - 1].data : null;
    const proximo = indice < clima.dias.length - 1 ? clima.dias[indice + 1].data : null;

    const selo = fonte => fonte === 'PREVISAO'
        ? '<span class="selo">Previsão</span>'
        : '<span class="selo historico">Média histórica</span>';

    app.innerHTML = `
        <div class="pilha">
            <div class="topo-previsao">
                <a class="voltar" href="${linkDia(null)}">← Voltar para a viagem</a>
                <h2>${escapar(cidade)}</h2>
            </div>

            <nav class="seletor-dia">
                ${anterior ? `<a href="${linkDia(anterior)}" aria-label="Dia anterior">‹</a>` : '<span></span>'}
                <div class="seletor-titulo">
                    <strong>${dataCurta(dia)}</strong>
                    ${ehChegada ? '<span class="suave">dia da chegada</span>' : ''}
                </div>
                ${proximo ? `<a href="${linkDia(proximo)}" aria-label="Próximo dia">›</a>` : '<span></span>'}
            </nav>

            ${resumo ? `
            <section class="cartao resumo-dia">
                <div class="icone-grande">${resumo.icone}</div>
                <div>
                    <div><strong>${graus(resumo.tempMax)}</strong> / ${graus(resumo.tempMin)} · ${escapar(resumo.condicao)}</div>
                    <div class="suave">💧 ${resumo.chanceChuva ?? '--'}% de chuva · 🌧️ ${resumo.precipitacao ?? '--'} mm · 💨 até ${resumo.ventoMax ?? '--'} km/h</div>
                    ${selo(resumo.fonte)}
                </div>
            </section>` : ''}

            ${resumo && resumo.fonte !== 'PREVISAO' ? `
            <div class="aviso">⚠️ Estes valores são a <strong>média das mesmas horas nos últimos 5 anos</strong>,
            não uma previsão. Servem para ter uma ideia do que costuma acontecer nessa época.</div>` : ''}

            ${horas.length === 0 ? '<div class="mensagem-erro">Sem dados por hora para este dia.</div>' : `
            <section class="cartao">
                <h3>Temperatura e chance de chuva</h3>
                ${graficoSvg(horas, ehChegada ? clima.horaChegada : null)}
                <p class="suave legenda">Linha: temperatura (°C) · Barras: chance de chuva (%)</p>
            </section>

            <section class="cartao">
                <h3>Hora a hora</h3>
                <p class="suave legenda">💧 chance de chuva · 🌧️ volume · 💨 vento · 💦 umidade · sens. = sensação térmica</p>
                <div class="lista-horas">
                    ${horas.map(h => linhaHora(h, ehChegada && h.hora === clima.horaChegada)).join('')}
                </div>
            </section>`}
        </div>
    `;

    // No dia da chegada, rola a lista até a hora em que a pessoa chega
    const destaque = app.querySelector('.linha-hora.destaque');
    if (destaque) destaque.scrollIntoView({ block: 'center' });
}

/** Uma linha da lista: hora, ícone, condição e os detalhes (sensação, vento, umidade, chuva). */
function linhaHora(h, chegada) {
    return `
        <div class="linha-hora ${chegada ? 'destaque' : ''}">
            <div class="lh-hora">${horaTexto(h.hora)}</div>
            <div class="lh-icone">${h.icone}</div>
            <div class="lh-meio">
                <div>${escapar(h.condicao)}${chegada ? ' <span class="selo">chegada</span>' : ''}</div>
                <div class="suave">💧 ${h.chanceChuva ?? '--'}% · 🌧️ ${h.precipitacao ?? '--'} mm</div>
                <div class="suave">💨 ${h.vento ?? '--'} km/h · 💦 ${h.umidade ?? '--'}%</div>
            </div>
            <div class="lh-temp">
                <strong>${graus(h.temperatura)}</strong>
                <div class="suave">sens. ${graus(h.sensacao)}</div>
            </div>
        </div>`;
}

/**
 * Gráfico em SVG desenhado "à mão" (sem biblioteca): linha da temperatura
 * e barras da chance de chuva. horaDestaque marca a hora da chegada.
 */
function graficoSvg(horas, horaDestaque) {
    const L = 340, A = 170;                       // largura e altura internas do desenho
    const margemX = 22, topo = 28, baseLinha = 100, baseBarras = 150;

    const temps = horas.map(h => h.temperatura).filter(t => t != null);
    if (temps.length === 0) return '<p class="suave">Sem temperaturas para o gráfico.</p>';
    const min = Math.floor(Math.min(...temps));
    const max = Math.ceil(Math.max(...temps));
    const faixa = Math.max(max - min, 1);

    const x = hora => margemX + (hora / 23) * (L - 2 * margemX);
    const y = t => baseLinha - ((t - min) / faixa) * (baseLinha - topo);

    const pontos = horas.filter(h => h.temperatura != null);
    const linha = pontos.map((h, i) => `${i ? 'L' : 'M'}${x(h.hora).toFixed(1)},${y(h.temperatura).toFixed(1)}`).join(' ');

    const barras = horas.map(h => {
        const altura = ((h.chanceChuva ?? 0) / 100) * (baseBarras - baseLinha - 14);
        return `<rect class="barra-chuva" x="${(x(h.hora) - 5).toFixed(1)}" y="${(baseBarras - altura).toFixed(1)}"
                      width="10" height="${altura.toFixed(1)}" rx="2"/>`;
    }).join('');

    // Rótulos de hora a cada 3 horas
    const rotulos = horas.filter(h => h.hora % 3 === 0).map(h =>
        `<text x="${x(h.hora).toFixed(1)}" y="${A - 4}" text-anchor="middle" class="eixo">${String(h.hora).padStart(2, '0')}h</text>`).join('');

    // Temperaturas escritas nos pontos de 3 em 3 horas
    const valores = pontos.filter(h => h.hora % 3 === 0).map(h =>
        `<text x="${x(h.hora).toFixed(1)}" y="${(y(h.temperatura) - 7).toFixed(1)}" text-anchor="middle" class="valor">${Math.round(h.temperatura)}°</text>`).join('');

    const destaque = horaDestaque == null ? '' :
        `<line x1="${x(horaDestaque)}" x2="${x(horaDestaque)}" y1="${topo - 12}" y2="${baseBarras}" class="marca-chegada"/>
         <text x="${x(horaDestaque)}" y="${topo - 16}" text-anchor="middle" class="eixo">chegada</text>`;

    return `
        <svg viewBox="0 0 ${L} ${A}" class="grafico" role="img" aria-label="Gráfico de temperatura e chuva por hora">
            ${destaque}
            ${barras}
            <path d="${linha}" class="linha-temp"/>
            ${pontos.map(h => `<circle cx="${x(h.hora).toFixed(1)}" cy="${y(h.temperatura).toFixed(1)}" r="2.5" class="ponto-temp"/>`).join('')}
            ${valores}
            ${rotulos}
        </svg>`;
}
