// Único lugar do front-end que conversa com o back-end.
// O Nginx repassa tudo que começa com /api para o Spring Boot, então usamos caminho relativo.

async function requisicao(caminho, opcoes = {}) {
    let resposta;
    try {
        resposta = await fetch(caminho, opcoes);
    } catch {
        throw new Error('Sem conexão com o servidor. Verifique sua internet.');
    }
    if (resposta.status === 204) return null;

    const corpo = await resposta.json().catch(() => ({}));
    if (!resposta.ok) {
        // O back-end sempre devolve {"erro": "mensagem"}
        throw new Error(corpo.erro || 'Algo deu errado. Tente novamente.');
    }
    return corpo;
}

export function buscarCidades(nome) {
    return requisicao(`/api/cidades?nome=${encodeURIComponent(nome)}`);
}

export function consultarClima({ lat, lon, fuso, chegada, hora, dias }) {
    const params = new URLSearchParams({ lat, lon, chegada, hora, dias });
    if (fuso) params.set('fuso', fuso);
    return requisicao(`/api/clima?${params}`);
}

export function listarViagens() {
    return requisicao('/api/viagens');
}

export function salvarViagem(viagem) {
    return requisicao('/api/viagens', {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(viagem),
    });
}

export function excluirViagem(id) {
    return requisicao(`/api/viagens/${id}`, { method: 'DELETE' });
}
