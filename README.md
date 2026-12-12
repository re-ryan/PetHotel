# PetHotel

Plataforma acadêmica que conecta tutores a hotéis, creches e pet sitters, desenvolvida com React e Spring Boot.

## Estado atual

O projeto está na **Etapa 3 — Update e Delete**. As entregas anteriores foram preservadas pelas tags `etapa-0-ambiente`, `etapa-1-integracao` e `etapa-2-create-read`. Até o momento foram implementados:

- backend Spring Boot integrado ao frontend React por APIs REST;
- persistência com PostgreSQL, JPA/Hibernate e migrações Flyway;
- schema inicial do marketplace com usuários, prestadores, espécies, animais, anúncios e reservas;
- cadastro público de tutores com validação, normalização do e-mail e senha protegida com BCrypt;
- consulta pública das espécies ativas cadastradas no banco;
- página responsiva de apresentação do PetHotel;
- formulário React de criação de conta integrado ao backend;
- edição do nome e do e-mail do tutor criado;
- desativação lógica da conta do tutor, preservando o registro no banco;
- exibição das espécies atendidas com estados de carregamento, erro e nova tentativa;
- interface demonstrativa de login, ainda sem autenticação real;
- tratamento separado para falha de rede, erro HTTP e resposta inválida nas integrações;
- testes automatizados no backend e no frontend.

Autenticação, autorização e o fluxo funcional de reservas pertencem às próximas etapas e ainda não foram implementados.
O formulário de login desta etapa é apenas parte do mockup: ele não envia nem armazena credenciais.

## Tecnologias

- Java 21;
- Spring Boot;
- Spring Data JPA e Hibernate;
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

O perfil não é recebido pelo contrato público: toda conta criada por esse endpoint recebe obrigatoriamente o perfil `TUTOR`. Prestadores ingressam na plataforma somente após contratação e cadastro realizado pela administração.

As operações de consulta, atualização e desativação disponíveis nesta etapa são:

```text
GET http://localhost:8080/api/usuarios
GET http://localhost:8080/api/usuarios/{id}
PUT http://localhost:8080/api/usuarios/{id}
DELETE http://localhost:8080/api/usuarios/{id}
```

O `PUT` aceita somente nome e e-mail. O `DELETE` desativa logicamente o tutor e retorna `204 No Content`; o registro permanece preservado no banco e deixa de aparecer nas consultas de usuários ativos. As respostas nunca incluem senha ou hash. Os controles de acesso desses endpoints serão adicionados na etapa de segurança da aplicação.

### Consulta de espécies

```text
GET http://localhost:8080/api/especies
GET http://localhost:8080/api/especies/{id}
```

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
- a seção **“Espaços e serviços”** exibe Cão e Gato consultados na API;
- o botão **“Crie sua conta”**, disponível na tela de login, abre o cadastro de tutor.
- depois do cadastro, a mesma tela permite editar nome e e-mail ou desativar a conta mediante confirmação.

## Testes

### Backend

```bash
cd backend
./mvnw test
```

O conjunto atual possui 23 testes automatizados.

### Frontend

```bash
cd frontend
npm run test
npm run lint
npm run build
```

O conjunto atual possui 17 testes automatizados, além das verificações de lint e build de produção.

## Principais desafios

- modelar o banco do marketplace sem ampliar o escopo do MVP;
- manter o Flyway como fonte de verdade do schema e o Hibernate apenas como validador;
- garantir que o cadastro público nunca permita a criação de prestadores;
- demonstrar a operação Read sem publicar dados pessoais de usuários;
- preservar o histórico do tutor por desativação lógica em vez de remoção física;
- limitar a edição aos dados permitidos sem aceitar perfil, senha ou situação pelo contrato público;
- distinguir falhas de rede, respostas HTTP sem sucesso e respostas fora do contrato.

## Deploy

O projeto ainda não possui deploy. A aplicação deve ser executada localmente com as instruções acima.

