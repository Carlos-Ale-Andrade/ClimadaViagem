# Clima de Viagem

Aplicativo web (mobile-first) que mostra o clima da cidade para onde você vai viajar.
Você busca a cidade, informa a **data e a hora de chegada** e **quantos dias** vai ficar, e o app mostra:

- o clima **na chegada**;
- o clima **hora a hora** no dia da chegada;
- o clima **dia a dia** durante toda a estadia;
- ao tocar em um dia, a **visão detalhada hora a hora** (gráfico de temperatura e chuva, sensação térmica, vento, umidade e chuva de cada hora), navegando entre os dias da estadia;
- dicas do que levar (guarda-chuva, casaco, protetor solar...);
- uma lista de **viagens salvas**.

Os dados vêm da API gratuita [Open-Meteo](https://open-meteo.com/) (sem chave e **sem dados mockados**).
A previsão é confiável por cerca de 14 dias. Para datas mais distantes o app mostra a **média histórica**
dos mesmos dias nos últimos 5 anos e avisa isso claramente na tela (selo "Média histórica").

## Como rodar (Docker)

Pré-requisito: [Docker](https://www.docker.com/) com Docker Compose.

```bash
git clone https://github.com/Carlos-Ale-Andrade/ClimadaViagem.git
cd ClimadaViagem
docker compose up --build
```

Depois acesse **http://localhost:8080**.

### Abrir no celular

1. Deixe o celular e o computador na **mesma rede Wi-Fi**.
2. Descubra o IP do computador (Windows: `ipconfig`; Linux/Mac: `ip a` ou `ifconfig`), por exemplo `192.168.0.15`.
3. No navegador do celular acesse `http://192.168.0.15:8080`.
   (Se não abrir, libere a porta 8080 no firewall do computador.)

Para usar outra porta: `PORTA=9000 docker compose up --build`.
Para parar: `Ctrl+C` (ou `docker compose down`). Os dados salvos ficam no volume `dados` e permanecem.

## Arquitetura

Front-end e back-end são **independentes** (desacoplados) e se comunicam por uma API REST em JSON.

```
Celular / navegador
        │  http://IP:8080
        ▼
┌──────────────────┐   /api/*   ┌─────────────────────────┐        ┌────────────────┐
│ Nginx (frontend) │──────────► │ Spring Boot (backend)   │ ─────► │ API Open-Meteo │
│ HTML + CSS + JS  │            │ Java 21, porta 8080     │        └────────────────┘
└──────────────────┘            │  └─ SQLite (/data/*.db) │
                                └─────────────────────────┘
```

```
.
├── docker-compose.yml        sobe os dois serviços
├── backend/                  Java + Spring Boot
│   ├── Dockerfile
│   └── src/main/java/br/com/clima/
│       ├── controller/       endpoints REST (cidades, clima, viagens, status)
│       ├── service/          regra de negócio (previsão x média histórica)
│       ├── client/           acesso à API Open-Meteo
│       ├── repository/       acesso ao SQLite (viagens e cache)
│       ├── dto/ model/       objetos trocados com o front e salvos no banco
│       ├── exception/        tratamento de erros em JSON
│       └── util/             códigos do tempo e validação do período
└── frontend/                 HTML, CSS e JavaScript puro (sem framework)
    ├── Dockerfile e nginx.conf
    ├── index.html
    ├── css/                  um arquivo por tela
    └── js/
        ├── main.js           roteador por hash (#buscar, #previsao, #viagens)
        ├── rotas/ navbar/    mapa de rotas e menu inferior
        ├── paginas/          uma tela por arquivo (detalheDia.js = visão hora a hora)
        └── servicos/api.js   único lugar que chama o back-end
```

O front segue o mesmo padrão do projeto Ki-Oferta (SPA em JavaScript puro, rotas por hash,
cada página em um módulo, navbar inferior gerada a partir do mapa de rotas).

### API do back-end

| Método | Rota | O que faz |
|---|---|---|
| GET | `/api/status` | verifica se a API está no ar |
| GET | `/api/cidades?nome=Lisboa` | busca cidades pelo nome |
| GET | `/api/clima?lat=&lon=&fuso=&chegada=AAAA-MM-DD&hora=15&dias=5` | clima da chegada, das horas e dos dias |
| GET | `/api/viagens` | lista viagens salvas |
| POST | `/api/viagens` | salva uma viagem |
| DELETE | `/api/viagens/{id}` | exclui uma viagem |

### Banco de dados (SQLite)

- `viagem`: cidade, coordenadas, fuso, data/hora de chegada e dias.
- `cache_api`: respostas já consultadas da Open-Meteo (previsão 1 h, histórico 30 dias, cidades 7 dias),
  para o app ficar mais rápido e consultar menos a API.

### Regras principais

- Chegada entre hoje e 1 ano à frente; estadia de 1 a 30 dias.
- Dias dentro da janela de previsão (14 dias) → **Previsão** real.
- Dias além → **Média histórica** (média dos mesmos dias nos últimos 5 anos; a chance de chuva é a
  porcentagem desses anos em que choveu).

## Rodar sem Docker (desenvolvimento)

Back-end (Java 21 e Maven):

```bash
cd backend
mvn spring-boot:run          # API em http://localhost:8080
mvn test                     # testes automatizados
```

Front-end: sirva a pasta `frontend/` com qualquer servidor estático e encaminhe `/api` para `localhost:8080`
(é exatamente o que o `nginx.conf` faz no Docker).

## Documentação das mudanças

Veja [COMMITS.md](COMMITS.md): explicação, em português, do que foi feito em cada commit.
