import assert from 'node:assert/strict'
import test from 'node:test'

import { obterAreaInterna, ROTULOS_PERFIL } from './areaInterna.js'

test('define somente as ações do tutor no espaço interno', () => {
  assert.equal(ROTULOS_PERFIL.TUTOR, 'Tutor')
  assert.deepEqual(
    obterAreaInterna('TUTOR').acoes.map((acao) => acao.id),
    ['catalogo', 'animais', 'reservas', 'conta'],
  )
})

test('define somente as ações operacionais do anfitrião', () => {
  assert.equal(ROTULOS_PERFIL.ANFITRIAO, 'Anfitrião')
  assert.deepEqual(
    obterAreaInterna('ANFITRIAO').acoes.map((acao) => acao.id),
    ['anuncios', 'reservas-recebidas'],
  )
})

test('restringe a área administrativa ao gerenciamento de anfitriões', () => {
  assert.equal(ROTULOS_PERFIL.ADMIN, 'Administração')
  assert.deepEqual(
    obterAreaInterna('ADMIN').acoes.map((acao) => acao.id),
    ['anfitrioes'],
  )
})

test('não cria uma área para perfil desconhecido', () => {
  assert.equal(obterAreaInterna('VISITANTE'), null)
  assert.equal(obterAreaInterna(), null)
})
