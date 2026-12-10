# Reescrita em Java Spring: plano passo a passo

As decisões e os motivos estão em [`java-spring-rewrite-decisions.md`](./java-spring-rewrite-decisions.md). Este documento é a ordem de execução.

## Como vamos trabalhar

- O desenvolvimento é **guiado**: para cada arquivo, a explicação vem primeiro e o código é digitado pelo desenvolvedor, depois revisado.
- **Testes primeiro** (TDD) em regras de negócio, integrações e segurança.
- Cada fase termina com um critério de **pronto**. Só avançamos quando ele é cumprido.
- Commits pequenos e semânticos em inglês.

## Estrutura do monorepo

```
F:\Star Seg\refs\manager
  api/     Spring Boot (Java 25, Maven)
  web/     Angular
  infra/   Terraform
  .github/workflows/
```

---

## Fase 0: Fundação

1. Criar a pasta `F:\Star Seg\refs\manager`, iniciar o git e criar o repositório no GitHub.
2. Gerar o projeto no [Spring Initializr](https://start.spring.io): Maven, Java 25, Spring Boot estável mais alto, Jar, Group `finance`, Artifact `manager`, com Web, Data JPA, PostgreSQL Driver, Validation, Security, Lombok, Flyway e DevTools. Extrair em `api/`.
3. Abrir com `intellij .` dentro de `api/`.
4. Trocar `application.properties` por `application.yml` e criar `application-local.yml` e `application-prod.yml`.
5. Subir um Postgres local com Docker Compose e apontar o perfil `local` para ele.
6. Adicionar Testcontainers e escrever o primeiro teste de contexto.
7. Criar o primeiro workflow do GitHub Actions: `mvn verify` em todo pull request, filtrando a pasta `api/`.

**Pronto quando:** a aplicação sobe no perfil `local`, o teste de contexto passa e o workflow fica verde.

## Fase 1: Banco de dados

1. Criar o projeto no Supabase na região `sa-east-1`.
2. Desenhar as tabelas, usando as migrations antigas só como referência:
   - Contas: `users` (com `role` e estado), `email_verification_tokens`, `password_reset_tokens`, `admin_audit_log`.
   - Finanças: `categories`, `transactions` (com `payment_method`, `credit_card_id`, motivo, estado), `credit_cards`, `fixed_entries`, `financial_periods`, `goals`, `savings_goals`.
   - Pluggy: `pluggy_credentials` (secret criptografado), `pluggy_items`, `pluggy_accounts`.
   - Telegram e IA: `telegram_links`, `conversation_state`, `chat_messages`, `assistant_memory`, `ai_usage`.
   - Notificações: `outbox_messages`, `notification_log`, `notification_preferences`.
   - Onboarding: `onboarding_progress`.
3. Escrever `V1__...sql` (e as seguintes, uma por assunto), com índices, chaves estrangeiras e `on delete cascade` nas tabelas do usuário.
4. Ativar RLS sem políticas em todas as tabelas e criar o usuário de banco dedicado.
5. Mapear as entidades JPA e validar com `ddl-auto=validate`.

**Pronto quando:** o Flyway aplica tudo no Postgres local e no Testcontainers, e o Hibernate valida sem erro.

## Fase 2: Autenticação e administração

1. Cadastro com Turnstile e limite de tentativas.
2. Envio de e-mail (interface `EmailSender`, SES em produção, implementação fake nos testes).
3. Verificação de e-mail e recuperação de senha por token.
4. Login com Argon2 (`DelegatingPasswordEncoder`) e emissão de JWT.
5. Configuração do Spring Security: rotas públicas, autenticadas e `/api/admin/**` só para `ADMIN`.
6. Bootstrap do primeiro administrador pelo e-mail configurado.
7. Endpoints de admin: listar, criar (com convite), editar e excluir usuários, sem campo de senha.
8. Proteções: último admin, auto-exclusão, papel conferido no banco, log de auditoria.
9. LGPD: exportar e excluir a própria conta.

**Testes obrigatórios:** usuário comum recebe 403 em `/api/admin/**`; nenhum endpoint de admin altera senha; não é possível remover o último admin; exclusão apaga só os dados do usuário certo; um usuário nunca lê dados de outro.

**Pronto quando:** todos esses testes passam e o fluxo de cadastro, verificação e login funciona localmente.

## Fase 3: Núcleo financeiro

1. Categorias padrão e personalizadas.
2. Lançamentos manuais com `payment_method` e cartão obrigatório no crédito.
3. Cartões: CRUD e `InvoiceCalculator` (TDD: ciclo que cruza meses, fechamento no dia 31, cartão sem dia de fechamento).
4. Fixos: cadastro, pausa e lançamento automático no vencimento.
5. Períodos financeiros e fechamento.
6. Metas por categoria, meta geral e metas de poupança.
7. Resumos: período atual, últimos 7 dias reais, por categoria, comparação com o período anterior.

**Pronto quando:** todos os endpoints têm testes, e os resumos batem com cenários montados à mão.

## Fase 4: Onboarding (API)

1. Tabela e serviço de progresso, com passos puláveis e retomáveis.
2. Endpoints para ler e avançar o progresso.
3. Checklist do que falta configurar.

**Pronto quando:** dá para começar, pular, voltar e concluir o onboarding pela API.

## Fase 5: Telegram

1. Criar os bots de desenvolvimento e produção no BotFather.
2. Webhook `POST /api/webhooks/telegram` com validação do secret, só enfileirando no SQS (local: fila em memória ou chamada direta).
3. Vínculo da conta por `/start CODIGO`.
4. `MessageChannel` e `TelegramChannel`.
5. `IntentResolver` com a ordem `reply_to` ou botão, comando, classificador, consultor.
6. Comandos da v1, com mensagem de uso quando faltar argumento.
7. Estado de conversa pendente (expiração, `/cancelar`, uma pergunta por vez) e tratamento de `callback_query` para botões.
8. Registrar a lista de comandos com `setMyCommands`.

**Testes obrigatórios:** texto solto nunca preenche pergunta pendente; resposta por `reply_to` preenche a pergunta certa; pendência expirada não é usada.

**Pronto quando:** o bot de desenvolvimento responde a todos os comandos e pergunta o que faltar.

## Fase 6: Inteligência artificial

1. `AiProvider` com o SDK Google GenAI e implementação fake para testes.
2. Classificador de intenção com saída estruturada.
3. Classificador por regras antes da IA para categorias comuns.
4. Categorização de gastos e interpretação do motivo e das respostas de metas.
5. Consultor completo: contexto enriquecido, histórico, memória e ferramentas que chamam os serviços das fases 3 e 4, com confirmação para ações destrutivas.
6. Cota diária por usuário e limite de tokens por resposta.

**Pronto quando:** perguntas como "quais são meus gastos fixos?" e "gastei 80 na farmácia no crédito do Nubank" são entendidas corretamente nos testes e no bot de desenvolvimento.

## Fase 7: Pluggy (opção A)

1. Tela e endpoint para o usuário informar Client ID, Client Secret e `itemId`s, com criptografia do secret.
2. Cliente Pluggy com `RestClient`, autenticando com as credenciais de cada usuário.
3. Sincronização diária: um agendamento dispara uma tarefa por usuário no SQS.
4. Mapeamento, deduplicação por id da Pluggy, tradução de categorias e classificação de transferências próprias e saques.
5. Leitura de `consentExpiresAt` e alerta antes do vencimento.
6. Opcional: webhook só para a conexão do administrador.

**Pronto quando:** a conexão do administrador importa transações sem duplicar e respeita o fluxo de perguntas de motivo.

## Fase 8: Notificações

1. Outbox com chave de idempotência e reenvio com limite de tentativas.
2. Notificações portadas e corrigidas (incluindo o resumo semanal com os últimos 7 dias reais).
3. Notificações novas: categoria perto do teto e estourada, fatura fechando e vencendo, consentimento vencendo, conexão com erro, fixo atrasado, lembrete de pendências.
4. Horário silencioso, agrupamento e preferências por tipo.

**Pronto quando:** cada tipo tem teste de disparo e de não repetição.

## Fase 9: Agendamentos

1. Cada tarefa agendada é um serviço chamável (`SyncPluggyJob`, `FixedEntriesJob`, `WeeklySummaryJob`, etc.).
2. No perfil `local`, `@Scheduled` chama esses serviços.
3. Em produção, o EventBridge Scheduler chama o Lambda com o nome da tarefa.

**Pronto quando:** todas as tarefas rodam localmente e podem ser disparadas manualmente por um endpoint protegido de desenvolvimento.

## Fase 10: Frontend Angular

1. Criar o projeto em `web/` e escolher a biblioteca de UI.
2. Adicionar `springdoc-openapi` na API e gerar o cliente TypeScript a partir dele.
3. Telas de cadastro, verificação de e-mail, login e recuperação de senha (com Turnstile).
4. Assistente de onboarding e tour guiado.
5. Painel, lançamentos, cartões, fixos, metas e configurações (vínculo do Telegram, chaves da Pluggy, preferências, exportar e excluir conta).
6. Área de administração de usuários.

**Pronto quando:** um usuário novo consegue se cadastrar, completar o onboarding e usar todas as telas contra a API local.

## Fase 11: Infraestrutura com Terraform

1. Bootstrap manual ou em projeto separado: bucket do estado e papel OIDC do GitHub Actions.
2. Providers: AWS em `sa-east-1`, AWS com alias em `us-east-1` e Cloudflare.
3. Lambda da API com SnapStart, versão publicada e alias, mais Function URL.
4. SQS e Lambda consumidor.
5. EventBridge Scheduler com fuso `America/Sao_Paulo`.
6. S3 e CloudFront com OAC, fallback para `index.html` e comportamento `/api/*` para o Lambda.
7. Certificado ACM em `us-east-1` e registros DNS no Cloudflare (somente DNS).
8. SES com domínio verificado e pedido de saída do sandbox.
9. Parameter Store para segredos, papéis IAM, retenção de logs e AWS Budgets.

**Pronto quando:** `terraform apply` cria todo o ambiente e o domínio responde com HTTPS.

## Fase 12: CI/CD

1. Testes da API e do Angular em todo pull request.
2. Build do zip do Lambda e do Angular.
3. Flyway contra o Supabase de produção pela conexão direta ou em modo sessão.
4. `terraform plan` no pull request e `apply` no merge para `main`.
5. Deploy do Lambda e do Angular (sincronização do S3 e invalidação do CloudFront).

**Pronto quando:** um merge em `main` publica tudo sem passo manual.

## Fase 13: Cold start

1. Confirmar o SnapStart em `sa-east-1` para `java25`.
2. Medir o tempo da primeira resposta depois de ocioso.
3. Aplicar, nesta ordem, só o que for preciso: inicialização enxuta, mais memória no Lambda, reinicialização de estado depois da restauração do snapshot e ping de aquecimento.

**Pronto quando:** os webhooks do Telegram respondem dentro do prazo mesmo depois de a função ficar ociosa.

## Fase 14: Go-live

1. Registrar o webhook do bot de produção.
2. Criar o primeiro administrador.
3. Testes de fumaça: cadastro, onboarding, lançamento pelo bot, cartão, resumo, admin.
4. Avisar os usuários do app antigo e aposentar o Next.js.

**Pronto quando:** o sistema novo atende os usuários e o app antigo pode ser arquivado.
