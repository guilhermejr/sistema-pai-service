# pai-service

Microserviço dos medicamentos do pai da Camila: posologia, estoque estimado, até quando comprar, compras e as receitas dos controlados. Atende a aba **Pai** do frontend. Independente do remedios-service.

| | |
|---|---|
| Porta | `9016` |
| Context path | `/pai-service` |
| Perfil | `ROLE_PAI` (compartilhado: a Camila e o Guilherme veem os mesmos dados) |

## Endpoints

| Método | Caminho | O que faz |
|---|---|---|
| `GET` | `/painel` | Tudo da aba: estoque de hoje, quando acaba, até quando comprar, receitas, compras. |
| `POST` / `PUT` / `DELETE` | `/medicamentos[/{id}]` | Um medicamento (na inclusão, o estoque inicial). |
| `PUT` | `/medicamentos/{id}/estoque` | Conferência do estoque. |
| `POST` / `DELETE` | `/medicamentos/{id}/compras[/{compraId}]` | Uma compra (controlado exige receita válida). |
| `POST` / `PUT` / `DELETE` | `/medicamentos/{id}/receitas[/{receitaId}]` | Uma receita (uma por compra). |

## Rodando

```bash
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
./mvnw clean package
VAULT_TOKEN=<token> java -jar target/pai-service-*.jar --spring.profiles.active=dev
```
