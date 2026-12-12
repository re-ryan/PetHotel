import assert from 'node:assert/strict'
import test from 'node:test'
import {
  CODIGOS_ERRO_USUARIO,
  UsuarioServiceError,
  atualizarTutor,
  cadastrarUsuario,
  inativarTutor,
  usuarioValido,
} from './usuarioService.js'

const usuarioDaApi = {
  id: 1,
  nome: 'Ryan',
  email: 'ryan@example.com',
  perfil: 'TUTOR',
  ativo: true,
  criadoEm: '2026-12-10T23:00:00',
}

function comCsrf(responderRequisicao) {
  return async (url, opcoes) => {
    if (url === '/api/autenticacao/csrf') {
      return {
        ok: true,
        status: 200,
        json: async () => ({ token: 'token-seguro', nomeCabecalho: 'X-CSRF-TOKEN' }),
      }
    }
    return responderRequisicao(url, opcoes)
  }
}

test('cadastra um usuário sem alterar os dados enviados', async () => {
  const novoUsuario = {
    nome: 'Ryan',
    email: 'ryan@example.com',
    senha: 'senha-segura',
  }
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/usuarios')
    assert.equal(opcoes.method, 'POST')
    assert.equal(opcoes.headers['Content-Type'], 'application/json')
    assert.equal(opcoes.headers['X-CSRF-TOKEN'], 'token-seguro')
    assert.equal(opcoes.credentials, 'same-origin')
    assert.deepEqual(JSON.parse(opcoes.body), novoUsuario)

    return {
      ok: true,
      status: 201,
      json: async () => usuarioDaApi,
    }
  })

  assert.deepEqual(await cadastrarUsuario(novoUsuario, { fetchImpl }), usuarioDaApi)
})

test('preserva mensagens e campos de validação retornados pela API', async () => {
  const fetchImpl = comCsrf(async () => ({
    ok: false,
    status: 400,
    json: async () => ({
      mensagem: 'Revise os campos informados.',
      campos: { email: 'Informe um e-mail válido.' },
    }),
  }))

  await assert.rejects(
    cadastrarUsuario({}, { fetchImpl }),
    (erro) => erro instanceof UsuarioServiceError
      && erro.codigo === CODIGOS_ERRO_USUARIO.HTTP
      && erro.statusHttp === 400
      && erro.campos.email === 'Informe um e-mail válido.',
  )
})

test('classifica falhas de conexão', async () => {
  const fetchImpl = comCsrf(async () => {
    throw new TypeError('fetch failed')
  })

  await assert.rejects(
    cadastrarUsuario({}, { fetchImpl }),
    (erro) => erro instanceof UsuarioServiceError
      && erro.codigo === CODIGOS_ERRO_USUARIO.REDE,
  )
})

test('rejeita respostas fora do contrato de tutor', async () => {
  const fetchImpl = comCsrf(async () => ({
    ok: true,
    status: 200,
    json: async () => ({ ...usuarioDaApi, perfil: 'ANFITRIAO' }),
  }))

  await assert.rejects(
    cadastrarUsuario({}, { fetchImpl }),
    (erro) => erro instanceof UsuarioServiceError
      && erro.codigo === CODIGOS_ERRO_USUARIO.RESPOSTA_INVALIDA,
  )

  assert.equal(usuarioValido(usuarioDaApi), true)
  assert.equal(usuarioValido({ ...usuarioDaApi, id: '1' }), false)
})

test('atualiza somente nome e e-mail do tutor informado', async () => {
  const dados = {
    nome: 'Ryan Atualizado',
    email: 'novo@example.com',
    perfil: 'ADMIN',
    ativo: false,
  }
  const tutorAtualizado = {
    ...usuarioDaApi,
    nome: dados.nome,
    email: dados.email,
  }
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/usuarios/1')
    assert.equal(opcoes.method, 'PUT')
    assert.deepEqual(JSON.parse(opcoes.body), {
      nome: dados.nome,
      email: dados.email,
    })

    return {
      ok: true,
      status: 200,
      json: async () => tutorAtualizado,
    }
  })

  assert.deepEqual(await atualizarTutor(1, dados, { fetchImpl }), tutorAtualizado)
})

test('rejeita resposta de atualização com identificador divergente', async () => {
  const fetchImpl = comCsrf(async () => ({
    ok: true,
    status: 200,
    json: async () => ({ ...usuarioDaApi, id: 2 }),
  }))

  await assert.rejects(
    atualizarTutor(1, { nome: 'Ryan', email: 'ryan@example.com' }, { fetchImpl }),
    (erro) => erro instanceof UsuarioServiceError
      && erro.codigo === CODIGOS_ERRO_USUARIO.RESPOSTA_INVALIDA,
  )
})

test('inativa o tutor sem tentar ler corpo na resposta 204', async () => {
  let tentouLerCorpo = false
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/usuarios/1')
    assert.equal(opcoes.method, 'DELETE')

    return {
      ok: true,
      status: 204,
      json: async () => {
        tentouLerCorpo = true
        throw new Error('não deveria ler o corpo')
      },
    }
  })

  assert.equal(await inativarTutor(1, { fetchImpl }), undefined)
  assert.equal(tentouLerCorpo, false)
})

test('valida o identificador antes de atualizar ou inativar', async () => {
  await assert.rejects(
    atualizarTutor(0, {}, {}),
    (erro) => erro instanceof TypeError,
  )
  await assert.rejects(
    inativarTutor(-1, {}),
    (erro) => erro instanceof TypeError,
  )
})
