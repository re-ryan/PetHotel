import assert from 'node:assert/strict'
import test from 'node:test'
import {
  CODIGOS_ERRO_ESPECIE,
  EspecieServiceError,
  listarEspecies,
} from './especieService.js'

const especiesValidas = [
  { id: 1, nome: 'Cão' },
  { id: 2, nome: 'Gato' },
]

test('consulta e valida a lista de espécies', async () => {
  const fetchImpl = async (url, opcoes) => {
    assert.equal(url, '/api/especies')
    assert.equal(opcoes.method, 'GET')
    assert.equal(opcoes.headers.Accept, 'application/json')

    return {
      ok: true,
      status: 200,
      json: async () => especiesValidas,
    }
  }

  const resultado = await listarEspecies({ fetchImpl })

  assert.deepEqual(resultado, especiesValidas)
})

test('classifica uma resposta HTTP sem sucesso', async () => {
  const fetchImpl = async () => ({ ok: false, status: 503 })

  await assert.rejects(
    listarEspecies({ fetchImpl }),
    (erro) => erro instanceof EspecieServiceError
      && erro.codigo === CODIGOS_ERRO_ESPECIE.HTTP
      && erro.statusHttp === 503,
  )
})

test('classifica falhas de conexão', async () => {
  const fetchImpl = async () => {
    throw new TypeError('fetch failed')
  }

  await assert.rejects(
    listarEspecies({ fetchImpl }),
    (erro) => erro instanceof EspecieServiceError
      && erro.codigo === CODIGOS_ERRO_ESPECIE.REDE,
  )
})

test('rejeita uma resposta fora do contrato', async () => {
  const fetchImpl = async () => ({
    ok: true,
    status: 200,
    json: async () => [{ id: '1', nome: '' }],
  })

  await assert.rejects(
    listarEspecies({ fetchImpl }),
    (erro) => erro instanceof EspecieServiceError
      && erro.codigo === CODIGOS_ERRO_ESPECIE.RESPOSTA_INVALIDA,
  )
})
