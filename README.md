# API Assinaturas

[![CI](https://github.com/leonardoyuan/api-assinaturas/actions/workflows/ci.yml/badge.svg)](https://github.com/leonardoyuan/api-assinaturas/actions/workflows/ci.yml)

API de assinaturas mensais com pagamento pelo **Stripe**, em modo de teste. A assinatura acompanha o que acontece no Stripe, **mesmo quando os avisos dele chegam repetidos ou fora de ordem**.

## O problema

O pagamento acontece em outro sistema. O cliente pode pagar e fechar o navegador antes de voltar para o site, então quem confirma é o Stripe, com um aviso para a API (webhook). Só que esse aviso pode se repetir, chegar fora de ordem ou ser falso. Se a API confiar nele sem cuidado, libera acesso para quem não pagou ou bloqueia quem pagou.

## Como funciona

```mermaid
flowchart LR
    A[Cliente assina] --> B[PENDENTE]
    B -->|pagamento confirmado| C[ATIVA]
    C -->|cobrança do mês recusada| D[ATRASADA]
    D -->|cliente paga| C
    B -->|cancela| E[CANCELADA]
    C -->|cancela| E
    D -->|cancela| E
```

O aviso só diz que algo mudou. **O status de verdade é sempre consultado no Stripe.**

| O que pode dar errado | O que a API faz |
|---|---|
| O mesmo aviso chega duas vezes | O ID do aviso é chave primária no banco e é salvo na mesma transação da mudança. O repetido é ignorado, mesmo se os dois chegarem juntos |
| Os avisos chegam fora de ordem | Não importa: a API consulta como a assinatura está agora, em vez de seguir a ordem de chegada |
| Duas consultas ao Stripe se cruzam | Vale a resposta da consulta mais recente |
| Alguém manda um aviso falso | Sem a assinatura digital do Stripe, é recusado com `400` |
| A API falha no meio do aviso | Nada é salvo e ela responde com erro, para o Stripe mandar de novo |
| O cliente clica duas vezes em pagar | Os dois cliques recebem o mesmo link, e só existe uma cobrança |
| O cliente cancela com o link de pagamento aberto | A página é fechada no Stripe antes, para ninguém pagar por uma assinatura cancelada |

## Funcionando com o Stripe

O cliente paga na página do Stripe. Nenhum dado do cartão passa pela API:

<img src="docs/pagamento.png" alt="Página de pagamento do Stripe em modo de teste, com o plano mensal de R$ 29,90" width="650">

O pagamento aparece no painel do Stripe, e o aviso dele ativa a assinatura:

![Painel do Stripe com o pagamento de R$ 29,90 bem-sucedido](docs/painel.png)

## Como rodar

Precisa do Docker e de uma conta gratuita no Stripe. Nada é cobrado de verdade: a API nem liga com uma chave de produção.

**1.** Crie o `.env` e coloque nele a sua [chave secreta de teste](https://dashboard.stripe.com/test/apikeys) (`sk_test_...`):

```bash
cp .env.example .env
```

**2.** Gere o segredo dos avisos (`whsec_...`) e coloque no `.env` também:

```bash
docker compose run --rm --no-deps stripe-cli listen --print-secret
```

**3.** Suba tudo:

```bash
docker compose --profile stripe up --build
```

Sobem o Postgres, a API e o Stripe CLI, que entrega os avisos do Stripe no seu computador. O Swagger fica em http://localhost:8080/swagger-ui.html.

Para só olhar a API, sem conta no Stripe, use `docker compose up --build`. Tudo funciona, menos o pagamento, que responde `503`.

### Testando um pagamento

1. No Swagger, crie um plano, um cliente e uma assinatura. Ela começa `PENDENTE`.
2. Chame `POST /assinaturas/{id}/pagamento` e abra o link no navegador.
3. Pague com o cartão de teste `4242 4242 4242 4242`, uma validade futura e qualquer CVC.
4. Consulte `GET /assinaturas/{id}`: ela está `ATIVA`.
5. Chame `POST /assinaturas/{id}/cancelamento`: ela fica `CANCELADA` aqui e no Stripe.

## Endpoints

| Método | Rota | Descrição | Respostas |
|---|---|---|---|
| `POST` | `/planos` | Cria um plano mensal | 201, 400 |
| `GET` | `/planos` | Lista os planos, do mais barato ao mais caro | 200 |
| `GET` | `/planos/{id}` | Consulta um plano | 200, 404 |
| `POST` | `/clientes` | Cadastra um cliente | 201, 400, 409 |
| `GET` | `/clientes/{id}` | Consulta um cliente | 200, 404 |
| `POST` | `/assinaturas` | Cria uma assinatura (uma aberta por cliente) | 201, 400, 404, 409 |
| `GET` | `/assinaturas/{id}` | Consulta uma assinatura | 200, 404 |
| `POST` | `/assinaturas/{id}/pagamento` | Gera o link de pagamento | 200, 404, 409, 503 |
| `POST` | `/assinaturas/{id}/cancelamento` | Cancela na hora | 200, 404, 409, 503 |
| `POST` | `/webhooks/stripe` | Recebe os avisos do Stripe | 200, 400, 503 |

## Stack

- **Java 21** e **Spring Boot 4** (Web MVC, Data JPA, Validation)
- **Stripe**, atrás de uma interface: o resto do sistema não sabe qual empresa cobra o cartão
- **PostgreSQL 18** com migrations no **Flyway**
- **JUnit 5**, **Mockito**, **MockMvc** e **Testcontainers** nos testes
- **Docker Compose** e **GitHub Actions**

## Testes

```bash
./mvnw verify
```

São 80 testes, rodados pela esteira a cada pull request. Precisam do Docker, mas não das chaves: o Stripe é simulado, o que permite testar ele caindo e mandando avisos repetidos. Os de integração usam um Postgres real.

Um deles manda **o mesmo aviso 10 vezes ao mesmo tempo** e confere que só um conta. Sem a proteção no banco, ele falha, como deveria.

## Limitações conhecidas

- **Sem login:** qualquer um pode criar, pagar ou cancelar uma assinatura.
- **Cancelamento na hora:** não espera o fim do mês pago nem devolve o dinheiro.
- **Assinatura atrasada:** quem cobra de novo é o Stripe. A API não oferece uma rota para trocar o cartão.
- **Aviso que nunca chega:** se a API ficar fora do ar além do prazo em que o Stripe tenta de novo, a assinatura fica desatualizada. Uma solução seria uma tarefa que confere com o Stripe de tempos em tempos.
