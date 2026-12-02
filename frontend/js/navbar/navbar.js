// Navbar montada a partir do mapa de rotas (mesma ideia do projeto de referência):
// para criar um novo item no menu basta adicionar uma página em rotas.js.

function navbar(rotas) {
    const barra = document.getElementById('navbar');
    barra.innerHTML = `
        <nav class="navbar">
            ${rotas
                .filter(rota => rota.label !== '')   // rotas sem label (ex.: previsão) não aparecem no menu
                .map(rota => `
                    <li>
                        <a href="${rota.url}" class="navbar-item" data-rota="${rota.url}">
                            ${rota.icon}
                            ${rota.label}
                        </a>
                    </li>`).join('')}
        </nav>
    `;
}

/** Marca como "ativo" o item do menu da página em que estamos. */
function marcarAtivo(hashAtual) {
    document.querySelectorAll('.navbar-item').forEach(item => {
        item.classList.toggle('ativo', item.dataset.rota === hashAtual);
    });
}

export { navbar, marcarAtivo };
