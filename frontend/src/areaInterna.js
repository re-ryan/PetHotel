export const ROTULOS_PERFIL = Object.freeze({
  ADMIN: 'Administração',
  TUTOR: 'Tutor',
  ANFITRIAO: 'Anfitrião',
})

const AREAS_INTERNAS = Object.freeze({
  TUTOR: Object.freeze({
    contexto: 'Área do tutor',
    titulo: 'Cuidado e reservas em um só lugar.',
    descricao: 'Encontre um anfitrião, mantenha os dados dos seus animais e acompanhe cada solicitação.',
    acoes: Object.freeze([
      Object.freeze({
        id: 'catalogo',
        numero: '01',
        titulo: 'Explorar espaços',
        descricao: 'Consulte os anúncios disponíveis e solicite uma reserva para seus animais.',
      }),
      Object.freeze({
        id: 'animais',
        numero: '02',
        titulo: 'Meus animais',
        descricao: 'Cadastre e mantenha as informações necessárias para uma hospedagem segura.',
      }),
      Object.freeze({
        id: 'reservas',
        numero: '03',
        titulo: 'Minhas reservas',
        descricao: 'Acompanhe solicitações, períodos, valores e o andamento das hospedagens.',
      }),
      Object.freeze({
        id: 'conta',
        numero: '04',
        titulo: 'Minha conta',
        descricao: 'Atualize seus dados pessoais ou solicite a desativação da conta.',
      }),
    ]),
  }),
  ANFITRIAO: Object.freeze({
    contexto: 'Área do anfitrião',
    titulo: 'Seu espaço e suas reservas.',
    descricao: 'Mantenha os anúncios contratados e acompanhe a operação de cada hospedagem.',
    acoes: Object.freeze([
      Object.freeze({
        id: 'anuncios',
        numero: '01',
        titulo: 'Meus anúncios',
        descricao: 'Gerencie informações, espécies, disponibilidade e fotografias dos seus espaços.',
      }),
      Object.freeze({
        id: 'reservas-recebidas',
        numero: '02',
        titulo: 'Reservas recebidas',
        descricao: 'Confirme solicitações e registre check-in e check-out dos animais.',
      }),
    ]),
  }),
  ADMIN: Object.freeze({
    contexto: 'Área administrativa',
    titulo: 'Parcerias sob controle.',
    descricao: 'Cadastre e mantenha os anfitriões que já passaram pelo processo de contratação.',
    acoes: Object.freeze([
      Object.freeze({
        id: 'anfitrioes',
        numero: '01',
        titulo: 'Gerenciar anfitriões',
        descricao: 'Cadastre, edite, ative ou inative os parceiros autorizados a anunciar.',
      }),
    ]),
  }),
})

export function obterAreaInterna(perfil) {
  return AREAS_INTERNAS[perfil] ?? null
}
