import assert from 'node:assert/strict'
import test from 'node:test'
import {
  AnimalServiceError,
  CODIGOS_ERRO_ANIMAL,
  alterarAtivacaoAnimal,
  animalValido,
  atualizarAnimal,
  cadastrarAnimal,
  listarAnimais,
} from './animalService.js'

const animalDaApi = {
  id: 4,
  idEspecie: 1,
  especie: 'Cão',
  nome: 'Nina',
  raca: 'Vira-lata',
  dataNascimento: '2020-01-10',
  pesoKg: 12.4,
  restricoesAlimentares: 'Sem frango',
  necessidadesEspeciais: null,
  medicamentos: null,
  instrucoesCuidado: 'Passeio duas vezes ao dia',
  observacoes: 'Dócil',
  ativo: true,
  criadoEm: '2026-12-16T18:00:00',
  atualizadoEm: '2026-12-16T18:00:00',
}

const formulario = {
  idEspecie: '1',
  nome: 'Nina',
  raca: 'Vira-lata',
  dataNascimento: '2020-01-10',
  pesoKg: '12.40',
  restricoesAlimentares: 'Sem frango',
  necessidadesEspeciais: '',
  medicamentos: '',
  instrucoesCuidado: 'Passeio duas vezes ao dia',
  observacoes: 'Dócil',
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

test('lista e valida os animais do tutor', async () => {
  const fetchImpl = async (url, opcoes) => {
    assert.equal(url, '/api/animais')
    assert.equal(opcoes.method, 'GET')
    return { ok: true, status: 200, json: async () => [animalDaApi] }
  }

  assert.deepEqual(await listarAnimais({ fetchImpl }), [animalDaApi])
})

test('cadastra animal normalizando identificador, peso e campos vazios', async () => {
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/animais')
    assert.equal(opcoes.method, 'POST')
    assert.equal(opcoes.headers['X-CSRF-TOKEN'], 'token-seguro')
    assert.deepEqual(JSON.parse(opcoes.body), {
      ...formulario,
      idEspecie: 1,
      pesoKg: 12.4,
    })
    return { ok: true, status: 201, json: async () => animalDaApi }
  })

  assert.deepEqual(await cadastrarAnimal(formulario, { fetchImpl }), animalDaApi)
})

test('atualiza somente os dados permitidos do animal', async () => {
  const dados = { ...formulario, idTutor: 999, ativo: false }
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/animais/4')
    assert.equal(opcoes.method, 'PUT')
    const corpo = JSON.parse(opcoes.body)
    assert.equal(corpo.idTutor, undefined)
    assert.equal(corpo.ativo, undefined)
    return { ok: true, status: 200, json: async () => animalDaApi }
  })

  assert.deepEqual(await atualizarAnimal(4, dados, { fetchImpl }), animalDaApi)
})

test('inativa animal pelo endpoint protegido', async () => {
  const inativo = { ...animalDaApi, ativo: false }
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/animais/4/ativacao')
    assert.equal(opcoes.method, 'PUT')
    assert.deepEqual(JSON.parse(opcoes.body), { ativo: false })
    return { ok: true, status: 200, json: async () => inativo }
  })

  assert.deepEqual(await alterarAtivacaoAnimal(4, false, { fetchImpl }), inativo)
})

test('rejeita listas e respostas fora do contrato', async () => {
  assert.equal(animalValido(animalDaApi), true)
  assert.equal(animalValido({ ...animalDaApi, idEspecie: '1' }), false)

  await assert.rejects(
    listarAnimais({
      fetchImpl: async () => ({ ok: true, status: 200, json: async () => [{}] }),
    }),
    (erro) => erro instanceof AnimalServiceError
      && erro.codigo === CODIGOS_ERRO_ANIMAL.RESPOSTA_INVALIDA,
  )
})

test('valida identificador e situação antes de alterar', async () => {
  await assert.rejects(
    atualizarAnimal(0, {}, {}),
    (erro) => erro instanceof TypeError,
  )
  await assert.rejects(
    alterarAtivacaoAnimal(4, 'não', {}),
    (erro) => erro instanceof TypeError,
  )
})
