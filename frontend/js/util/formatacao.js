// Funções pequenas de formatação usadas pelas páginas.

/** Protege contra HTML injetado em textos que vêm da API (ex.: nome de cidade). */
export function escapar(texto) {
    return String(texto ?? '')
        .replaceAll('&', '&amp;')
        .replaceAll('<', '&lt;')
        .replaceAll('>', '&gt;')
        .replaceAll('"', '&quot;')
        .replaceAll("'", '&#39;');
}

/** "2026-12-10" -> "qui., 10 de dez." (sem usar new Date(texto), que erra o fuso horário). */
export function dataCurta(iso) {
    const [ano, mes, dia] = iso.split('-').map(Number);
    const data = new Date(ano, mes - 1, dia);
    return data.toLocaleDateString('pt-BR', { weekday: 'short', day: '2-digit', month: 'short' });
}

/** "2026-12-10" -> "10/12/2026" */
export function dataBR(iso) {
    const [ano, mes, dia] = iso.split('-');
    return `${dia}/${mes}/${ano}`;
}

/** 7 -> "07h" */
export function horaTexto(hora) {
    return String(hora).padStart(2, '0') + 'h';
}

/** 21.456 -> "21°"  (null vira "--") */
export function graus(valor) {
    return valor == null ? '--' : Math.round(valor) + '°';
}

/** Data de hoje no formato do <input type="date">: AAAA-MM-DD (no fuso do celular). */
export function hojeISO(somarDias = 0) {
    const d = new Date();
    d.setDate(d.getDate() + somarDias);
    const mes = String(d.getMonth() + 1).padStart(2, '0');
    const dia = String(d.getDate()).padStart(2, '0');
    return `${d.getFullYear()}-${mes}-${dia}`;
}
