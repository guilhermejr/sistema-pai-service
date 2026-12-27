-- Medicamentos do pai da Camila: posologia, estoque, compras e receitas dos controlados.
-- Não é por usuário: quem tem ROLE_PAI (a Camila e o Guilherme) vê e edita os mesmos dados.
-- Datas de criação/atualização em UTC, como nos demais serviços.

create table medicamentos (
    id bigserial primary key,
    nome varchar(100) not null,
    -- "50 mg", "20 mg/ml"...
    concentracao varchar(50),
    -- Em que se conta o estoque e a dose: comprimido, cápsula, gota, ml...
    unidade varchar(20) not null,
    -- Quantas unidades vêm numa caixa (frasco, cartela...).
    unidades_por_embalagem numeric(9,2) not null,
    -- Posologia: "dose" unidades, "vezes" ao dia, a cada "intervalo_dias" dias
    -- (1 = todo dia, 2 = dia sim, dia não, 7 = uma vez por semana).
    dose numeric(9,2) not null,
    vezes integer not null,
    intervalo_dias integer not null default 1,
    horarios varchar(100),
    instrucoes varchar(500),
    -- Controlado: cada compra gasta uma receita.
    controlado boolean not null default false,
    -- Com quantos dias de folga antes de acabar é preciso comprar.
    folga_dias integer not null default 7,
    -- Suspenso: não consome e sai da lista de compras.
    ativo boolean not null default true,
    -- Ponto de partida do estoque: "em estoque_data havia estoque_quantidade". As compras
    -- posteriores somam e o consumo diário desconta a partir daí. estoque_em diz quando o
    -- ponto foi gravado (compras do mesmo dia lançadas depois dele somam); automático é o
    -- ponto que o serviço grava ao mudar a posologia ou suspender, para o consumo antigo
    -- não ser recalculado com a dose nova.
    estoque_quantidade numeric(10,2) not null,
    estoque_data date not null,
    estoque_em timestamp not null,
    estoque_automatico boolean not null default false,
    observacao varchar(500),
    criado timestamp not null,
    atualizado timestamp not null,
    constraint medicamentos_dose_ck check (dose > 0 and vezes > 0 and intervalo_dias > 0 and unidades_por_embalagem > 0),
    constraint medicamentos_estoque_ck check (estoque_quantidade >= 0 and folga_dias >= 0)
);

-- Receita de um medicamento controlado. Uma receita vale uma compra: a farmácia retém.
create table receitas (
    id bigserial primary key,
    medicamento_id bigint not null references medicamentos (id) on delete cascade,
    emissao date not null,
    validade date not null,
    medico varchar(100),
    observacao varchar(500),
    criado timestamp not null,
    atualizado timestamp not null,
    constraint receitas_validade_ck check (validade >= emissao)
);

create index receitas_medicamento_idx on receitas (medicamento_id);

create table compras (
    id bigserial primary key,
    medicamento_id bigint not null references medicamentos (id) on delete cascade,
    data date not null,
    embalagens integer,
    -- Unidades que entraram no estoque.
    quantidade numeric(10,2) not null,
    valor numeric(9,2),
    -- A receita retida nessa compra (só controlados).
    receita_id bigint references receitas (id),
    observacao varchar(500),
    criado timestamp not null,
    atualizado timestamp not null,
    constraint compras_receita_uk unique (receita_id),
    constraint compras_quantidade_ck check (quantidade > 0)
);

create index compras_medicamento_idx on compras (medicamento_id, data);
