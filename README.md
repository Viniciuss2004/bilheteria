# Bilheteria

Sistema de venda de ingressos para eventos: API em Spring Boot com PostgreSQL e RabbitMQ, e telas em React com TypeScript.

O organizador cadastra eventos e lotes de ingressos. A bilheteria vende ingressos para os participantes, sem nunca vender além da quantidade do lote, mesmo com várias vendas ao mesmo tempo.

**Site:** https://bilheteria-api-pxco.onrender.com · **API (Swagger):** https://bilheteria-api-pxco.onrender.com/swagger-ui.html

> O site roda no plano gratuito do Render, que desliga o servidor quando fica parado. A primeira requisição pode demorar cerca de 1 minuto.

## Funcionalidades

- Cadastro de eventos e lotes (código, quantidade e data de fim das vendas)
- Venda de ingressos com trava pessimista no lote (`SELECT ... FOR UPDATE`), para não vender mais do que existe
- Um ingresso por e-mail em cada lote
- Login com JWT e dois perfis: `ORGANIZADOR` (gerencia tudo) e `BILHETERIA` (só vende)
- Importação de vendas por arquivo CSV, processada em segundo plano por uma fila do RabbitMQ, com erro registrado por linha
- Bloqueio de login depois de 5 senhas erradas em 15 minutos (HTTP 429)
- Erros no padrão `ProblemDetail` (RFC 9457)
- Telas de eventos, login e importação, responsivas, com o status da importação atualizando sozinho

## Tecnologias

Java 21, Spring Boot 4, Spring Security (OAuth2 Resource Server com JWT), Spring Data JPA, PostgreSQL 17, Flyway, RabbitMQ, Apache Commons CSV, springdoc-openapi, JUnit 5, Testcontainers, Docker e GitHub Actions.

No front-end: React 19, TypeScript, Vite, React Router, Vitest e Testing Library.

## Como testar

Abra o [site](https://bilheteria-api-pxco.onrender.com) e entre com um dos usuários de demonstração. A tela de login tem um botão que preenche cada um:

   | Perfil | E-mail | Senha |
   |---|---|---|
   | Organizador | `organizador@exemplo.dev` | `Demo@1234` |
   | Bilheteria | `bilheteria@exemplo.dev` | `Demo@1234` |

Como organizador, crie um evento e um lote, venda um ingresso e importe um CSV (a tela de importação tem um arquivo de exemplo).

Para usar a API direto, abra o [Swagger](https://bilheteria-api-pxco.onrender.com/swagger-ui.html), faça login em `POST /api/auth/login`, copie o `token` da resposta, clique em **Authorize** e cole o token.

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

O site e a API sobem em http://localhost:8080 e o Swagger em http://localhost:8080/swagger-ui.html. O PostgreSQL fica na porta `5433` da sua máquina e o painel do RabbitMQ em http://localhost:15672 (usuário e senha `bilheteria`).

Para rodar só o banco no Docker e a API pela IDE, suba `docker compose up postgres rabbitmq` e rode a classe `BilheteriaApplication` com a variável `JWT_SECRET` definida (pelo menos 32 caracteres).

Para mexer nas telas com recarga automática, rode a API e, em outro terminal:

```bash
cd frontend
npm install
npm run dev
```

O Vite abre em http://localhost:5173 e repassa as chamadas de `/api` para a API na porta 8080.

## Como o front-end é publicado

O `Dockerfile` da raiz tem três estágios: o Node gera os arquivos do React, o Maven coloca esses arquivos dentro do jar e a imagem final leva só o JRE e o jar. A API serve as telas na mesma origem, então é um serviço só para publicar e não precisa de CORS. As rotas do React (`/login`, `/importacao`) devolvem o `index.html`, para o F5 funcionar.

Esconder botões por perfil é só conforto: quem garante a permissão é a API.

## Testes

```bash
cd backend
./mvnw verify
```

```bash
cd frontend
npm test
```

Os testes de integração usam Testcontainers, então precisam do Docker rodando. Entre eles há um teste com 20 compradores simultâneos disputando um lote de 5 ingressos e testes da importação com RabbitMQ de verdade. No front-end, os testes cobrem a leitura dos erros da API, o que cada perfil vê e a consulta do status a cada 2 segundos.

## Próximos passos

- Validar as datas no fuso de São Paulo: hoje o `@Future` usa o relógio do servidor, que no container está em UTC
- *Transactional Outbox* para a importação não depender do RabbitMQ no momento do envio
