# PetHotel

Plataforma acadêmica que conecta tutores a hotéis, anfitriões e pet sitters, desenvolvida com React e Spring Boot.

## Estado atual

O projeto está na **Etapa 1 — integração do frontend e backend**. A Etapa 0 foi preservada pela tag `etapa-0-ambiente`. Até o momento foram implementados:

- backend Spring Boot com um serviço REST básico;
- frontend React consumindo o serviço do backend;
- mockup responsivo da página de apresentação do PetHotel;
- interface demonstrativa de login, ainda sem autenticação real;
- instruções para execução local.
- serviço frontend responsável pela consulta e validação de `/api/status`;
- tratamento separado para falha de rede, erro HTTP e resposta inválida;
- nova tentativa de conexão e testes automatizados do contrato.

CRUD, autenticação, autorização e regras de reservas pertencem às próximas etapas e ainda não foram implementados.
O formulário de login desta etapa é apenas parte do mockup: ele não envia nem armazena credenciais.

## Tecnologias da Etapa 0

- Java 21;
- Spring Boot;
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

```bash
cd backend
./mvnw spring-boot:run
```

O backend ficará disponível em `http://localhost:8080`. O endpoint criado nesta etapa é:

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

### Frontend

Em outro terminal:

```bash
cd frontend
npm install
npm run dev
```

O frontend ficará disponível em `http://localhost:5173`. Durante o desenvolvimento, o Vite encaminha as chamadas iniciadas por `/api` para o backend local.

## Verificação da integração

Com os dois projetos em execução, a interface apresenta o estado da conexão no rodapé. Quando a integração está funcionando, a mensagem retornada pela API é exibida como **“Backend conectado com sucesso.”**.

## Testes da Etapa 0

### Backend

```bash
cd backend
./mvnw test
```

### Frontend

```bash
cd frontend
npm run test
npm run lint
npm run build
```

## Principais desafios

- manter a integração da Etapa 1 sem antecipar as operações CRUD da Etapa 2;
- distinguir falhas de rede, respostas HTTP sem sucesso e JSON fora do contrato;
- impedir que dados incompletos sejam exibidos como se a aplicação estivesse conectada;
- preservar a interface aprovada enquanto o código de comunicação foi separado do componente React.

## Deploy

A Etapa 0 não possui deploy. A aplicação deve ser executada localmente com as instruções acima.

