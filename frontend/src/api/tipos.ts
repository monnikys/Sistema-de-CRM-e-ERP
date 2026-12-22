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
  tratamentos: Tratamento[];
}
