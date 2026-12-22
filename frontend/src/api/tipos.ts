export interface UsuarioAutenticado {
  login: string;
  nome: string | null;
  perfis: string[];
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
  versao: number;
  inscricoes: Inscricao[];
}

export interface Pagina<T> {
  itens: T[];
  numero: number;
  tamanho: number;
  total: number;
}
