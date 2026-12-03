# O que foi feito em cada commit

Este arquivo explica, em ordem cronológica, cada commit do projeto **Clima de Viagem**:
o **quê** foi feito e **por quê**. Os hashes (códigos curtos) podem ser vistos no GitHub ou com `git log --oneline`.

Resumo da ideia do projeto: front-end (HTML/CSS/JS) e back-end (Java + Spring Boot) separados;
o back-end consulta a API Open-Meteo, guarda viagens e cache em SQLite; tudo roda com Docker.

---

## 1. `34e780d` — Estrutura inicial do repositório

**O que foi feito:** criados o `.gitignore`, um `README.md` básico e a divisão do projeto em duas pastas: `backend/` e `frontend/`.

**Por quê:** a atividade pede front e back **desacoplados**. Separar em pastas desde o início deixa claro que cada parte é independente e pode ser executada e publicada separadamente. O `.gitignore` evita enviar ao GitHub arquivos gerados (pasta `target/`, arquivos `.db`, configurações de IDE).

---

## 2. `70ac0e2` — Back-end: projeto Spring Boot inicial com endpoint de status

**O que foi feito:**
- `pom.xml` do Maven com Spring Boot 3.5, Java 21, `spring-boot-starter-web` (API REST) e `spring-boot-starter-validation`.
- `ClimaApplication.java`: ponto de entrada que sobe o servidor Tomcat na porta 8080.
- `StatusController.java`: endpoint `GET /api/status` que responde `{"status":"ok"}`.
- `application.properties` com nome da aplicação e porta.

**Por quê:** primeiro garantimos que o esqueleto compila e roda antes de colocar regras. O endpoint de status serve para testar rapidamente e, mais tarde, para o Docker saber se a API já está pronta (*healthcheck*).

---

## 3. `7bf096b` — Banco SQLite: tabelas de viagens e cache, com repositórios

**O que foi feito:**
- Dependências `spring-boot-starter-jdbc` e driver `sqlite-jdbc`.
- `schema.sql` cria duas tabelas ao iniciar: **`viagem`** (cidade, latitude/longitude, fuso, data e hora de chegada, dias) e **`cache_api`** (URL consultada, JSON recebido, validade).
- `Viagem.java` (modelo), `ViagemRepository.java` (listar, salvar, excluir) e `CacheRepository.java` (buscar/salvar/limpar cache).
- `application.properties`: caminho do banco configurável pela variável `CLIMA_DB`; uma única conexão (SQLite aceita bem uma escrita por vez).

**Por quê:** o SQLite guarda tudo em **um único arquivo**, sem precisar instalar servidor de banco, o que é ideal para o Docker. Usamos SQL direto com `JdbcTemplate` (em vez de JPA) para o código ficar simples de explicar. Os `?` nas consultas são parâmetros, o que protege contra *SQL Injection*. O cache existe para não repetir consultas iguais à Open-Meteo.

---

## 4. `5562ef5` — Back-end: cliente da API Open-Meteo, busca de cidades e tratamento de erros

**O que foi feito:**
- `OpenMeteoClient.java`: único ponto de contato com a Open-Meteo, com três consultas: *geocoding* (nome → coordenadas), *forecast* (previsão de 14 dias, por dia e por hora) e *archive* (dados históricos). Toda resposta passa pelo cache SQLite antes de ir para a internet. Tem *timeout* para não travar.
- `OpenMeteoProperties.java` + propriedades `clima.openmeteo.*`: endereços da API em configuração.
- `Cidade.java` e `CidadeController.java`: `GET /api/cidades?nome=...`.
- `ApiException.java` e `TratadorDeErros.java`: todo erro vira JSON `{"erro":"mensagem em português"}`.

**Por quê:** não queremos dados mockados, então o clima vem de uma API real e gratuita. Isolar a comunicação em uma classe deixa o resto do sistema independente da API. O tratamento central de erros garante que o front sempre receba mensagens claras (ex.: "serviço de clima fora do ar") em vez de telas de erro técnicas.

---

## 5. `587a3a7` — Back-end: consulta de clima com previsão real e média histórica

**O que foi feito:**
- `ClimaService.java` (regra de negócio principal): para cada dia da estadia, se está dentro dos 14 dias de previsão usa a **previsão real**; se está além, calcula a **média histórica** dos mesmos dias nos últimos 5 anos (temperatura média, chance de chuva = % de anos em que choveu, condição mais frequente). O mesmo vale para o hora a hora do dia da chegada. Gera um **aviso** quando há dias sem previsão e **dicas do que levar**.
- `ClimaController.java`: `GET /api/clima?lat=&lon=&fuso=&chegada=&hora=&dias=`.
- DTOs `ClimaResponse`, `DiaClima`, `HoraClima`: o formato da resposta; cada dia traz `fonte` (`PREVISAO` ou `MEDIA_HISTORICA`).
- `CodigoTempo.java`: converte o código numérico do tempo (padrão WMO) em texto e emoji.
- `PeriodoViagem.java`: validações (chegada entre hoje e 1 ano; estadia de 1 a 30 dias; hora de 0 a 23).

**Por quê:** nenhuma API prevê o tempo com confiança para daqui a 3 meses. Em vez de inventar um valor, o app é honesto: usa previsão quando existe e, quando não existe, mostra a média histórica **dizendo claramente** que não é uma previsão.

---

## 6. `46f6dd5` — Back-end: CRUD de viagens salvas (listar, salvar e excluir)

**O que foi feito:**
- `ViagemController.java`: `GET /api/viagens`, `POST /api/viagens` e `DELETE /api/viagens/{id}` (devolve 404 se não existir).
- `ViagemRequest.java`: dados recebidos no POST, com validação por anotações (`@NotBlank`, `@Min`, `@Max`...).
- Mensagem de erro de validação ajustada para português.

**Por quê:** permite ao usuário guardar as viagens e consultá-las depois. A validação acontece no back-end porque nunca se deve confiar apenas no que o front envia.

---

## 7. `7941533` — Front-end: estrutura base (roteador, navbar, API) e tela de busca

**O que foi feito:**
- `index.html`, `manifest.json` (permite "adicionar à tela inicial" no celular), ícone e CSS base (tema, largura máxima de 440px, mobile-first).
- `main.js`: **roteador por hash** (`#buscar`, `#previsao`, `#viagens`) — o mesmo padrão do projeto Ki-Oferta do grupo.
- `rotas/rotas.js` e `navbar/navbar.js`: menu inferior gerado a partir do mapa de rotas, com ícones em SVG (sem biblioteca externa).
- `servicos/api.js`: único lugar que chama o back-end, com tratamento de erros.
- `util/formatacao.js`: datas, horas, graus e proteção contra HTML injetado (`escapar`).
- `paginas/buscar.js`: busca da cidade com sugestões (esperando 400 ms após digitar), data e hora de chegada e dias de estadia.

**Por quê:** seguimos a estrutura da referência do grupo para manter o mesmo estilo. Usar JavaScript puro, sem framework, deixa o código fácil de explicar. Os parâmetros da busca vão na URL, então a tela de previsão sobrevive a um "recarregar" e o link pode ser compartilhado.

---

## 8. `5c1bc78` — Front-end: tela de previsão (chegada, hora a hora e dia a dia)

**O que foi feito:** `paginas/previsao.js` e `css/previsao.css`, com:
- cartão **"Na chegada"** (ícone, temperatura, condição, chance de chuva);
- faixa de **horas** com rolagem lateral, destacando a hora da chegada;
- lista **dia a dia** da estadia;
- selo **"Previsão"** (verde) ou **"Média histórica"** (amarelo) em cada item e um aviso amarelo quando há dias sem previsão;
- **dicas do que levar** e botão **Salvar esta viagem**;
- mensagens de erro claras e tela de carregamento.

**Por quê:** é a tela principal do app, que responde ao que a atividade pede (clima na chegada, ao longo do dia e nos dias da estadia). Os selos deixam sempre visível o que é previsão real e o que é estimativa.

---

## 9. `fd51d8c` — Front-end: tela de viagens salvas (listar, abrir e excluir)

**O que foi feito:** `paginas/viagens.js` e `css/viagens.css`: lista as viagens salvas, com botão **Ver clima** (reabre a tela de previsão), botão **Excluir** (com confirmação), aviso "já passou" para viagens antigas e tela vazia amigável. Ajuste de estilo nas datas da lista de dias.

**Por quê:** completa o ciclo salvar → consultar depois → excluir, usando o banco SQLite no back-end.

---

## 10. `5ece24c` — Docker: Dockerfiles do back-end e do front-end e docker-compose

**O que foi feito:**
- `backend/Dockerfile` em duas etapas: compila com Maven e depois copia só o `.jar` para uma imagem leve de Java 21. O banco fica em `/data`, em um volume.
- `frontend/Dockerfile` e `nginx.conf`: o Nginx serve o site e **repassa `/api` para o back-end**.
- `docker-compose.yml`: sobe os dois serviços, com *healthcheck* no back-end e volume `dados` para o SQLite. Porta `8080` (configurável por `PORTA`).

**Por quê:** a atividade pede que rode em Docker e abra no celular. Com um único comando (`docker compose up --build`) tudo sobe. Como o navegador fala só com o Nginx, não há problema de CORS.

---

## 11. `4e19b22` — Testes automatizados: período da viagem, serviço de clima e viagens

**O que foi feito:** 15 testes com JUnit 5 (`mvn test`):
- `PeriodoViagemTest`: datas passadas, muito distantes, estadia e hora fora do limite, fuso inválido.
- `ClimaServiceTest`: dias com previsão real, dias com média histórica (e aviso), estadia mista e dica de guarda-chuva. A API externa é simulada **apenas dentro do teste**, com JSON no formato real; o app em si não usa dados falsos.
- `ViagemControllerTest`: teste de integração com SQLite em memória (salvar, listar, excluir, erros 400 e 404).

**Por quê:** comprovam que as regras principais funcionam e protegem contra erros ao alterar o código no futuro.

---

## 12. `268e098` — README com instruções de execução e arquitetura

**O que foi feito:** README completo: o que o app faz, como rodar com `docker compose up --build`, como abrir no celular pelo IP do computador, diagrama da arquitetura, estrutura de pastas, tabela da API, banco de dados e regras principais.

**Por quê:** quem for avaliar ou continuar o projeto precisa conseguir executá-lo e entender a organização rapidamente.

---

## 13. `ba81876` — Documentação: explicação do que foi feito em cada commit (COMMITS.md)

**O que foi feito:** este arquivo, explicando cada commit.

**Por quê:** pedido para facilitar a apresentação e a explicação do trabalho do grupo.

---

## 14. `c8f6eef` — Back-end: horas detalhadas de todos os dias da estadia (sensação, vento e umidade)

**O que foi feito:**
- `OpenMeteoClient`: passou a pedir também sensação térmica, velocidade do vento e umidade, tanto na previsão quanto no histórico.
- `HoraClima`: ganhou os campos `sensacao`, `vento` e `umidade`.
- `ClimaResponse`: novo campo `horasPorDia`, com as 24 horas de **cada** dia da estadia (antes só havia as horas do dia da chegada).
- `ClimaService`: o cálculo da média histórica hora a hora, que valia só para o dia da chegada, foi generalizado para qualquer dia (`Historico.horas(dia)`). Dias com previsão usam as horas reais; os demais usam a média dos últimos 5 anos na mesma hora.
- Testes atualizados para conferir as horas, o vento e a umidade.

**Por quê:** pedido do Carlos para ver a previsão detalhada por horas dentro do app. Para isso o back-end precisa entregar as horas de todos os dias, e não só da chegada. Continua sem dados mockados, tudo vem da Open-Meteo.

---

## 15. `41fc102` — Front-end: visão detalhada hora a hora de cada dia (gráfico e lista)

**O que foi feito:**
- `paginas/detalheDia.js` e `css/detalhe.css`: nova visão para um dia, com resumo do dia, **gráfico em SVG** (linha da temperatura e barras da chance de chuva, marcando a hora da chegada) e **lista das 24 horas** com condição, temperatura, sensação térmica, chance e volume de chuva, vento e umidade. A hora da chegada fica destacada e a lista rola até ela.
- Setas `‹` `›` para passar para o dia anterior ou seguinte da estadia.
- Em dias de média histórica aparece o aviso de que os valores não são previsão.
- `paginas/previsao.js`: os dias da lista agora são clicáveis (e há o link "Ver detalhes hora a hora"). O dia escolhido vai na URL (`&dia=AAAA-MM-DD`), então o botão voltar do celular funciona.

**Por quê:** atende ao pedido de ver a previsão detalhada por horas dentro do aplicativo. O gráfico foi desenhado à mão em SVG para não depender de biblioteca externa.
