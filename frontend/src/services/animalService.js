import { ApiError, CODIGOS_ERRO_API, requisicaoApi } from './apiClient.js'

const ENDPOINT_ANIMAIS = '/api/animais'

export { ApiError as AnimalServiceError, CODIGOS_ERRO_API as CODIGOS_ERRO_ANIMAL }

function possuiTexto(valor) {
  return typeof valor === 'string' && valor.trim().length > 0
}

function textoOuNulo(valor) {
  return valor === null || typeof valor === 'string'
}

export function animalValido(animal) {
  return Boolean(
    animal
    && typeof animal === 'object'
    && Number.isInteger(animal.id)
    && Number.isInteger(animal.idEspecie)
    && possuiTexto(animal.especie)
    && possuiTexto(animal.nome)
    && textoOuNulo(animal.raca)
    && (animal.dataNascimento === null || possuiTexto(animal.dataNascimento))
    && (animal.pesoKg === null || typeof animal.pesoKg === 'number')
    && textoOuNulo(animal.restricoesAlimentares)
    && textoOuNulo(animal.necessidadesEspeciais)
    && textoOuNulo(animal.medicamentos)
    && textoOuNulo(animal.instrucoesCuidado)
    && textoOuNulo(animal.observacoes)
    && typeof animal.ativo === 'boolean'
    && possuiTexto(animal.criadoEm)
    && possuiTexto(animal.atualizadoEm),
  )
}

function validarId(id) {
  if (!Number.isInteger(id) || id <= 0) {
    throw new TypeError('O identificador do animal deve ser um número inteiro positivo.')
  }
}

function validarAnimal(animal, mensagem, idEsperado = null) {
  if (!animalValido(animal) || (idEsperado !== null && animal.id !== idEsperado)) {
    throw new ApiError(CODIGOS_ERRO_API.RESPOSTA_INVALIDA, mensagem)
  }
  return animal
}

function normalizarDados(dados) {
  return {
    idEspecie: Number(dados.idEspecie),
    nome: dados.nome,
    raca: dados.raca,
    dataNascimento: dados.dataNascimento || null,
    pesoKg: dados.pesoKg === '' || dados.pesoKg === null ? null : Number(dados.pesoKg),
    restricoesAlimentares: dados.restricoesAlimentares,
    necessidadesEspeciais: dados.necessidadesEspeciais,
    medicamentos: dados.medicamentos,
    instrucoesCuidado: dados.instrucoesCuidado,
    observacoes: dados.observacoes,
  }
}

export async function listarAnimais({ fetchImpl = globalThis.fetch, signal } = {}) {
  const animais = await requisicaoApi(ENDPOINT_ANIMAIS, { fetchImpl, signal })
  if (!Array.isArray(animais) || animais.some((animal) => !animalValido(animal))) {
    throw new ApiError(
      CODIGOS_ERRO_API.RESPOSTA_INVALIDA,
      'A API retornou os animais em formato inesperado.',
    )
  }
  return animais
}

export async function cadastrarAnimal(dados, { fetchImpl = globalThis.fetch, signal } = {}) {
  const animal = await requisicaoApi(ENDPOINT_ANIMAIS, {
    fetchImpl,
    signal,
    method: 'POST',
    body: normalizarDados(dados),
    protegerComCsrf: true,
  })
  return validarAnimal(animal, 'A API retornou o animal criado em formato inesperado.')
}

export async function atualizarAnimal(
  id,
  dados,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(id)
  const animal = await requisicaoApi(`${ENDPOINT_ANIMAIS}/${id}`, {
    fetchImpl,
    signal,
    method: 'PUT',
    body: normalizarDados(dados),
    protegerComCsrf: true,
  })
  return validarAnimal(animal, 'A API retornou o animal atualizado em formato inesperado.', id)
}

export async function alterarAtivacaoAnimal(
  id,
  ativo,
  { fetchImpl = globalThis.fetch, signal } = {},
) {
  validarId(id)
  if (typeof ativo !== 'boolean') {
    throw new TypeError('A situação do animal deve ser verdadeira ou falsa.')
  }
  const animal = await requisicaoApi(`${ENDPOINT_ANIMAIS}/${id}/ativacao`, {
    fetchImpl,
    signal,
    method: 'PUT',
    body: { ativo },
    protegerComCsrf: true,
  })
  return validarAnimal(animal, 'A API retornou a situação do animal em formato inesperado.', id)
}
