# PetHotel

Plataforma acadêmica que conecta tutores a hotéis, creches e pet sitters, desenvolvida com React e Spring Boot.

## Estado atual

O projeto está na **Etapa 5 — Melhorias e segurança avançada**. As entregas anteriores foram preservadas pelas tags `etapa-0-ambiente`, `etapa-1-integracao`, `etapa-2-create-read`, `etapa-3-update-delete` e `etapa-4-seguranca`. Até o momento foram implementados:

- backend Spring Boot integrado ao frontend React por APIs REST;
- persistência com PostgreSQL, JPA/Hibernate e migrações Flyway;
- schema inicial do marketplace com usuários, anfitriões, espécies, animais, anúncios e reservas;
- cadastro público de tutores com validação, normalização do e-mail e senha protegida com BCrypt;
- página responsiva de apresentação do PetHotel;
- formulário React de criação de conta integrado ao backend;
- login único e real para tutores, anfitriões e administração;
- autenticação stateless com JWT assinado por HMAC-SHA256;
- JWT armazenado em cookie `HttpOnly` e `SameSite=Lax`, sem exposição ao JavaScript;
- proteção CSRF no login, cadastro, atualização e desativação;
- revogação persistente do JWT no logout e na desativação da conta;
- logout seguro integrado ao frontend;
- autorização por perfil e pela propriedade do cadastro;
- edição do nome e do e-mail somente pelo próprio tutor autenticado;
- desativação lógica da conta do tutor, com encerramento da sessão ativa;
- consulta de espécies restrita a usuários autenticados;
- listagem de usuários restrita à administração;
- respostas JSON padronizadas para acessos não autenticados ou não autorizados;
- provisionamento opcional e idempotente do primeiro administrador por variáveis de ambiente;
- cliente HTTP compartilhado no frontend para centralizar JSON, CSRF e tratamento de erros;
- tratamento separado para falha de rede, erro HTTP e resposta inválida nas integrações;
- testes automatizados no backend e no frontend.

O fluxo funcional de anúncios, animais e reservas permanece para as próximas entregas do MVP.

## Tecnologias

- Java 21;
- Spring Boot;
- Spring Data JPA e Hibernate;
- Spring Security;
- Spring Security OAuth2 Resource Server;
- PostgreSQL;
- Flyway;
- H2 para testes;
- Maven;
- React;
- Vite;
- Node.js e npm.

## Estrutura

```text
.
├── backend/      API REST Spring Boot
└── frontend/     aplicação React
```

## Execução local

### Backend

Crie um banco PostgreSQL chamado `pethotel` e configure as credenciais. Os valores abaixo correspondem à configuração local padrão:

```bash
export DB_URL=jdbc:postgresql://localhost:5432/pethotel
export DB_USERNAME=pethotel
export DB_PASSWORD=pethotel
```

Gere e informe uma chave JWT com pelo menos 32 bytes, codificada em Base64. Ela é obrigatória e não deve ser versionada:

```bash
export PETHOTEL_JWT_SECRET=$(openssl rand -base64 32)
```

Opcionalmente, configure o primeiro administrador sem incluir credenciais no código-fonte:

```bash
export PETHOTEL_ADMIN_NOME=Administrador
export PETHOTEL_ADMIN_EMAIL=admin@example.com
export PETHOTEL_ADMIN_SENHA=uma-senha-segura
```

Em produção com HTTPS, também defina `PETHOTEL_COOKIE_SEGURO=true`. Essa configuração impede o envio do cookie JWT por conexões HTTP.

Em seguida, inicie a aplicação:

```bash
cd backend
./mvnw spring-boot:run
```

O backend ficará disponível em `http://localhost:8080`. O Flyway criará e validará o schema automaticamente na inicialização.

### Frontend

Em outro terminal:

```bash
cd frontend
npm install
npm run dev
```

O frontend ficará disponível em `http://localhost:5173`. Durante o desenvolvimento, o Vite encaminha as chamadas iniciadas por `/api` para o backend local.

## Endpoints implementados

### Status da integração

```text
GET http://localhost:8080/api/status
```

Resposta esperada:

```json
{
  "aplicacao": "PetHotel",
  "status": "online",
  "mensagem": "Backend conectado com sucesso."
}
```

### Cadastro público de tutor

```text
POST http://localhost:8080/api/usuarios
```

Exemplo de requisição:

```json
{
  "nome": "Nome do tutor",
  "email": "tutor@example.com",
  "senha": "senha-segura"
}
```

O perfil não é recebido pelo contrato público: toda conta criada por esse endpoint recebe obrigatoriamente o perfil `TUTOR`. Anfitriões ingressam na plataforma somente após contratação e cadastro realizado pela administração. Por ser uma operação mutável, a requisição deve incluir o token obtido em `GET /api/autenticacao/csrf`.

### Autenticação JWT

```text
GET  http://localhost:8080/api/autenticacao/csrf
POST http://localhost:8080/api/autenticacao/login
GET  http://localhost:8080/api/autenticacao/usuario-atual
POST http://localhost:8080/api/autenticacao/logout
```

O login recebe `email` e `senha` em JSON e exige o cabeçalho CSRF informado pelo primeiro endpoint. Após a autenticação, a API envia um JWT de curta duração em cookie `HttpOnly`, `SameSite=Lax` e `Path=/`. O backend não cria `JSESSIONID`, e o token não é incluído no corpo da resposta nem armazenado no `localStorage`. A resposta contém somente identificador, nome, e-mail e perfil do usuário autenticado; senha e hash nunca são devolvidos.

O JWT também pode ser enviado no cabeçalho `Authorization: Bearer <token>` por clientes que não utilizam navegador. O logout revoga o identificador do token no banco, remove o cookie e invalida o token CSRF. Um token revogado não volta a acessar a API, mesmo antes do vencimento.

As operações de consulta, atualização e desativação disponíveis nesta etapa são:

```text
GET http://localhost:8080/api/usuarios
GET http://localhost:8080/api/usuarios/{id}
PUT http://localhost:8080/api/usuarios/{id}
DELETE http://localhost:8080/api/usuarios/{id}
```

O `GET /api/usuarios` é exclusivo da administração. A consulta por identificador aceita o próprio usuário ou a administração. O `PUT` e o `DELETE` são exclusivos do próprio tutor autenticado e exigem CSRF. O `PUT` aceita somente nome e e-mail. O `DELETE` desativa logicamente o tutor, revoga o JWT atual, remove os cookies de autenticação e retorna `204 No Content`; o registro permanece preservado no banco. As respostas nunca incluem senha ou hash.

### Consulta de espécies

```text
GET http://localhost:8080/api/especies
GET http://localhost:8080/api/especies/{id}
```

Os dois endpoints exigem um JWT válido e não revogado.

Resposta inicial esperada:

```json
[
  { "id": 1, "nome": "Cão" },
  { "id": 2, "nome": "Gato" }
]
```

## Verificação da integração

Com os dois projetos em execução:

- o rodapé apresenta a mensagem **“Backend conectado com sucesso.”**;
- o botão **“Entrar”** abre o login único e apresenta uma mensagem genérica para credenciais inválidas;
- o botão **“Criar conta”** cria exclusivamente um tutor e, em seguida, autentica a nova conta com JWT;
- o cabeçalho identifica o perfil e o nome do usuário autenticado;
- o botão **“Sair”** revoga o JWT no backend antes de limpar a interface;
- o tutor autenticado pode editar nome e e-mail ou desativar a própria conta mediante confirmação;
- chamadas anônimas a dados protegidos recebem `401`, enquanto operações sem permissão recebem `403`.

## Testes

### Backend

```bash
cd backend
./mvnw test
```

O conjunto atual possui 33 testes automatizados.

### Frontend

```bash
cd frontend
npm run test
npm run lint
npm run build
```

O conjunto atual possui 25 testes automatizados, além das verificações de lint e build de produção.

## Principais desafios

- modelar o banco do marketplace sem ampliar o escopo do MVP;
- manter o Flyway como fonte de verdade do schema e o Hibernate apenas como validador;
- garantir que o cadastro público nunca permita a criação de anfitriões;
- demonstrar a operação Read sem publicar dados pessoais de usuários;
- preservar o histórico do tutor por desativação lógica em vez de remoção física;
- limitar a edição aos dados permitidos sem aceitar perfil, senha ou situação pelo contrato público;
- substituir a sessão HTTP por JWT sem expor o token ao JavaScript do navegador;
- conciliar JWT em cookie com proteção CSRF sem liberar CORS global;
- revogar tokens no logout sem depender apenas da remoção do cookie no cliente;
- manter autenticação stateless e, ao mesmo tempo, consultar a situação atual do usuário para rejeitar contas inativas;
- aplicar permissões diferentes para administração, anfitrião e tutor, incluindo a propriedade do cadastro;
- permitir a criação segura do primeiro administrador sem versionar uma senha padrão;
- distinguir falhas de rede, respostas HTTP sem sucesso e respostas fora do contrato.

## Deploy

O projeto ainda não possui deploy. A aplicação deve ser executada localmente com as instruções acima.

