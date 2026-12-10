# Reescrita em Java Spring: o que muda e por quê

Este documento registra a decisão de reescrever o Finance Manager e todas as escolhas feitas antes de começar. O passo a passo de execução está em [`java-spring-rewrite-plan.md`](./java-spring-rewrite-plan.md).

## 1. Contexto e motivação

O app atual (Next.js + Supabase + Vercel, com Pluggy, Gemini, Telegram e WhatsApp) funciona, mas apresentou problemas que motivaram a reescrita:

- **A IA do bot parece "burra".** A causa principal não é o modelo, é o roteamento das mensagens em `src/modules/open-finance/application/use-cases/route-telegram-message.ts`:
  - Qualquer texto livre que não seja comando nem lançamento é gravado como **motivo da compra pendente mais recente** (`findLatestPendingByUserId`) antes de chegar ao consultor. Perguntas como "quais são meus gastos fixos?" viraram motivo de um saque.
  - O `RecordTransactionReasonUseCase` ainda grava esse texto como "fato" na memória do assistente, poluindo o contexto.
  - O consultor (`advisor-persona-prompt.ts`) recebe só totais do período, histórico de 12 mensagens e no máximo 4 passos de ferramenta.
  - A saída estruturada é feita pedindo JSON em texto e fazendo `JSON.parse`, com fallback silencioso.
- **O resumo semanal está errado.** `send-weekly-goals-summary.ts` usa o mês inteiro (não a semana) e só lançamentos manuais já categorizados.
- **Perguntas de motivo em excesso** (saques próprios, cafés de R$ 3,50) e categorias em inglês vindas da Pluggy.
- **Limites do Meu Pluggy**: atualização automática a cada 24 horas, sem atualização manual, consentimento de 1 ano, até 5 conexões e **uso apenas pessoal**.
- **Uso de uma credencial Pluggy compartilhada** (`PLUGGY_CLIENT_ID`/`PLUGGY_CLIENT_SECRET` únicos) para todos os usuários, o que conflita com os termos do Meu Pluggy.

A reescrita é também uma oportunidade de aprendizado: o desenvolvimento será **guiado código por código**, com o desenvolvedor digitando cada arquivo.

## 2. Antes e depois

| Antes | Depois |
|---|---|
| Next.js full stack | **API Spring Boot** + **frontend Angular** (troca total) |
| Drizzle e migrations da CLI do Supabase | **Flyway** como única fonte de migração |
| Banco com dados existentes | **Banco limpo**, projeto novo no Supabase em São Paulo |
| next-auth | **Spring Security + JWT** no header `Authorization`, hash **Argon2** |
| Telegram + WhatsApp (Baileys) | **Só Telegram** |
| Vercel e crons do `vercel.json` | **AWS Lambdalith** + **EventBridge Scheduler** |
| Frontend na Vercel | **S3 + CloudFront** no mesmo domínio da API |
| Roteador do Telegram por ordem fixa | **Roteador por intenção**, com comandos `/` |
| Débito e crédito sem distinção | Todo gasto tem **método de pagamento** e, no crédito, o **cartão** |
| Uma credencial Pluggy para todos | **Cada usuário traz as próprias chaves** do Meu Pluggy |
| Sem papéis | **`USER` e `ADMIN`** |

## 3. Decisões

### 3.1 Repositório e projeto

- **Monorepo novo** `manager/`, com `api/` (Spring), `web/` (Angular) e `infra/` (Terraform). Um pull request pode mudar API e tela juntos.
- **Java 25 LTS.** O JDK 25 já está instalado, o Lambda tem runtime gerenciado `java25` e o Spring Boot 4 suporta a versão. Java 27 foi descartado por não ser LTS e não ter runtime gerenciado no Lambda.
- **Maven**, **Jar**, **Spring Boot** na versão estável mais alta oferecida pelo Initializr (4.2.x na data da decisão).
- Initializr: Group `finance`, Artifact `manager`, pacote base `finance.manager`.
- Dependências iniciais: Spring Web, Spring Data JPA, PostgreSQL Driver, Validation, Spring Security, Lombok, Flyway Migration, DevTools. Depois: BouncyCastle (Argon2), adaptador do Lambda, `springdoc-openapi`, SDK Google GenAI.
- **Configuração em YAML**: `application.yml`, `application-local.yml`, `application-prod.yml`. Segredos só por variável de ambiente. Nunca misturar `.properties` com `.yml`.
- **`RestClient`** para integrações HTTP (o `RestTemplate` está deprecado no Spring Boot 4.2).
- **Regras de código**: pacotes por módulo (`auth`, `users`, `admin`, `finance`, `periods`, `openfinance`, `ai`, `notifications`, `onboarding`), camadas `controller`, `service`, `repository`, `entity`, `dto`; sem comentários; arquivos de até 100 linhas; injeção por construtor; desenvolvimento orientado a testes (TDD).

### 3.2 Banco de dados

- **Supabase em São Paulo (`sa-east-1`)**, projeto novo, banco limpo, sem migração de dados.
- **RDS descartado**: com Lambda, o RDS exigiria VPC e NAT Gateway (custo maior que o resto do projeto) e RDS Proxy.
- **Flyway** é a única ferramenta de migração. Scripts em `api/src/main/resources/db/migration/V1__...sql`. As migrations antigas (`supabase/migrations/0001` a `0018`) servem só como referência de desenho.
- **Hibernate com `ddl-auto=validate`**: o Hibernate nunca cria nem altera tabelas.
- **Desenvolvimento**: Postgres local em Docker, Flyway rodando ao subir a aplicação. Testes com Testcontainers.
- **Produção**: Flyway roda no pipeline (GitHub Actions), nunca dentro do Lambda, usando a conexão **direta** ou o pooler em **modo sessão**.
- **Aplicação no Lambda**: pooler em **modo transação** (porta 6543), `prepareThreshold=0` no JDBC e pool de 1 a 2 conexões por instância.
- **RLS ligado em todas as tabelas, sem políticas**, para a API REST pública do Supabase não expor dados. O app acessa por JDBC com um **usuário de banco dedicado**.

### 3.3 Autenticação, cadastro e papéis

- **Cadastro aberto**: qualquer pessoa pode criar conta.
- **Verificação de e-mail** obrigatória, **recuperação de senha**, **Cloudflare Turnstile** (CAPTCHA) e **limite de tentativas** por IP e e-mail.
- **Argon2** via `Argon2PasswordEncoder` dentro de um `DelegatingPasswordEncoder`, com parâmetros calibrados para a CPU do Lambda.
- **JWT no header `Authorization`.**
- **Papéis `USER` e `ADMIN`**, guardados na coluna `role` de `users`. O papel nunca é derivado das credenciais da Pluggy.
- **O administrador gerencia contas, não finanças:**
  - Pode listar, criar, editar (nome, e-mail, papel, estado) e excluir usuários.
  - **Nunca mexe em senha**: os DTOs de admin não têm campo de senha. Usuário criado pelo admin recebe um **convite por e-mail** para definir a própria senha.
  - **Não vê dados financeiros** dos usuários.
  - Não pode excluir nem rebaixar o último administrador, nem a si mesmo.
  - Toda ação gera registro em **log de auditoria**.
  - Exclusão é definitiva e em cascata (LGPD).
  - O papel é conferido no banco a cada requisição de admin, para que um rebaixamento tenha efeito imediato.
- **Primeiro administrador** definido por um e-mail configurado.
- **LGPD**: política de privacidade, consentimento, exportação e exclusão da conta e dos dados.
- **Isolamento entre usuários**: toda consulta filtra por `user_id`, com testes que tentam acessar dados de outro usuário.

### 3.4 Pluggy (opção A: cada usuário traz as próprias chaves)

- A documentação do Meu Pluggy diz que ele é "apenas para uso pessoal (até 5 conexões, sem uso comercial)". Para produtos usados por outras pessoas, a Pluggy indica a integração regular e o time comercial.
- **Decisão**: cada usuário cria o próprio Meu Pluggy, conecta os bancos lá e informa no app o **Client ID**, o **Client Secret** e os **`itemId`s**.
- Credenciais guardadas **criptografadas** (KMS ou AES-GCM com chave no Parameter Store), nunca em log, removíveis pelo usuário.
- `PLUGGY_CLIENT_ID`/`PLUGGY_CLIENT_SECRET` do ambiente servem **só para a conexão do administrador**.
- **Sincronização diária por polling** (EventBridge + SQS, uma tarefa por usuário). Webhooks da Pluggy ficam opcionais e só para a conexão do administrador.
- Eventos de webhook úteis, se usados: `item/created`, `item/updated`, `item/error`, `item/deleted`, `transactions/created`, `transactions/updated`, `transactions/deleted` e, opcionalmente, `connector/status_updated`. Eventos de pagamento, PIX, transferência inteligente e biometria não são usados.
- Guardar `consentExpiresAt` e avisar antes do vencimento. Depois de reautorizar, o `itemId` pode mudar.
- **O lançamento manual e o Telegram são o caminho principal.** A conexão bancária é uma etapa opcional e avançada do onboarding.

### 3.5 Telegram

- **Só Telegram.** O WhatsApp (Baileys) foi cancelado.
- **Bot compartilhado**, com vínculo por código único (`/start CODIGO`). Um bot para desenvolvimento e outro para produção.
- Webhook validado pelo header `X-Telegram-Bot-Api-Secret-Token`.
- Interface `MessageChannel` com uma única implementação, `TelegramChannel`, para manter a porta aberta a outros canais.
- **Comandos com `/`** (o `@` conflita com menções do Telegram). Comandos da v1: `/gasto`, `/receita`, `/pendentes`, `/motivo`, `/ignorar`, `/fixos`, `/resumo`, `/metas`, `/conselho`, `/ajuda`, `/cartoes`, `/cartao`, `/fatura`, `/cancelar`.
- **Ordem de decisão** de cada mensagem:
  1. Resposta (`reply_to`) a uma pergunta do bot, ou clique em botão (`callback_query`).
  2. Comando explícito.
  3. Classificador de intenção (Gemini Flash com saída estruturada).
  4. Consultor.
- **A IA sempre pergunta o que faltar e nunca assume.** Estado de conversa pendente explícito, ligado ao `message_id` da pergunta, com expiração de cerca de 30 minutos, `/cancelar`, uma pergunta por vez e botões inline quando a resposta é de um conjunto pequeno. **Texto solto nunca preenche uma pergunta pendente.**
- Só pergunta o motivo de gastos acima de um valor mínimo, e ignora transferências próprias e saques.

### 3.6 Inteligência artificial

- **Gemini** pelo **SDK oficial do Google GenAI para Java**, atrás da interface `AiProvider`. Spring AI descartado por enquanto (API ainda mudando rápido e mais peso no cold start).
- Flash no dia a dia e Pro só em análises longas.
- **Regras antes da IA** (classificador por padrões) para reduzir custo e erro.
- **Saída estruturada com esquema** e validação com Bean Validation. Falha de interpretação vira pergunta ao usuário, nunca sucesso silencioso.
- **Nunca roda dentro do webhook**: o processamento é assíncrono (SQS).
- **Consultor completo com ferramentas na v1**, chamando os mesmos serviços dos comandos. Ações destrutivas exigem confirmação.
- Contexto enriquecido: categorias, fixos, metas, cartões e últimas transações, além dos totais.
- **Cota de IA por usuário** por dia (cadastro aberto).
- **Privacidade**: só o necessário vai para o Google (descrição, valor, banco). Nada de CPF, nome completo ou número de conta.

### 3.7 Cartões e meios de pagamento

- Todo lançamento tem `payment_method` (`DEBIT`, `CREDIT`, `PIX`, `CASH`, `TRANSFER`) e `credit_card_id`, obrigatório quando `CREDIT`.
- Cartão com nome, final, limite, dia de fechamento, dia de vencimento e origem (`MANUAL` ou `PLUGGY`).
- **Fatura aberta** = soma das compras no crédito do ciclo atual. **Uso do limite** = fatura aberta / limite.
- `/cartoes` mostra usado, limite, porcentagem, disponível, fechamento e vencimento. `/cartao` cria, edita e apaga (com confirmação). `/fatura` lista as compras da fatura aberta.
- Cada aviso de compra mostra o método, o cartão e a porcentagem do limite depois da compra.

### 3.8 Notificações

- **Só Telegram na v1.** Push do navegador ficou de fora.
- **Portadas**: importação de lançamentos, pergunta de motivo, revisão de metas, resumo semanal (corrigido), resumo mensal, lembrete de fixos, período fechado e novo período.
- **Novas na v1**: categoria perto do teto e estourada, fatura fechando e vencendo, consentimento do banco vencendo, conexão bancária com erro, fixo atrasado e lembrete de pendências.
- Entrega por **outbox** com chave de idempotência, agrupamento de avisos, horário silencioso e preferências por tipo.

### 3.9 Onboarding

- **Assistente de configuração** com passos puláveis e retomáveis: conta, perfil financeiro, banco (opcional e avançado), cartões, fixos, metas e Telegram.
- Progresso guardado no servidor e checklist no painel para quem pulou etapas.
- **Tour guiado** pela interface depois do setup.

### 3.10 Infraestrutura e entrega

- **AWS Lambdalith** em `sa-east-1`: a API inteira em uma função Lambda.
- **Cold start**: SnapStart (a AWS anuncia suporte ao Java 25), webhooks leves que só enfileiram no SQS, inicialização enxuta, memória de 1024 MB ou mais e, se preciso, ping de aquecimento.
- **SQS** para trabalho assíncrono e **EventBridge Scheduler** com fuso `America/Sao_Paulo` para tarefas agendadas.
- **Frontend Angular em S3 + CloudFront**, no mesmo domínio da API, com `/api/*` roteado para o Lambda. Sem CORS.
- **DNS no Cloudflare** (registrador atual). Registros apontando para o CloudFront em modo somente DNS. Certificado ACM em `us-east-1`, validado por CNAME no Cloudflare.
- **E-mail** pelo Amazon SES (verificação, convites, recuperação de senha).
- **Segredos** no Parameter Store, **alerta de custo** no AWS Budgets (obrigatório), logs com retenção definida.
- **Infraestrutura como código com Terraform**, na pasta `infra/`, com estado em S3.
- **CI/CD com GitHub Actions**, autenticando na AWS por OIDC: testes, build, Flyway, `terraform plan`/`apply`, deploy do Lambda e do Angular.
- O código fica **sem estado em memória**, para rodar também como Spring Boot comum.

## 4. Descartado e por quê

| Opção | Motivo |
|---|---|
| WhatsApp com Baileys | API não oficial, risco de banimento, exige processo sempre ligado e volume persistente |
| VPS (Hostinger KVM 1) | Fica como plano B. A escolha foi Lambdalith |
| Notebook como servidor | Substituído pela AWS |
| Manter Next.js | Troca total para Angular |
| GHCR | O Lambda usa zip. Imagem de container no Lambda exigiria ECR |
| Java 21 e Java 27 | 25 é a LTS atual com runtime no Lambda. 27 não é LTS |
| RDS | VPC, NAT Gateway e RDS Proxy encarecem e complicam |
| Route 53 | O DNS fica no Cloudflare |
| Spring AI | O SDK do Google é mais simples e leve para a necessidade atual |
| Push do navegador | O Telegram cobre a v1 |
| Prefixo `@` nos comandos | Conflita com menções do Telegram |
| Credencial Pluggy compartilhada | Conflita com os termos do Meu Pluggy |

## 5. Verificações pendentes

- Confirmar no console que o SnapStart está disponível em `sa-east-1` para o runtime `java25`.
- Os termos da Pluggy para a opção A são uma zona cinza aceita conscientemente.
- Confirmar o provider do Cloudflare no Terraform Registry.
- Escolher a biblioteca de UI do Angular e a do tour guiado (Shepherd.js ou driver.js) quando o frontend começar.

## 6. Fontes

- [Meu Pluggy: uso pessoal](https://docs.pluggy.ai/pt/docs/guides/meu-pluggy-personal-use)
- [Webhooks da Pluggy](https://docs.pluggy.ai/en/reference/webhooks)
- [AWS Lambda adiciona suporte ao Java 25](https://aws.amazon.com/about-aws/whats-new/2025/11/aws-lambda-java-25)
- [Lambda SnapStart](https://docs.aws.amazon.com/lambda/latest/dg/snapstart.html)
- [Requisitos do Spring Boot 4.2](https://docs.spring.io/spring-boot/4.2/system-requirements.html)
- [Regiões do Supabase](https://supabase.com/docs/guides/platform/regions)
