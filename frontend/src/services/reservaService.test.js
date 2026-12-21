import assert from 'node:assert/strict'
import test from 'node:test'

import {
  CODIGOS_ERRO_RESERVA,
  ReservaServiceError,
  buscarReserva,
  buscarReservaRecebida,
  cancelarReservaDoTutor,
  cancelarReservaRecebida,
  confirmarReservaRecebida,
  listarReservas,
  listarReservasRecebidas,
  realizarCheckIn,
  realizarCheckOut,
  reservaRecebidaValida,
  reservaValida,
  solicitarReserva,
} from './reservaService.js'

const reservaDaApi = {
  id: 21,
  idAnuncio: 8,
  nomeAnuncio: 'Recanto da Nina',
  nomeAnfitriao: 'Cantinho da Ana',
  cidade: 'Niterói',
  estado: 'RJ',
  dataEntrada: '2026-12-22',
  dataSaida: '2026-12-25',
  quantidadeDiarias: 3,
  status: 'PENDENTE',
  checkInEm: null,
  checkOutEm: null,
  valorTotal: 573,
  animais: [
    { idAnimal: 4, nome: 'Luna', especie: 'Gato', valorDiaria: 95.5 },
    { idAnimal: 3, nome: 'Nina', especie: 'Cão', valorDiaria: 95.5 },
  ],
  criadoEm: '2026-12-20T12:00:00',
}

const reservaRecebidaDaApi = {
  id: 21,
  idAnuncio: 8,
  nomeAnuncio: 'Recanto da Nina',
  nomeTutor: 'Ryan',
  dataEntrada: '2026-12-22',
  dataSaida: '2026-12-25',
  quantidadeDiarias: 3,
  status: 'PENDENTE',
  checkInEm: null,
  checkOutEm: null,
  valorTotal: 573,
  animais: reservaDaApi.animais,
  criadoEm: '2026-12-20T12:00:00',
}

function comCsrf(executarRequest) {
  return async (url, opcoes = {}) => {
    if (url === '/api/autenticacao/csrf') {
      return {
        ok: true,
        status: 200,
        json: async () => ({ token: 'csrf-teste', nomeCabecalho: 'X-XSRF-TOKEN' }),
      }
    }
    assert.equal(opcoes.headers['X-XSRF-TOKEN'], 'csrf-teste')
    return executarRequest(url, opcoes)
  }
}

test('lista e valida as reservas do tutor', async () => {
  const fetchImpl = async (url, opcoes) => {
    assert.equal(url, '/api/reservas')
    assert.equal(opcoes.method, 'GET')
    return { ok: true, status: 200, json: async () => [reservaDaApi] }
  }

  assert.deepEqual(await listarReservas({ fetchImpl }), [reservaDaApi])
  assert.equal(reservaValida(reservaDaApi), true)
})

test('consulta uma reserva pelo identificador', async () => {
  const fetchImpl = async (url) => {
    assert.equal(url, '/api/reservas/21')
    return { ok: true, status: 200, json: async () => reservaDaApi }
  }

  assert.deepEqual(await buscarReserva(21, { fetchImpl }), reservaDaApi)
})

test('solicita reserva normalizando animais sem duplicação', async () => {
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/reservas')
    assert.equal(opcoes.method, 'POST')
    assert.deepEqual(JSON.parse(opcoes.body), {
      idAnuncio: 8,
      dataEntrada: '2026-12-22',
      dataSaida: '2026-12-25',
      idsAnimais: [3, 4],
    })
    return { ok: true, status: 201, json: async () => reservaDaApi }
  })

  assert.deepEqual(
    await solicitarReserva(8, '2026-12-22', '2026-12-25', ['3', 4, 3], { fetchImpl }),
    reservaDaApi,
  )
})

test('rejeita solicitação com período, anúncio ou animais inválidos', async () => {
  await assert.rejects(
    solicitarReserva(0, '2026-12-22', '2026-12-25', [3]),
    (erro) => erro instanceof TypeError,
  )
  await assert.rejects(
    solicitarReserva(8, '2026-12-25', '2026-12-25', [3]),
    (erro) => erro instanceof TypeError && erro.message.includes('posterior'),
  )
  await assert.rejects(
    solicitarReserva(8, '2026-12-22', '2026-12-25', []),
    (erro) => erro instanceof TypeError && erro.message.includes('animal'),
  )
})

test('rejeita listas e detalhes fora do contrato', async () => {
  await assert.rejects(
    listarReservas({
      fetchImpl: async () => ({ ok: true, status: 200, json: async () => [{}] }),
    }),
    (erro) => erro instanceof ReservaServiceError
      && erro.codigo === CODIGOS_ERRO_RESERVA.RESPOSTA_INVALIDA,
  )
  await assert.rejects(
    buscarReserva(21, {
      fetchImpl: async () => ({ ok: true, status: 200, json: async () => ({ ...reservaDaApi, id: 22 }) }),
    }),
    (erro) => erro instanceof ReservaServiceError
      && erro.codigo === CODIGOS_ERRO_RESERVA.RESPOSTA_INVALIDA,
  )
})

test('lista e consulta reservas recebidas pelo anfitrião', async () => {
  const fetchImpl = async (url) => {
    if (url === '/api/reservas-recebidas') {
      return { ok: true, status: 200, json: async () => [reservaRecebidaDaApi] }
    }
    assert.equal(url, '/api/reservas-recebidas/21')
    return { ok: true, status: 200, json: async () => reservaRecebidaDaApi }
  }

  assert.deepEqual(await listarReservasRecebidas({ fetchImpl }), [reservaRecebidaDaApi])
  assert.deepEqual(await buscarReservaRecebida(21, { fetchImpl }), reservaRecebidaDaApi)
  assert.equal(reservaRecebidaValida(reservaRecebidaDaApi), true)
})

test('cancela a reserva do tutor com CSRF', async () => {
  const cancelada = { ...reservaDaApi, status: 'CANCELADA' }
  const fetchImpl = comCsrf(async (url, opcoes) => {
    assert.equal(url, '/api/reservas/21/cancelamento')
    assert.equal(opcoes.method, 'PUT')
    return { ok: true, status: 200, json: async () => cancelada }
  })

  assert.deepEqual(await cancelarReservaDoTutor(21, { fetchImpl }), cancelada)
})

test('executa as transições da reserva recebida nos endpoints protegidos', async () => {
  const cenarios = [
    [confirmarReservaRecebida, 'confirmacao', { status: 'CONFIRMADA' }],
    [cancelarReservaRecebida, 'cancelamento', { status: 'CANCELADA' }],
    [realizarCheckIn, 'check-in', { status: 'EM_ANDAMENTO', checkInEm: '2026-12-22T10:00:00' }],
    [realizarCheckOut, 'check-out', {
      status: 'FINALIZADA',
      checkInEm: '2026-12-22T10:00:00',
      checkOutEm: '2026-12-25T09:00:00',
    }],
  ]

  for (const [acao, caminho, alteracoes] of cenarios) {
    const atualizada = { ...reservaRecebidaDaApi, ...alteracoes }
    const fetchImpl = comCsrf(async (url, opcoes) => {
      assert.equal(url, `/api/reservas-recebidas/21/${caminho}`)
      assert.equal(opcoes.method, 'PUT')
      return { ok: true, status: 200, json: async () => atualizada }
    })
    assert.deepEqual(await acao(21, { fetchImpl }), atualizada)
  }
})

test('rejeita histórico de status incompatível com os horários operacionais', async () => {
  assert.equal(reservaValida({
    ...reservaDaApi,
    status: 'PENDENTE',
    checkInEm: '2026-12-22T10:00:00',
  }), false)
  assert.equal(reservaRecebidaValida({
    ...reservaRecebidaDaApi,
    status: 'FINALIZADA',
    checkInEm: null,
    checkOutEm: null,
  }), false)
})
