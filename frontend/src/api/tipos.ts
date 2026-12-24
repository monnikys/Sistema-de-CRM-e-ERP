export interface UsuarioAutenticado {
  login: string;
  nome: string | null;
  perfis: string[];
  /** Verdadeiro quando o usuário só vê alguns planos ou patrocinadores. */
  acessoRestrito: boolean;
}

export interface Entidade {
  cnpj: string;
  razaoSocial: string;
  sigla: string;
  codigoPrevic: string | null;
  versao: number;
}

export interface Patrocinador {
  id: string;
  cnpj: string;
  razaoSocial: string;
  tipo: string;
  versao: number;
}

export interface PlanoResumo {
  id: string;
  cnpb: string;
  nome: string;
  modalidade: string;
  situacao: string;
}

export interface Regulamento {
  id: string;
  identificacao: string;
  inicioVigencia: string;
  fimVigencia: string | null;
  vigente: boolean;
}

export interface Convenio {
  id: string;
  patrocinadorId: string;
  razaoSocial: string;
  tipo: string;
  dataInicio: string;
  dataFim: string | null;
}

export interface Plano extends PlanoResumo {
  dataInicio: string;
  dataFechamento: string | null;
  versao: number;
  regulamentos: Regulamento[];
  convenios: Convenio[];
}

export interface ParticipanteResumo {
  id: string;
  cpf: string;
  nome: string;
  quantidadeInscricoes: number;
}

export interface Inscricao {
  id: string;
  planoId: string;
  patrocinadorId: string;
  matricula: string;
  situacao: string;
  dataInscricao: string;
}

export interface Participante {
  id: string;
  cpf: string;
  nome: string;
  dataNascimento: string;
  email: string | null;
  telefone: string | null;
  /** Agência e conta mascaradas; nulo quando não cadastrado ou não permitido ao perfil. */
  dadosBancarios: ContaBancaria | null;
  versao: number;
  inscricoes: Inscricao[];
}

export interface Pagina<T> {
  itens: T[];
  numero: number;
  tamanho: number;
  total: number;
}

export interface ContaBancaria {
  banco: string;
  agencia: string;
  conta: string;
}

/** Um identificador nulo significa "todos". */
export interface Autorizacao {
  id: string;
  login: string;
  planoId: string | null;
  patrocinadorId: string | null;
}

export interface RegistroAuditoria {
  id: number;
  momento: string;
  usuario: string;
  origem: string | null;
  acao: string;
  recurso: string;
  recursoId: string | null;
  titulares: string[];
  detalhes: Record<string, unknown>;
}

export interface Carga {
  id: string;
  arquivo: string;
  usuario: string;
  situacao: string;
  recebidaEm: string;
  atualizadaEm: string;
  total: number;
  pendentes: number;
  incluidas: number;
  atualizadas: number;
  semAlteracao: number;
  rejeitadas: number;
}

export interface DetalheCarga {
  carga: Carga;
  rejeicoes: { linha: number; motivo: string }[];
}

export interface Tratamento {
  id: string;
  finalidade: string;
  dados: string;
  origem: string;
  baseLegal: string;
  compartilhamento: string | null;
  prazoGuarda: string;
  versao: number;
}

export interface PedidoTitular {
  id: string;
  numero: number;
  pessoaId: string;
  nome: string;
  tipo: string;
  situacao: string;
  descricao: string;
  dataPedido: string;
  prazo: string;
  atrasado: boolean;
  dataConclusao: string | null;
  resposta: string | null;
  versao: number;
}

export interface RelatorioTitular {
  emitidoEm: string;
  titular: {
    cpf: string;
    nome: string;
    dataNascimento: string;
    email: string | null;
    telefone: string | null;
    contaBancaria: ContaBancaria | null;
    inscricoes: {
      plano: string;
      patrocinador: string;
      matricula: string;
      situacao: string;
      dataInscricao: string;
    }[];
  };
  adesoes: {
    plano: string;
    patrocinador: string;
    nome: string;
    email: string | null;
    telefone: string | null;
    origem: string;
    etapa: string;
    motivoPerda: string | null;
    contatos: { data: string; tipo: string; descricao: string; resultado: string | null }[];
    propostas: {
      numero: number;
      situacao: string;
      dataNascimento: string;
      matricula: string;
      percentualContribuicao: number | null;
      regimeTributario: string | null;
      dataAssinatura: string | null;
      motivo: string | null;
    }[];
  }[];
  atendimentos: {
    protocolo: string;
    recebidoEm: string;
    tipo: string;
    canal: string;
    assunto: string;
    plano: string | null;
    representante: string | null;
    email: string | null;
    telefone: string | null;
    descricao: string;
    situacao: string;
    resultado: string | null;
    resposta: string | null;
    dataConclusao: string | null;
    andamentos: { momento: string; tipo: string; descricao: string }[];
  }[];
  cobrancas: {
    programadas: { plano: string; valor: number; inicio: string; fim: string | null }[];
    cobrancas: {
      numero: number;
      plano: string;
      competencia: string;
      valor: number;
      vencimento: string;
      situacao: string;
      saldo: number;
      descricao: string | null;
      notificadaEm: string | null;
      recebimentos: { data: string; valor: number; meio: string; identificacao: string | null; estornado: boolean }[];
      andamentos: { momento: string; tipo: string; descricao: string }[];
    }[];
  };
  tratamentos: Tratamento[];
}

export interface OportunidadeResumo {
  id: string;
  nome: string;
  planoId: string;
  patrocinadorId: string;
  etapa: string;
  responsavel: string;
  proximaAtividade: string | null;
  atrasada: boolean;
  atualizadaEm: string;
}

export interface Funil {
  etapas: { etapa: string; total: number; itens: OportunidadeResumo[] }[];
  aderiram: number;
  perdidas: number;
  motivos: Record<string, number>;
}

export interface Atividade {
  id: string;
  tipo: string;
  descricao: string;
  data: string;
  atrasada: boolean;
  criadaPor: string;
  concluidaEm: string | null;
  concluidaPor: string | null;
  resultado: string | null;
}

export interface PropostaAdesao {
  id: string;
  numero: number;
  situacao: string;
  cpf: string;
  dataNascimento: string;
  matricula: string;
  percentualContribuicao: number | null;
  regimeTributario: string | null;
  regulamento: string | null;
  dataAssinatura: string | null;
  enviadaPor: string | null;
  decididaPor: string | null;
  decididaEm: string | null;
  motivo: string | null;
}

export interface Oportunidade {
  id: string;
  nome: string;
  email: string | null;
  telefone: string | null;
  planoId: string;
  patrocinadorId: string;
  origem: string;
  etapa: string;
  motivoPerda: string | null;
  responsavel: string;
  pessoaId: string | null;
  criadaEm: string;
  versao: number;
  beneficioDefinido: boolean;
  atividades: Atividade[];
  propostas: PropostaAdesao[];
}

export interface AgendaItem {
  oportunidadeId: string;
  nome: string;
  telefone: string | null;
  email: string | null;
  responsavel: string;
  atividade: Atividade;
}

export interface AssuntoAtendimento {
  id: string;
  nome: string;
  prazoDias: number;
  ativo: boolean;
  versao: number;
}

export interface AtendimentoResumo {
  id: string;
  protocolo: string;
  /** Nulo quando a pessoa atendida não tem cadastro. */
  pessoaId: string | null;
  nome: string;
  assunto: string;
  tipo: string;
  situacao: string;
  resultado: string | null;
  responsavel: string;
  recebidoEm: string;
  prazo: string;
  atrasado: boolean;
  dataConclusao: string | null;
}

export interface Atendimento extends AtendimentoResumo {
  representante: string | null;
  email: string | null;
  telefone: string | null;
  planoId: string | null;
  plano: string | null;
  patrocinador: string | null;
  canal: string;
  assuntoId: string;
  descricao: string;
  /** Data máxima permitida pela norma; nula quando não há limite. */
  limitePrazo: string | null;
  resposta: string | null;
  criadoPor: string;
  criadoEm: string;
  versao: number;
  andamentos: { tipo: string; descricao: string; autor: string; momento: string }[];
}

export interface PainelAtendimento {
  pendentes: number;
  atrasados: number;
  vencemEmBreve: number;
  concluidos: number;
  concluidosNoPrazo: number;
  assuntos: { assuntoId: string; assunto: string; pendentes: number; atrasados: number; vencemEmBreve: number }[];
}

export interface RegraCobranca {
  planoId: string;
  diaVencimento: number;
  mesSeguinte: boolean;
  multaPercentual: number;
  jurosMensal: number;
  diasNotificacao: number;
  diasRegularizacao: number;
  versao: number;
}

/** Partes do valor cobrado, em reais. */
export interface Composicao {
  contribuicaoParticipante: number;
  contribuicaoPatronal: number;
  contribuicaoExtraordinaria: number;
  custeioAdministrativo: number;
}

/** As competências têm o formato AAAA-MM. */
export interface CobrancaProgramada {
  id: string;
  pessoaId: string;
  planoId: string;
  plano: string;
  patrocinadorId: string;
  patrocinador: string;
  composicao: Composicao;
  valor: number;
  inicio: string;
  fim: string | null;
  versao: number;
}

export interface GeracaoCobrancas {
  simulada: boolean;
  competencia: string;
  vencimento: string;
  quantidade: number;
  valor: number;
  existentes: number;
  semInscricao: number;
}

export interface CobrancaResumo {
  id: string;
  numero: number;
  /** Nulo quando quem deve é o patrocinador. */
  pessoaId: string | null;
  nome: string;
  plano: string;
  competencia: string;
  valor: number;
  vencimento: string;
  situacao: string;
  /** Valor não pago, sem multa nem juros. */
  saldo: number;
  vencida: boolean;
  notificadaEm: string | null;
}

export interface Recebimento {
  id: string;
  data: string;
  valor: number;
  meio: string;
  identificacao: string | null;
  /** A divisão é nula nos recebimentos estornados. */
  principal: number | null;
  multa: number | null;
  juros: number | null;
  registradoPor: string;
  estornado: boolean;
}

export interface Cobranca extends CobrancaResumo {
  programada: boolean;
  patrocinador: string;
  composicao: Composicao;
  atualizacao: number;
  descricao: string | null;
  limitePagamento: string;
  multaPercentual: number;
  jurosMensal: number;
  dataQuitacao: string | null;
  notificarEm: string;
  regularizarAte: string | null;
  /** Valor para quitar hoje; nulo quando não há o que pagar. */
  devido: { principal: number; multa: number; juros: number; total: number } | null;
  criadaPor: string;
  criadaEm: string;
  versao: number;
  recebimentos: Recebimento[];
  andamentos: { tipo: string; descricao: string; autor: string; momento: string }[];
}

export interface TotalCobranca {
  quantidade: number;
  saldo: number;
}

export interface PainelCobranca {
  aVencer: TotalCobranca;
  vencidas: TotalCobranca;
  ate30Dias: TotalCobranca;
  ate60Dias: TotalCobranca;
  ate90Dias: TotalCobranca;
  acima90Dias: TotalCobranca;
  aNotificar: number;
  recebidoNoMes: number;
}

export interface Devedor {
  pessoaId: string | null;
  nome: string;
  planoId: string;
  plano: string;
  patrocinadorId: string;
  patrocinador: string;
  quantidade: number;
  saldo: number;
  vencidaDesde: string;
  semNotificacao: number;
  regularizacaoVencida: number;
}
