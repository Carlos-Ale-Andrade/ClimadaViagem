-- Viagens salvas pelo usuário (cidade de destino + período da estadia)
CREATE TABLE IF NOT EXISTS viagem (
    id            INTEGER PRIMARY KEY AUTOINCREMENT,
    cidade        TEXT    NOT NULL,
    regiao        TEXT,
    pais          TEXT,
    latitude      REAL    NOT NULL,
    longitude     REAL    NOT NULL,
    fuso_horario  TEXT,
    data_chegada  TEXT    NOT NULL,   -- formato AAAA-MM-DD
    hora_chegada  INTEGER NOT NULL DEFAULT 12,
    dias          INTEGER NOT NULL,
    criado_em     TEXT    NOT NULL
);

-- Cache das respostas da API Open-Meteo.
-- A chave é a URL consultada; o valor é o JSON recebido.
-- Evita repetir a mesma consulta e deixa o app mais rápido.
CREATE TABLE IF NOT EXISTS cache_api (
    chave      TEXT PRIMARY KEY,
    json       TEXT    NOT NULL,
    expira_em  INTEGER NOT NULL      -- instante (epoch em segundos) em que o cache vence
);
