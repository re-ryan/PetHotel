import assert from 'node:assert/strict'
import test from 'node:test'
import {
  CODIGOS_ERRO_USUARIO,
  UsuarioServiceError,
  cadastrarUsuario,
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

test('cadastra um usuário sem alterar os dados enviados', async () => {
  const novoUsuario = {
    nome: 'Ryan',
    email: 'ryan@example.com',
    senha: 'senha-segura',
  }
  const fetchImpl = async (url, opcoes) => {
    assert.equal(url, '/api/usuarios')
    assert.equal(opcoes.method, 'POST')
    assert.equal(opcoes.headers['Content-Type'], 'application/json')
    assert.deepEqual(JSON.parse(opcoes.body), novoUsuario)

    return {
      ok: true,
      status: 201,
      json: async () => usuarioDaApi,
    }
  }

  assert.deepEqual(await cadastrarUsuario(novoUsuario, { fetchImpl }), usuarioDaApi)
})

test('preserva mensagens e campos de validação retornados pela API', async () => {
  const fetchImpl = async () => ({
    ok: false,
    status: 400,
    json: async () => ({
      mensagem: 'Revise os campos informados.',
      campos: { email: 'Informe um e-mail válido.' },
    }),
  })

  await assert.rejects(
    cadastrarUsuario({}, { fetchImpl }),
    (erro) => erro instanceof UsuarioServiceError
      && erro.codigo === CODIGOS_ERRO_USUARIO.HTTP
      && erro.statusHttp === 400
      && erro.campos.email === 'Informe um e-mail válido.',
  )
})

test('classifica falhas de conexão', async () => {
  const fetchImpl = async () => {
    throw new TypeError('fetch failed')
  }

  await assert.rejects(
    cadastrarUsuario({}, { fetchImpl }),
    (erro) => erro instanceof UsuarioServiceError
      && erro.codigo === CODIGOS_ERRO_USUARIO.REDE,
  )
})

test('rejeita respostas fora do contrato de tutor', async () => {
  const fetchImpl = async () => ({
    ok: true,
    status: 200,
    json: async () => ({ ...usuarioDaApi, perfil: 'PRESTADOR' }),
  })

  await assert.rejects(
    cadastrarUsuario({}, { fetchImpl }),
    (erro) => erro instanceof UsuarioServiceError
      && erro.codigo === CODIGOS_ERRO_USUARIO.RESPOSTA_INVALIDA,
  )

  assert.equal(usuarioValido(usuarioDaApi), true)
  assert.equal(usuarioValido({ ...usuarioDaApi, id: '1' }), false)
})
