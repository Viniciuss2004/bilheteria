# Bilheteria

API de venda de ingressos para eventos, feita com Spring Boot, PostgreSQL e RabbitMQ.

O organizador cadastra eventos e lotes de ingressos. A bilheteria vende ingressos para os participantes, sem nunca vender além da quantidade do lote, mesmo com várias vendas ao mesmo tempo.

**API publicada:** https://bilheteria-api-pxco.onrender.com/swagger-ui.html

> A API roda no plano gratuito do Render, que desliga o servidor quando fica parado. A primeira requisição pode demorar cerca de 1 minuto.

## Funcionalidades

- Cadastro de eventos e lotes (código, quantidade e data de fim das vendas)
- Venda de ingressos com trava pessimista no lote (`SELECT ... FOR UPDATE`), para não vender mais do que existe
- Um ingresso por e-mail em cada lote
- Login com JWT e dois perfis: `ORGANIZADOR` (gerencia tudo) e `BILHETERIA` (só vende)
- Importação de vendas por arquivo CSV, processada em segundo plano por uma fila do RabbitMQ, com erro registrado por linha
- Bloqueio de login depois de 5 senhas erradas em 15 minutos (HTTP 429)
- Erros no padrão `ProblemDetail` (RFC 9457)

## Tecnologias

Java 21, Spring Boot 4, Spring Security (OAuth2 Resource Server com JWT), Spring Data JPA, PostgreSQL 17, Flyway, RabbitMQ, Apache Commons CSV, springdoc-openapi, JUnit 5, Testcontainers, Docker e GitHub Actions.

## Como testar a API publicada

1. Abra o [Swagger](https://bilheteria-api-pxco.onrender.com/swagger-ui.html).
2. Faça login em `POST /api/auth/login` com um dos usuários de demonstração:

   | Perfil | E-mail | Senha |
   |---|---|---|
   | Organizador | `organizador@exemplo.dev` | `Demo@1234` |
   | Bilheteria | `bilheteria@exemplo.dev` | `Demo@1234` |

3. Copie o `token` da resposta, clique em **Authorize** e cole o token.
4. Crie um evento, um lote e venda um ingresso.

## Importação por CSV

O organizador envia um arquivo com separador `;` e este cabeçalho:

```csv
lote;nome;email
ROCK-1;Ana Souza;ana@exemplo.dev
ROCK-1;Bruno Lima;bruno@exemplo.dev
```

```
POST /api/importacoes → salva como PENDENTE → commit → publica o id na fila → responde 202
Fila → PROCESSANDO → uma transação por linha → CONCLUIDA
Falha inesperada → mais 3 tentativas → fila de erros (DLQ) → FALHOU → POST /api/importacoes/{id}/reprocessar
```

- O formato (cabeçalho, aspas, tamanho até 1 MB) é conferido no envio, que já responde 422 ou 413.
- Cada linha vira uma venda numa transação própria. Uma linha com erro (lote inexistente, e-mail inválido, e-mail repetido) não impede as outras.
- Se o processamento cair no meio, a nova tentativa pula as linhas já registradas e não vende de novo.
- `GET /api/importacoes/{id}` mostra o status, os totais e os erros de cada linha.

**Limitação conhecida:** se o RabbitMQ estiver fora do ar no momento do envio, a importação fica `PENDENTE` até alguém pedir o reprocessamento. A solução completa seria o padrão *Transactional Outbox*.

## Como rodar localmente

Precisa de Docker.

```bash
docker compose up --build
```

A API sobe em http://localhost:8080 e o Swagger em http://localhost:8080/swagger-ui.html. O PostgreSQL fica na porta `5433` da sua máquina e o painel do RabbitMQ em http://localhost:15672 (usuário e senha `bilheteria`).

Para rodar só o banco no Docker e a API pela IDE, suba `docker compose up postgres rabbitmq` e rode a classe `BilheteriaApplication` com a variável `JWT_SECRET` definida (pelo menos 32 caracteres).

## Testes

```bash
cd backend
./mvnw verify
```

Os testes de integração usam Testcontainers, então precisam do Docker rodando. Entre eles há um teste com 20 compradores simultâneos disputando um lote de 5 ingressos e testes da importação com RabbitMQ de verdade.

## Próximos passos

- Importação de vendas por arquivo CSV com processamento assíncrono (RabbitMQ)
- Front-end em React com TypeScript
