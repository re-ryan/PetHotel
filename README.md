# PetHotel

Plataforma acadêmica que conecta tutores a hotéis, creches e pet sitters, desenvolvida com React e Spring Boot.

## Estado atual

O projeto concluiu a **Etapa 6 — Implantação, containers e deploy do frontend** e a **Etapa 6.5 — melhorias do MVP comercial**. As entregas foram preservadas pelas tags `etapa-0-ambiente`, `etapa-1-integracao`, `etapa-2-create-read`, `etapa-3-update-delete`, `etapa-4-seguranca`, `etapa-5-melhorias-jwt`, `etapa-6-deploy` e `etapa-6.5-melhorias-mvp`. Foram implementados:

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
- recuperação de senha por link temporário e de uso único, com entrega por SMTP configurável;
- tokens de recuperação armazenados somente como hash e invalidação dos JWTs anteriores após a troca;
- autorização por perfil e pela propriedade do cadastro;
- edição do nome e do e-mail somente pelo próprio tutor autenticado;
- desativação lógica da conta do tutor, com encerramento da sessão ativa;
- consulta de espécies restrita a usuários autenticados;
- listagem de usuários restrita à administração;
- respostas JSON padronizadas para acessos não autenticados ou não autorizados;
- provisionamento opcional e idempotente do primeiro administrador por variáveis de ambiente;
- cadastro, consulta, edição, ativação e inativação de anfitriões exclusivamente pela administração;
- invalidação de JWTs anteriores quando uma conta de anfitrião é ativada ou inativada;
- cadastro, consulta, edição, inativação e reativação dos animais pelo próprio tutor;
- isolamento dos animais por propriedade, derivando o tutor do JWT sem aceitar seu identificador no corpo da requisição;
- cadastro, consulta, edição, ativação e controle de disponibilidade dos anúncios pelo próprio anfitrião;
- associação dos anúncios a espécies ativas, com valor da diária por animal e isolamento pelo anfitrião derivado do JWT;
- inclusão e remoção de até cinco fotografias por anúncio, exclusivamente pelo anfitrião proprietário;
- limite de 1 MB por fotografia, aceitando somente JPEG e PNG efetivamente decodificáveis;
- normalização das fotografias no servidor, com redimensionamento, remoção de metadados e persistência protegida no PostgreSQL;
- catálogo autenticado para tutores, exibindo somente anúncios ativos de contas e anfitriões ativos;
- solicitação de reservas pelo tutor, selecionando período e seus animais ativos;
- validação transacional de espécies aceitas, disponibilidade do anúncio, sobreposição dos animais e capacidade por período;
- cálculo da reserva por diária e por animal, com congelamento do valor aplicado no momento da solicitação;
- consulta isolada das próprias reservas pelo tutor, sem exposição das reservas de outras contas;
- confirmação e cancelamento de solicitações pelo anfitrião proprietário;
- cancelamento de reservas pendentes ou confirmadas pelo tutor proprietário;
- check-in e check-out pelo anfitrião, preservando os horários e o histórico da reserva;
- tela de reservas recebidas com ações restritas ao estado atual da hospedagem;
- área interna única e responsiva, com navegação específica para tutor, anfitrião e administração;
- cliente HTTP compartilhado no frontend para centralizar JSON, CSRF e tratamento de erros;
- tratamento separado para falha de rede, erro HTTP e resposta inválida nas integrações;
- testes automatizados no backend e no frontend;
- imagens Docker separadas para frontend e backend, executadas sem privilégios de superusuário;
- ambiente Docker Compose com React/Nginx, Spring Boot e PostgreSQL;
- proxy reverso do Nginx para manter frontend e API na mesma origem;
- volume persistente para os dados do PostgreSQL e healthchecks dos três serviços;
- deploy em AWS Lightsail com Ubuntu 24.04;
- proxy público Caddy com redirecionamento para HTTPS, certificado TLS automático e HSTS.

As solicitações são criadas como `PENDENTE` e percorrem o ciclo `CONFIRMADA` → `EM_ANDAMENTO` → `FINALIZADA`. Antes do check-in, tutor ou anfitrião podem encerrar a solicitação como `CANCELADA`.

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
- Node.js e npm;
- Docker e Docker Compose;
- Nginx;
- Caddy;
- AWS Lightsail.

## Estrutura

```text
.
├── backend/       API REST Spring Boot e sua imagem Docker
├── frontend/      aplicação React, Nginx e sua imagem Docker
├── compose.yaml   orquestração local dos três serviços
├── compose.prod.yaml  proxy HTTPS adicional do ambiente público
├── Caddyfile      proxy reverso, TLS automático e HSTS
└── .env.example   exemplo das variáveis necessárias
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

A recuperação de senha exige um servidor SMTP. Configure `PETHOTEL_FRONTEND_URL`, `PETHOTEL_EMAIL_REMETENTE`, `PETHOTEL_SMTP_HOST`, `PETHOTEL_SMTP_PORT`, usuário, senha e as opções de autenticação/TLS; depois defina `PETHOTEL_RECUPERACAO_EMAIL_HABILITADO=true`. Enquanto o envio estiver desabilitado, a API mantém a resposta pública genérica, mas não cria um token sem possibilidade de entrega.

As regras de datas e os horários operacionais usam o fuso da JVM. No ambiente Docker, `PETHOTEL_TIME_ZONE` define esse fuso e assume `America/Sao_Paulo` por padrão; ajuste a variável caso a operação ocorra em outra região.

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

### Ambiente completo com Docker Compose

O ambiente containerizado não exige Node.js, Java ou PostgreSQL instalados na máquina anfitriã. Copie o exemplo de configuração e substitua todas as credenciais antes de iniciar:

```bash
cp .env.example .env
```

Gere uma chave JWT Base64 com pelo menos 32 bytes e use o resultado em `PETHOTEL_JWT_SECRET` dentro do arquivo `.env`:

```bash
openssl rand -base64 32
```

O arquivo `.env` é local e não deve ser versionado. Com as variáveis configuradas, construa e inicie os serviços:

```bash
docker compose up -d --build
docker compose ps
```

Por padrão, a aplicação completa ficará disponível em `http://localhost:8088`. Somente o Nginx publica uma porta no host; backend e PostgreSQL permanecem acessíveis apenas pela rede interna do Compose. As chamadas iniciadas por `/api` são encaminhadas pelo Nginx ao backend.

Para acompanhar a inicialização:

```bash
docker compose logs -f
```

Para encerrar os containers preservando o banco:

```bash
docker compose down
```

O volume `pethotel_dados_postgres` mantém os dados entre recriações dos containers. O comando `docker compose down -v` também remove esse volume e, portanto, apaga o banco containerizado.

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
POST http://localhost:8080/api/autenticacao/recuperacao-senha/solicitacoes
POST http://localhost:8080/api/autenticacao/recuperacao-senha/redefinicoes
```

O login recebe `email` e `senha` em JSON e exige o cabeçalho CSRF informado pelo primeiro endpoint. Após a autenticação, a API envia um JWT de curta duração em cookie `HttpOnly`, `SameSite=Lax` e `Path=/`. O backend não cria `JSESSIONID`, e o token não é incluído no corpo da resposta nem armazenado no `localStorage`. A resposta contém somente identificador, nome, e-mail e perfil do usuário autenticado; senha e hash nunca são devolvidos.

O JWT também pode ser enviado no cabeçalho `Authorization: Bearer <token>` por clientes que não utilizam navegador. O logout revoga o identificador do token no banco, remove o cookie e invalida o token CSRF. Um token revogado não volta a acessar a API, mesmo antes do vencimento.

A solicitação de recuperação exige CSRF e sempre retorna `202 Accepted`, exista ou não uma conta ativa para o e-mail informado. Quando o SMTP está habilitado, o link contém no fragmento da URL um token aleatório válido por 30 minutos; somente o hash SHA-256 é persistido. A redefinição aceita o token uma única vez, grava a nova senha com BCrypt e invalida todos os JWTs emitidos anteriormente para a conta.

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

### Administração de anfitriões

```text
GET  http://localhost:8080/api/anfitrioes
GET  http://localhost:8080/api/anfitrioes/{id}
POST http://localhost:8080/api/anfitrioes
PUT  http://localhost:8080/api/anfitrioes/{id}
PUT  http://localhost:8080/api/anfitrioes/{id}/ativacao
```

Todos os endpoints exigem autenticação com perfil `ADMIN`; as operações mutáveis também exigem CSRF. O cadastro cria, na mesma transação, a conta com perfil `ANFITRIAO` e os dados comerciais do anfitrião. A ativação ou inativação mantém conta e anfitrião sincronizados e invalida definitivamente os JWTs emitidos antes da alteração. A senha inicial é armazenada somente como hash BCrypt e nunca é devolvida pela API.

Depois do login administrativo, o botão de perfil abre a tela para listar, cadastrar, editar, ativar e inativar anfitriões contratados. O cadastro público continua criando exclusivamente tutores.

### Animais do tutor

```text
GET  http://localhost:8080/api/animais
GET  http://localhost:8080/api/animais/{id}
POST http://localhost:8080/api/animais
PUT  http://localhost:8080/api/animais/{id}
PUT  http://localhost:8080/api/animais/{id}/ativacao
```

Todos os endpoints exigem autenticação com perfil `TUTOR`; as operações mutáveis também exigem CSRF. A API obtém o identificador do tutor pelo JWT e não aceita `idTutor` no corpo. Listagem, consulta, edição e alteração de situação filtram simultaneamente pelo animal e pelo tutor autenticado, evitando acesso aos animais de outra conta. O cadastro exige nome e uma espécie ativa; data de nascimento, peso, raça, restrições, necessidades, medicamentos, instruções e observações são opcionais e validados.

Depois do login, o botão **“Meus animais”** abre a tela de manutenção. A inativação é lógica: o registro permanece no histórico e pode ser reativado para reservas futuras.

### Anúncios do anfitrião

```text
GET  http://localhost:8080/api/anuncios
GET  http://localhost:8080/api/anuncios/{id}
POST http://localhost:8080/api/anuncios
PUT  http://localhost:8080/api/anuncios/{id}
PUT  http://localhost:8080/api/anuncios/{id}/disponibilidade
PUT  http://localhost:8080/api/anuncios/{id}/ativacao
POST   http://localhost:8080/api/anuncios/{id}/fotos
GET    http://localhost:8080/api/anuncios/{id}/fotos/{idFoto}/conteudo
DELETE http://localhost:8080/api/anuncios/{id}/fotos/{idFoto}
```

Todos os endpoints exigem autenticação com perfil `ANFITRIAO`; as operações mutáveis também exigem CSRF. A API deriva o anfitrião do JWT e não recebe `idAnfitriao` no corpo. Listagem, consulta e alterações combinam o identificador do anúncio com o usuário autenticado, de modo que um anfitrião não consulta nem modifica anúncios alheios. O cadastro exige nome, descrição, tipo do serviço, cidade, sigla do estado, capacidade positiva, valor da diária por animal e ao menos uma espécie ativa.

Depois do login, o botão **“Meus anúncios”** abre a tela de manutenção. Publicação (`ativo`) e recebimento de novas solicitações (`disponivel`) são controles independentes; inativar não exclui o registro, preservando o histórico necessário às reservas futuras.

Cada anúncio pode possuir até cinco fotografias JPEG ou PNG, com no máximo 1 MB por arquivo. O backend não confia somente no tipo informado pelo navegador: ele identifica e decodifica o conteúdo, limita a imagem a 12 megapixels e 1.920 pixels no maior lado, recodifica o arquivo e persiste no PostgreSQL sem os metadados originais. O Nginx e o limite do request reservam 2 MB apenas para acomodar o overhead do multipart; o arquivo continua limitado a 1 MB pelo Spring, pelo processador e pelo banco. O upload e a exclusão exigem CSRF, perfil `ANFITRIAO` e propriedade do anúncio. As respostas de imagem usam `Cache-Control: no-store` por serem recursos autenticados.

### Catálogo autenticado do tutor

```text
GET http://localhost:8080/api/catalogo/anuncios
GET http://localhost:8080/api/catalogo/anuncios/{id}
GET http://localhost:8080/api/catalogo/fotos/{idFoto}
```

Os endpoints exigem autenticação com perfil `TUTOR`. O catálogo inclui somente anúncios ativos cujo anfitrião e cuja conta estejam ativos; o controle `disponivel` informa se novas solicitações estão sendo aceitas, sem esconder o anúncio temporariamente pausado. A resposta publica apenas nome do anfitrião, cidade, estado, modalidades, espécies, capacidade, diária e fotografias, sem e-mail, telefone, endereço exato ou identificadores internos do proprietário. O botão **“Explorar”** abre o catálogo depois do login do tutor.

### Reservas do tutor

```text
GET  http://localhost:8080/api/reservas
GET  http://localhost:8080/api/reservas/{id}
POST http://localhost:8080/api/reservas
PUT  http://localhost:8080/api/reservas/{id}/cancelamento
```

Todos os endpoints exigem perfil `TUTOR`; a solicitação e o cancelamento também exigem CSRF. O tutor e a propriedade dos animais são derivados do JWT: o corpo recebe somente anúncio, entrada, saída e os identificadores dos animais selecionados. A consulta e o cancelamento combinam a reserva com o tutor autenticado e devolvem `404` para recursos alheios. O tutor pode cancelar somente reservas `PENDENTE` ou `CONFIRMADA`.

A entrada pode ser a data atual ou uma data futura, e a saída deve ser posterior. A saída é exclusiva no cálculo e na sobreposição: uma reserva que começa no dia em que outra termina é permitida. Reservas `PENDENTE`, `CONFIRMADA` e `EM_ANDAMENTO` ocupam capacidade; `CANCELADA` e `FINALIZADA` não ocupam. A capacidade é contabilizada por quantidade de animais, e o mesmo animal não pode possuir reservas ativas sobrepostas nem mesmo em anúncios diferentes.

O valor total é calculado no servidor como quantidade de diárias × quantidade de animais × valor da diária do anúncio. O valor aplicado a cada animal é copiado para `tb_reserva_animais`, preservando a contratação mesmo que o anfitrião altere o anúncio depois. As linhas do anúncio e dos animais selecionados recebem bloqueio pessimista durante a validação, reduzindo o risco de duas solicitações concorrentes ultrapassarem a capacidade ou reservarem o mesmo animal.

No frontend, **“Solicitar reserva”** abre a seleção de datas e animais compatíveis dentro do catálogo; **“Minhas reservas”** apresenta o histórico do tutor, o estado atual e o cancelamento permitido antes do check-in.

### Reservas recebidas pelo anfitrião

```text
GET http://localhost:8080/api/reservas-recebidas
GET http://localhost:8080/api/reservas-recebidas/{id}
PUT http://localhost:8080/api/reservas-recebidas/{id}/confirmacao
PUT http://localhost:8080/api/reservas-recebidas/{id}/cancelamento
PUT http://localhost:8080/api/reservas-recebidas/{id}/check-in
PUT http://localhost:8080/api/reservas-recebidas/{id}/check-out
```

Os endpoints exigem perfil `ANFITRIAO`, e as transições também exigem CSRF. A propriedade é derivada do JWT e combinada com a reserva em todas as consultas e alterações; uma reserva de outro anfitrião é tratada como inexistente. A resposta informa o nome do tutor necessário à operação, mas não publica e-mail, contato ou outros dados pessoais.

Somente uma reserva `PENDENTE` pode ser confirmada. O check-in exige uma reserva `CONFIRMADA` e fica disponível da data de entrada até antes da data de saída. O check-out exige uma reserva `EM_ANDAMENTO`. Pendentes ou confirmadas podem ser canceladas; reservas iniciadas, finalizadas ou canceladas não podem ser reabertas por esses endpoints. As alterações usam bloqueio pessimista da reserva para serializar ações concorrentes.

No frontend, o botão **“Reservas recebidas”** mostra somente as reservas dos anúncios do anfitrião autenticado e oferece exclusivamente as ações compatíveis com cada estado.

### Áreas internas por perfil

Depois do login, **“Minha área”** centraliza somente as operações disponíveis ao perfil autenticado:

- tutor: explorar espaços, manter os próprios animais, acompanhar reservas e gerenciar a própria conta;
- anfitrião: manter os próprios anúncios e operar as reservas recebidas;
- administração: cadastrar e manter anfitriões contratados.

A página inicial continua institucional e não foi transformada em dashboard. A área interna organiza as funcionalidades já protegidas no backend, mas não substitui a autorização da API: perfil e propriedade continuam sendo verificados em cada endpoint. Ao fechar uma ferramenta interna, o usuário retorna ao seu menu de trabalho.

## Verificação da integração

Com os dois projetos em execução:

- o rodapé apresenta a mensagem **“Backend conectado com sucesso.”**;
- o botão **“Entrar”** abre o login único e apresenta uma mensagem genérica para credenciais inválidas;
- o botão **“Criar conta”** cria exclusivamente um tutor e, em seguida, autentica a nova conta com JWT;
- o cabeçalho identifica o perfil e o nome do usuário autenticado;
- o botão **“Sair”** revoga o JWT no backend antes de limpar a interface;
- o tutor autenticado pode editar nome e e-mail ou desativar a própria conta mediante confirmação;
- o tutor autenticado pode cadastrar, consultar, editar, inativar e reativar somente os próprios animais;
- o anfitrião autenticado pode cadastrar, consultar, editar, pausar, reabrir, inativar e reativar somente os próprios anúncios;
- o anfitrião autenticado pode adicionar e remover somente as fotografias de seus próprios anúncios, respeitando cinco arquivos e 1 MB por fotografia;
- o tutor autenticado pode abrir **“Explorar”** e consultar o catálogo real de anúncios ativos com suas fotografias;
- o tutor pode solicitar uma reserva para seus animais compatíveis, respeitando disponibilidade, sobreposição e capacidade;
- o tutor pode abrir **“Minhas reservas”** e consultar apenas as próprias solicitações com período, animais, diária congelada e total;
- o tutor pode cancelar uma reserva pendente ou confirmada e liberar sua capacidade;
- o anfitrião pode abrir **“Reservas recebidas”**, confirmar ou recusar solicitações e registrar check-in e check-out somente em suas reservas;
- cada perfil autenticado vê uma área interna própria, sem atalhos para funções de outros perfis;
- o login permite solicitar um link de recuperação sem revelar se o e-mail existe e redefinir a senha uma única vez;
- chamadas anônimas a dados protegidos recebem `401`, enquanto operações sem permissão recebem `403`.

## Testes

### Backend

```bash
cd backend
./mvnw test
```

O conjunto atual possui 76 testes automatizados.

### Frontend

```bash
cd frontend
npm run test
npm run lint
npm run build
```

O conjunto atual possui 65 testes automatizados, além das verificações de lint e build de produção.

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
- garantir que o tutor seja sempre derivado do JWT nas operações de animais e que recursos de outras contas não sejam enumerados;
- garantir que o anfitrião seja sempre derivado do JWT nas operações de anúncios e separar publicação de disponibilidade;
- validar em conjunto espécies aceitas, propriedade e situação dos animais, capacidade e sobreposição temporal;
- serializar solicitações concorrentes pelo anúncio e pelos animais sem bloquear reservas independentes de forma global;
- congelar a diária contratada por animal e manter o cálculo do total exclusivamente no servidor;
- modelar e proteger as transições da reserva sem criar uma entidade artificial de hospedagem;
- impedir que tutor ou anfitrião alterem reservas alheias e serializar transições concorrentes da mesma reserva;
- organizar uma navegação interna diferente por perfil sem duplicar as telas funcionais já existentes;
- recuperar a senha sem enumerar contas, sem persistir o token puro e invalidando os JWTs anteriores;
- validar o conteúdo real das fotografias, limitar memória e armazenamento e remover metadados antes da persistência;
- serializar uploads concorrentes do mesmo anúncio e reaproveitar corretamente posições liberadas após exclusões;
- restringir o catálogo ao tutor e evitar a publicação de contato, endereço exato e identificadores internos do anfitrião;
- permitir a criação segura do primeiro administrador sem versionar uma senha padrão;
- distinguir falhas de rede, respostas HTTP sem sucesso e respostas fora do contrato.

## Deploy

O ambiente público está disponível em:

<https://pethotel.77-112-89-13.sslip.io/>

Esse ambiente executa a versão encerrada da Etapa 6.5. O fluxo de recuperação está implementado e o ambiente publicado utiliza o Amazon SES por SMTP. Como a conta permanece no sandbox do SES, o envio real fica restrito a endereços verificados; solicitações para os usuários fictícios de demonstração continuam recebendo a resposta pública genérica, sem expor a existência da conta.

A implantação utiliza uma instância AWS Lightsail `small_3_0` em `us-east-2`, com Ubuntu 24.04, Docker e 2 GB de swap para apoiar o build. Os serviços React/Nginx, Spring Boot e PostgreSQL são executados pelo Compose; Caddy é o único ponto público nas portas 80 e 443. O backend e o PostgreSQL permanecem somente na rede interna, e a publicação auxiliar do frontend é vinculada ao endereço de loopback por padrão.

O domínio de teste usa o DNS curinga gratuito `sslip.io`. Caddy redireciona HTTP para HTTPS, obtém e renova o certificado TLS automaticamente e acrescenta HSTS. Em produção com domínio próprio, basta substituir `PETHOTEL_DOMAIN`.

Para reproduzir o ambiente público, configure no `.env`:

```dotenv
PETHOTEL_BIND_ADDRESS=127.0.0.1
PETHOTEL_HTTP_PORT=8088
PETHOTEL_DOMAIN=pethotel.example.com
PETHOTEL_COOKIE_SEGURO=true
PETHOTEL_TIME_ZONE=America/Sao_Paulo
```

Depois, execute:

```bash
docker compose -f compose.yaml -f compose.prod.yaml up -d --build
docker compose -f compose.yaml -f compose.prod.yaml ps
```

O firewall do provedor deve publicar apenas HTTP e HTTPS para a internet. O acesso SSH deve ser restringido aos endereços administrativos autorizados; as portas do backend, PostgreSQL e `8088` não devem ser expostas publicamente. Os segredos de banco e JWT permanecem exclusivamente no `.env` do servidor, com permissão restrita, e nunca devem ser versionados.

