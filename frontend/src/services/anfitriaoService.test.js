import assert from 'node:assert/strict'
import test from 'node:test'
import {
  AnfitriaoServiceError,
  CODIGOS_ERRO_ANFITRIAO,
  alterarAtivacaoAnfitriao,
  anfitriaoValido,
  atualizarAnfitriao,
  cadastrarAnfitriao,
  listarAnfitrioes,
} from './anfitriaoService.js'

const anfitriaoDaApi = {
  id: 3,
  idUsuario: 7,
  nome: 'Ana Responsável',
  email: 'ana@example.com',
  nomePublico: 'Cantinho da Ana',
  tipo: 'PET_SITTER',
  telefone: '(21) 99999-9999',
  descricao: 'Cuidado individual.',
  ativo: true,
  criadoEm: '2026-12-16T15:00:00',
  atualizadoEm: '2026-12-16T15:00:00',
}

const dadosFormulario = {
  nome: anfitriaoDaApi.nome,
  email: anfitriaoDaApi.email,
  senha: 'senha-segura',
  nomePublico: anfitriaoDaApi.nomePublico,
  tipo: anfitriaoDaApi.tipo,
  telefone: anfitriaoDaApi.telefone,
  descricao: anfitriaoDaApi.descricao,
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

test('lista anfitriões administrados', async () => {
  const fetchImpl = async (url, opcoes) => {
    assert.equal(url, '/api/anfitrioes')
    assert.equal(opcoes.method, 'GET')
    return { ok: true, status: 200, json: async () => [anfitriaoDaApi] }
  }

  assert.deepEqual(await listarAnfitrioes({ fetchImpl }), [anfitriaoDaApi])
})

test('cadastra anfitrião com senha inicial e proteção CSRF', async () => {
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/anfitrioes')
    assert.equal(opcoes.method, 'POST')
    assert.equal(opcoes.headers['X-CSRF-TOKEN'], 'token-seguro')
    assert.deepEqual(JSON.parse(opcoes.body), dadosFormulario)
    return { ok: true, status: 201, json: async () => anfitriaoDaApi }
  })

  assert.deepEqual(await cadastrarAnfitriao(dadosFormulario, { fetchImpl }), anfitriaoDaApi)
})

test('atualiza anfitrião sem reenviar senha ou campos desconhecidos', async () => {
  const dados = { ...dadosFormulario, senha: 'não-deve-ser-enviada', ativo: false }
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/anfitrioes/3')
    assert.equal(opcoes.method, 'PUT')
    assert.deepEqual(JSON.parse(opcoes.body), {
      nome: dados.nome,
      email: dados.email,
      nomePublico: dados.nomePublico,
      tipo: dados.tipo,
      telefone: dados.telefone,
      descricao: dados.descricao,
    })
    return { ok: true, status: 200, json: async () => anfitriaoDaApi }
  })

  assert.deepEqual(await atualizarAnfitriao(3, dados, { fetchImpl }), anfitriaoDaApi)
})

test('ativa ou inativa somente pelo endpoint administrativo', async () => {
  const inativo = { ...anfitriaoDaApi, ativo: false }
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/anfitrioes/3/ativacao')
    assert.equal(opcoes.method, 'PUT')
    assert.deepEqual(JSON.parse(opcoes.body), { ativo: false })
    return { ok: true, status: 200, json: async () => inativo }
  })

  assert.deepEqual(await alterarAtivacaoAnfitriao(3, false, { fetchImpl }), inativo)
})

test('rejeita listas e respostas fora do contrato', async () => {
  assert.equal(anfitriaoValido(anfitriaoDaApi), true)
  assert.equal(anfitriaoValido({ ...anfitriaoDaApi, tipo: 'OUTRO' }), false)

  await assert.rejects(
    listarAnfitrioes({
      fetchImpl: async () => ({ ok: true, status: 200, json: async () => [{}] }),
    }),
    (erro) => erro instanceof AnfitriaoServiceError
      && erro.codigo === CODIGOS_ERRO_ANFITRIAO.RESPOSTA_INVALIDA,
  )
})

test('valida identificador e situação antes de alterar', async () => {
  await assert.rejects(
    atualizarAnfitriao(0, {}, {}),
    (erro) => erro instanceof TypeError,
  )
  await assert.rejects(
    alterarAtivacaoAnfitriao(3, 'não', {}),
    (erro) => erro instanceof TypeError,
  )
})
