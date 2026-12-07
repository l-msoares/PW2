## Projeto Final PW2 - E-commerce de Vinis

Trabalho final da disciplina de Programação para Web II. 
Back-end de uma loja de discos de vinil, dividido em três microsserviços.

## Serviços

| Serviço | Porta | Porta do banco | Responsabilidade |
|---|---|---|---|
| catalog-service | 9080 | 3309 | Produtos e estoque |
| account-service | 9081 | 3307 | Usuários, autenticação e pedidos |
| payment-service | 9082 | 3308 | Pagamentos |

Cada serviço tem o seu próprio banco. 
O account-service usa REST Client para consultar e atualizar o estoque no catalog-service e 
para solicitar o pagamento ao payment-service.

## Tecnologias

- Java 25 e Quarkus 3.40.1
- REST e REST Client
- Hibernate ORM com Panache
- SmallRye JWT (autenticação e papéis ADMIN e CLIENTE)
- SmallRye Fault Tolerance (Timeout, Retry, Circuit Breaker e Fallback)
- SmallRye Health
- Micrometer com Prometheus
- OpenTelemetry com Jaeger (rastreamento)
- GELF com Graylog (logs)
- Configuração por `application.properties` (MicroProfile Config)

## Pré-requisitos

- JDK 25
- Docker Desktop aberto
- Portas livres: 9080, 9081, 9082, 3307, 3308, 3309, 4317, 9000, 9200, 12201 e 16686


## Como rodar

### 1. Jaeger e Graylog

```bash
cd jaeger
docker compose up -d
cd ../graylog
docker compose up -d
```

No Graylog (http://localhost:9000, usuário `admin`, senha `admin`)

### 2. Serviços

Em três terminais separados, a partir da pasta raiz:

```bash
cd catalog-service
./mvnw quarkus:dev
```

```bash
cd payment-service
./mvnw quarkus:dev
```

```bash
cd account-service
./mvnw quarkus:dev
```

No PowerShell, use `.\mvnw quarkus:dev`. Os bancos MySQL são criados automaticamente pelo Quarkus no Docker.

### 3. Conferir

- http://localhost:9080/q/health
- http://localhost:9081/q/health
- http://localhost:9082/q/health

Os três devem responder `UP`.

## Usuário administrador

Criado na inicialização do account-service:

- E-mail: `admin@vinil.com`
- Senha: `admin123`

Quem se cadastra por `POST /usuarios` recebe sempre o papel CLIENTE.

## Endpoints

Rotas protegidas usam o cabeçalho `Authorization: Bearer <token>`.

### account-service (9081)

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | /auth/login | Público | Login (formulário: `email`, `senha`), retorna o token |
| POST | /usuarios | Público | Cadastra cliente (`nome`, `email`, `senha`) |
| GET | /usuarios | ADMIN | Lista usuários |
| POST | /pedidos | ADMIN, CLIENTE | Cria pedido |
| GET | /pedidos | ADMIN, CLIENTE | Cliente vê os próprios pedidos; admin vê todos |
| GET | /pedidos/{id} | ADMIN, CLIENTE | Consulta um pedido |

Exemplo de pedido:

```json
{
  "metodo": "PIX",
  "itens": [{ "produtoId": 1, "quantidade": 2 }]
}
```

### catalog-service (9080)

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | /produtos | ADMIN | Cadastra produto |
| GET | /produtos | Público | Lista produtos |
| GET | /produtos/{id} | Público | Consulta um produto |
| GET | /produtos/busca?nome= | Público | Busca por título |
| PUT | /produtos/{id} | ADMIN | Edita produto |
| PATCH | /produtos/{id}/estoque | ADMIN | Ajusta estoque (`quantidade` positiva ou negativa) |
| DELETE | /produtos/{id} | ADMIN | Remove produto |

Exemplo de produto:

```json
{
  "titulo": "Abbey Road",
  "artista": "The Beatles",
  "ano": 1969,
  "preco": 150.00,
  "quantidadeEstoque": 10
}
```

### payment-service (9082)

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | /pagamentos | ADMIN, CLIENTE | Processa pagamento (formulário: `pedidoId`, `valor`, `metodo`) |
| GET | /pagamentos/{id} | Público | Consulta um pagamento |
| GET | /pagamentos/pedidos/{pedidoId} | Público | Consulta o pagamento de um pedido |

## Regras de negócio

- Pagamentos até 5000 são aprovados; acima disso, recusados.
- Status do pedido: `PENDENTE`, `PAGO`, `PAGAMENTO_RECUSADO` ou `PAGAMENTO_INDISPONIVEL`.
- O estoque é reservado na criação do pedido e devolvido se o pagamento não for aprovado.
- O estoque não pode ficar negativo.

## Observabilidade

| Recurso | Endereço |
|---|---|
| Health | `/q/health` em cada serviço |
| Métricas | `/q/metrics` em cada serviço |
| Rastreamento | http://localhost:16686 (Jaeger) |
| Logs | http://localhost:9000 (Graylog) |

Métricas próprias do catalog-service: `produtos_consultas_total` e `produtos_buscas_execucoes_total`.

## Observações

- O token expira em 5 minutos.
- As tabelas são recriadas a cada inicialização, então os dados não são mantidos.
- Por ser um projeto acadêmico, as chaves estão no repositório e não é preciso gerar nada.
  - `account-service/privateKey.pem`: assina os tokens
  - `src/main/resources/publicKey.pem` (nos três serviços): valida os tokens

## Testes com Postman

1. Suba os três serviços.
2. Importe o arquivo `PW2-Vinis.postman_collection.json`.
3. Execute as requisições na ordem numérica.
4. Após cada login, copie o token e substitua `COLE_AQUI_O_TOKEN_ADMIN` ou `COLE_AQUI_O_TOKEN_CLIENTE` nas requisições que usam o token.

O token expira em 5 minutos. Se receber 401, faça o login novamente.