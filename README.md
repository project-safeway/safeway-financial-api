# 🏦 SafeWay - Microserviço Financeiro

Microserviço responsável pelo gerenciamento financeiro do sistema SafeWay, incluindo controle de mensalidades de alunos e pagamentos de funcionários.

[![Java](https://img.shields.io/badge/Java-21-orange.svg)](https://openjdk.java.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.5-brightgreen.svg)](https://spring.io/projects/spring-boot)

---

## 📋 Sobre o Projeto

O **SafeWay Financeiro** é um microserviço desenvolvido com **Clean Architecture** para gerenciar operações financeiras de vans escolares, separado do sistema principal para garantir:

- ✅ **Escalabilidade independente** - Escala apenas o que precisa
- ✅ **Manutenibilidade** - Mudanças isoladas não afetam outros serviços
- ✅ **Responsabilidade única** - Foco exclusivo em operações financeiras
- ✅ **Testabilidade** - Lógica de negócio isolada e testável

### **Funcionalidades Principais**

- 📊 Controle de mensalidades de alunos
- 💰 Registro de pagamentos de funcionários
- 🔍 Busca avançada com filtros combinados (AND)
- 📄 Paginação para grandes volumes de dados
- ⏰ Jobs agendados para geração automática de mensalidades

---

## 🏗 Arquitetura

Este projeto segue os princípios da **Clean Architecture**, garantindo independência de frameworks e facilitando a manutenção.

```
┌─────────────────────────────────────────────────────────────┐
│                    PRESENTATION LAYER                       │
│  (Controllers, DTOs REST, Exception Handlers)               │
└───────────────────────┬─────────────────────────────────────┘
                        │ depende de
                        ↓
┌─────────────────────────────────────────────────────────────┐
│                   APPLICATION LAYER                         │
│  (Use Cases, DTOs internos, Output Ports)                   │
└───────────────────────┬─────────────────────────────────────┘
                        │ depende de
                        ↓
┌─────────────────────────────────────────────────────────────┐
│                     DOMAIN LAYER                            │
│  (Entities, Repository Interfaces)           │
└─────────────────────────────────────────────────────────────┘
                        ↑
                        │ implementa
                        │
┌─────────────────────────────────────────────────────────────┐
│                 INFRASTRUCTURE LAYER                        │
│  (JPA, Feign Clients, Mappers, Schedulers)                  │
└─────────────────────────────────────────────────────────────┘
```  

### **Camadas**

| Camada | Responsabilidade | Dependências |
|--------|------------------|--------------|
| **Domain** | Lógica de negócio pura | Nenhuma (Java puro) |
| **Application** | Casos de uso (orquestração) | Domain |
| **Infrastructure** | Detalhes técnicos (DB, HTTP, etc) | Domain, Application |
| **Presentation** | Interface REST | Application |

---

## 🛠️ Tecnologias Utilizadas

- **Java 21** - Linguagem principal
- **Spring Boot 3.5.5** - Framework base (Web, Security/OAuth2 Resource Server, Validation, Actuator)
- **Spring Data JPA + Flyway** - Persistência e migrations versionadas (`MySQL` / `H2` em testes)
- **Spring Cloud OpenFeign** - Comunicação síncrona com a `safeway-core-api` (com timeouts e cache TTL de usuário ativo)
- **Spring AMQP (RabbitMQ)** - Consumo de eventos de alunos com DLQs dedicadas
- **ShedLock (JDBC)** - Lock distribuído para jobs agendados em múltiplas réplicas
- **BigDecimal (`DECIMAL(10, 2)`)** - Precisão decimal exata para valores monetários
- **Lombok + Checkstyle + Maven** - Qualidade e build

---

## 📁 Estrutura de Diretórios

```
src/main/java/com/safeway/financial/
│
├── domain/                              # Núcleo do negócio
│   ├── entities/                        # Entidades de domínio (UUID + BigDecimal)
│   ├── enums/
│   ├── exceptions/                      # OperationNotAllowedException, *NotFoundException...
│   ├── repositories/                    # Interfaces (contratos)
│   └── specifications/                  # Specifications do domínio
│
├── application/                         # Casos de uso
│   ├── usecases/
│   │   ├── mensalidade/
│   │   │   └── impl/
│   │   └── pagamento/
│   │       └── impl/
│   ├── ports/
│   │   ├── input/
│   │   └── output/                      # Interfaces para infra (AlunoGateway, UsuarioGateway)
│   └── dto/
│
├── infrastructure/                      # Implementações técnicas
│   ├── config/                          # SecurityConfig, FeignConfig, SchedulingConfig (ShedLock), CorrelationIdFilter
│   ├── http/
│   │   ├── clients/                     # Feign Clients (AlunoClient, UsuarioClient)
│   │   └── adapters/                    # AlunoGatewayAdapter, UsuarioGatewayAdapter (cache TTL)
│   ├── messaging/                       # RabbitMQConfig (queues + DLQs), AlunoEventListener
│   ├── persistence/
│   │   ├── entities/                    # Entidades JPA
│   │   ├── mappers/
│   │   ├── repositories/
│   │   │   ├── jpa/
│   │   │   └── impl/
│   │   └── specifications/
│   ├── scheduler/                       # MensalidadeScheduler (@SchedulerLock)
│   └── security/                        # AuthenticationAdapter, ServiceTokenProvider
│
└── presentation/                        # Interface REST
    ├── controllers/                     # @Valid / @Validated
    ├── dto/
    │   ├── request/
    │   └── response/
    ├── handler/                         # GlobalExceptionHandler (400/403/404/422/500)
    └── mappers/
```

---

## ⚙️ Configuração

### **Variáveis de Ambiente Principais**

| Variável | Descrição | Padrão |
|----------|-----------|--------|
| `DATABASE_URL` | JDBC URL do MySQL | `jdbc:mysql://localhost:3306/safeway_financial...` |
| `DB_USERNAME` / `DB_PASSWORD` | Credenciais do banco | `root` / `root` |
| `SAFEWAY_CORE_URL` | URL da `safeway-core-api` | `http://localhost:8080` |
| `SAFEWAY_CORE_USUARIO_CACHE_TTL_SECONDS` | TTL do cache de usuário ativo (segundos) | `60` |
| `SAFEWAY_CORS_ALLOWED_ORIGINS` | Origens permitidas no CORS (vírgula) | `http://localhost:5173,...` |
| `JWT_PUBLIC_KEY` / `JWT_PRIVATE_KEY` | Par de chaves RSA (fail-fast se ausente; efêmera apenas em testes com `jwt.allow-ephemeral-keys=true`) | `classpath:keys/pub.key` / `pri.key` |
| `RABBITMQ_HOST` / `RABBITMQ_PORT` | Host e porta do RabbitMQ | `localhost` / `5672` |
| `SPRING_H2_CONSOLE_ENABLED` / `SAFEWAY_DOCS_PUBLIC` | Liberação explícita de H2/Swagger (desativados por padrão) | `false` |

### **Healthcheck**

- `GET /actuator/health` (público, com liveness/readiness probes e `show-details: never`).

---

## 🔄 Comunicação entre Microserviços

O microserviço financeiro integra-se à **safeway-core-api** via:

- **HTTP/REST (OpenFeign):** `GET /students/feign/{studentId}`, `GET /students/ativos`, `POST /students/lote` e `GET /users/feign/{userId}` (repassando o JWT do usuário ou token S2S no scheduler).
- **RabbitMQ (`aluno.exchange`):** consome `aluno.criado`, `aluno.atualizado` e `aluno.inativado` com Dead Letter Queues dedicadas em `aluno.exchange.dlx`.

---

## 📐 Decisões Arquiteturais

### **Por que Clean Architecture?**

1. **Separação clara** entre regras de domínio, casos de uso, adaptadores de infraestrutura e camada REST
2. **Testabilidade** - Use cases testados com mocks de portas e repositórios
3. **Flexibilidade** - Isolamento de clientes HTTP, mensageria e persistência

### **Por que Gateway Pattern para comunicação?**

```java
// Porta na camada de aplicação (não conhece HTTP/Feign)
public interface AlunoGateway {
    Optional<AlunoData> buscarPorId(UUID id);
}

// Implementação na infraestrutura (usa Feign)
public class AlunoGatewayAdapter implements AlunoGateway {
    private final AlunoClient feignClient;
    // ...
}
```

Vantagens:
- ✅ Fácil trocar HTTP por outro transporte sem alterar casos de uso
- ✅ Fácil mockar em testes unitários
- ✅ Isolamento de contratos externos

---

## 🔐 Segurança

- Autenticação via JWT RS256 (compartilhado com `safeway-core-api`), com fail-fast caso as chaves RSA não sejam configuradas
- Isolamento por `usuarioId` autenticado e padronização de acesso negado via `OperationNotAllowedException` (`403`)
- Validação de entrada com Jakarta Validation (`@Valid` / `@Validated`) e tratamento centralizado no `GlobalExceptionHandler` (`400`/`403`/`404`/`422`/`500`)
- Console H2 e Swagger desabilitados/restritos por padrão; CORS configurado via `safeway.cors.allowed-origins`

---

## 🚀 Publicação da imagem no ECR

### 1) Login no ECR

```bash
AWS_REGION=us-east-1
AWS_ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
ECR_REGISTRY="$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com"

aws ecr get-login-password --region "$AWS_REGION" \
  | docker login --username AWS --password-stdin "$ECR_REGISTRY"
```

### 2) Build e push da imagem do Financial API

```bash
TAG=latest
AWS_REGION=us-east-1
AWS_ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
ECR_REGISTRY="$AWS_ACCOUNT_ID.dkr.ecr.$AWS_REGION.amazonaws.com"

docker build -t "$ECR_REGISTRY/safeway-financial:$TAG" .
docker push "$ECR_REGISTRY/safeway-financial:$TAG"
```

### 3) Atualizar rollout na infra

No projeto `safeway-infra`, confirme a imagem em `terraform.tfvars`:

```hcl
financial_api_image = "<account>.dkr.ecr.us-east-1.amazonaws.com/safeway-financial:latest"
```

Depois aplique:

```bash
cd ../safeway-infra
terraform apply
```

---