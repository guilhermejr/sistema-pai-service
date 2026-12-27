-- As receitas do pai não têm validade: valem até serem usadas numa compra. A constraint
-- receitas_validade_ck sai junto com a coluna.
alter table receitas drop column validade;
