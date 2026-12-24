/** Nomes exibidos para os códigos devolvidos pela API. */
export const PERFIS: Record<string, string> = {
  administrador: 'Administrador',
  gestor: 'Gestor',
  atendente: 'Atendente',
  auditor: 'Auditor',
  encarregado: 'Encarregado de dados',
  'rh-patrocinador': 'RH do patrocinador',
};

export const MODALIDADES: Record<string, string> = {
  BD: 'Benefício definido (BD)',
  CD: 'Contribuição definida (CD)',
  CV: 'Contribuição variável (CV)',
};

export const SITUACOES_PLANO: Record<string, string> = {
  ATIVO: 'Ativo',
  FECHADO_A_NOVAS_ADESOES: 'Fechado a novas adesões',
  EM_EXTINCAO: 'Em extinção',
};

export const TIPOS_PATROCINADOR: Record<string, string> = {
  PATROCINADOR: 'Patrocinador',
  INSTITUIDOR: 'Instituidor',
};

export const SITUACOES_INSCRICAO: Record<string, string> = {
  ATIVO: 'Ativo',
  AUTOPATROCINADO: 'Autopatrocinado',
  BPD: 'Benefício proporcional diferido (BPD)',
  ASSISTIDO: 'Assistido',
  DESLIGADO: 'Desligado',
};

export const ACOES_AUDITORIA: Record<string, string> = {
  CONSULTA: 'Consulta',
  INCLUSAO: 'Inclusão',
  ALTERACAO: 'Alteração',
  EXCLUSAO: 'Exclusão',
  IMPORTACAO: 'Importação',
  ACESSO_NEGADO: 'Acesso negado',
};

export const RECURSOS_AUDITORIA: Record<string, string> = {
  api: 'Sistema',
  'assunto-atendimento': 'Assunto de atendimento',
  atendimento: 'Atendimento',
  atividade: 'Contato de adesão',
  auditoria: 'Trilha de auditoria',
  autorizacao: 'Autorização de acesso',
  carga: 'Carga de participantes',
  cobranca: 'Cobrança',
  'cobranca-programada': 'Cobrança mensal programada',
  entidade: 'Entidade',
  inadimplencia: 'Inadimplência',
  inscricao: 'Inscrição',
  oportunidade: 'Oportunidade de adesão',
  participante: 'Participante',
  patrocinador: 'Patrocinador',
  'pedido-titular': 'Pedido de titular',
  plano: 'Plano',
  'proposta-adesao': 'Proposta de adesão',
  'regra-cobranca': 'Regra de cobrança',
  'relatorio-titular': 'Relatório do titular',
  tratamento: 'Tratamento de dados',
};

export const SITUACOES_CARGA: Record<string, string> = {
  PROCESSANDO: 'Em processamento',
  CONCLUIDA: 'Concluída',
  INTERROMPIDA: 'Interrompida',
};

export const BASES_LEGAIS: Record<string, string> = {
  CONSENTIMENTO: 'Consentimento',
  OBRIGACAO_LEGAL: 'Obrigação legal ou regulatória',
  POLITICA_PUBLICA: 'Política pública',
  ESTUDO_POR_ORGAO_DE_PESQUISA: 'Estudo por órgão de pesquisa',
  EXECUCAO_DE_CONTRATO: 'Execução de contrato',
  EXERCICIO_DE_DIREITOS: 'Exercício de direitos em processo',
  PROTECAO_DA_VIDA: 'Proteção da vida',
  TUTELA_DA_SAUDE: 'Tutela da saúde',
  LEGITIMO_INTERESSE: 'Legítimo interesse',
  PROTECAO_DO_CREDITO: 'Proteção do crédito',
};

export const TIPOS_PEDIDO: Record<string, string> = {
  CONFIRMACAO_OU_ACESSO: 'Confirmação ou acesso aos dados',
  CORRECAO: 'Correção',
  ANONIMIZACAO_BLOQUEIO_OU_ELIMINACAO: 'Anonimização, bloqueio ou eliminação',
  PORTABILIDADE: 'Portabilidade',
  INFORMACAO_DE_COMPARTILHAMENTO: 'Informação sobre compartilhamento',
  INFORMACAO_SOBRE_CONSENTIMENTO: 'Informação sobre não consentir',
  REVOGACAO_DO_CONSENTIMENTO: 'Revogação do consentimento',
};

export const SITUACOES_PEDIDO: Record<string, string> = {
  ABERTO: 'Aberto',
  EM_ANALISE: 'Em análise',
  ATENDIDO: 'Atendido',
  RECUSADO: 'Recusado',
};

export const ETAPAS: Record<string, string> = {
  NOVA: 'Nova',
  CONTATADA: 'Contatada',
  INTERESSADA: 'Interessada',
  EM_PROPOSTA: 'Em proposta',
  ADERIU: 'Aderiu',
  PERDIDA: 'Perdida',
};

export const ORIGENS: Record<string, string> = {
  INDICACAO_DO_PATROCINADOR: 'Indicação do patrocinador',
  INICIATIVA_PROPRIA: 'Procurou o fundo',
  EVENTO: 'Evento ou palestra',
  CAMPANHA: 'Campanha',
  INDICACAO_DE_PARTICIPANTE: 'Indicação de participante',
  OUTRA: 'Outra',
};

export const MOTIVOS_PERDA: Record<string, string> = {
  SEM_INTERESSE: 'Sem interesse',
  SEM_ORCAMENTO: 'Sem espaço no orçamento',
  POSSUI_OUTRO_PLANO: 'Já possui outro plano',
  NAO_ELEGIVEL: 'Não elegível',
  SEM_RETORNO: 'Não deu retorno',
  NAO_QUER_CONTATO: 'Não quer ser contatada',
  OUTRO: 'Outro',
};

export const TIPOS_ATIVIDADE: Record<string, string> = {
  LIGACAO: 'Ligação',
  EMAIL: 'E-mail',
  MENSAGEM: 'Mensagem',
  REUNIAO: 'Reunião',
  TAREFA: 'Tarefa',
};

export const SITUACOES_PROPOSTA: Record<string, string> = {
  EM_PREENCHIMENTO: 'Em preenchimento',
  EM_ANALISE: 'Em análise',
  APROVADA: 'Aprovada',
  RECUSADA: 'Recusada',
  CANCELADA: 'Cancelada',
};

export const REGIMES_TRIBUTARIOS: Record<string, string> = {
  PROGRESSIVO: 'Progressivo',
  REGRESSIVO: 'Regressivo',
};

export const TIPOS_ATENDIMENTO: Record<string, string> = {
  SOLICITACAO: 'Solicitação',
  INFORMACAO: 'Pedido de informação',
  RECLAMACAO: 'Reclamação',
  SUGESTAO: 'Sugestão',
  ELOGIO: 'Elogio',
};

export const CANAIS: Record<string, string> = {
  TELEFONE: 'Telefone',
  EMAIL: 'E-mail',
  MENSAGEM: 'Mensagem',
  PRESENCIAL: 'Presencial',
  SITE: 'Site',
  CARTA: 'Carta',
};

export const SITUACOES_ATENDIMENTO: Record<string, string> = {
  ABERTO: 'Em aberto',
  AGUARDANDO: 'Aguardando a pessoa',
  CONCLUIDO: 'Concluído',
};

export const RESULTADOS_ATENDIMENTO: Record<string, string> = {
  ATENDIDO: 'Atendido',
  NEGADO: 'Negado',
  CANCELADO: 'Cancelado',
};

export const TIPOS_ANDAMENTO: Record<string, string> = {
  ANOTACAO: 'Anotação interna',
  CONTATO: 'Contato com a pessoa',
  ENCAMINHAMENTO: 'Encaminhamento',
  ESPERA: 'Passou a aguardar a pessoa',
  RETOMADA: 'Retomada',
  CLASSIFICACAO: 'Nova classificação',
  PRAZO: 'Novo prazo',
  CONCLUSAO: 'Conclusão',
  REABERTURA: 'Reabertura',
};

export const SITUACOES_COBRANCA: Record<string, string> = {
  ABERTA: 'Em aberto',
  PAGA: 'Paga',
  CANCELADA: 'Cancelada',
};

export const MEIOS_RECEBIMENTO: Record<string, string> = {
  BOLETO: 'Boleto',
  PIX: 'Pix',
  DEBITO_EM_CONTA: 'Débito em conta',
  TRANSFERENCIA: 'Transferência',
};

export const TIPOS_ANDAMENTO_COBRANCA: Record<string, string> = {
  CONTATO: 'Contato',
  NOTIFICACAO: 'Notificação',
  ATUALIZACAO: 'Atualização do valor',
  RECEBIMENTO: 'Recebimento',
  ESTORNO: 'Estorno de recebimento',
  CANCELAMENTO: 'Cancelamento',
};

/** Data e hora no fuso de Brasília, o mesmo usado pelo backend. */
export function formatarMomento(momento: string): string {
  return new Date(momento).toLocaleString('pt-BR', { timeZone: 'America/Sao_Paulo' });
}

export function formatarCnpj(cnpj: string): string {
  return cnpj.replace(/^(.{2})(.{3})(.{3})(.{4})(.{2})$/, '$1.$2.$3/$4-$5');
}

export function formatarCnpb(cnpb: string): string {
  return cnpb.replace(/^(.{4})(.{4})(.{2})$/, '$1.$2-$3');
}

/** Converte uma data no formato AAAA-MM-DD, sem passar pelo fuso horário do navegador. */
export function formatarData(data: string | null): string {
  return data ? data.split('-').reverse().join('/') : '';
}

/** Data de hoje no fuso de Brasília, no formato AAAA-MM-DD usado pelos campos de data. */
export function hoje(): string {
  return new Date().toLocaleDateString('sv-SE', { timeZone: 'America/Sao_Paulo' });
}

export function formatarPercentual(valor: number): string {
  return `${valor.toLocaleString('pt-BR')}%`;
}

export function formatarDias(dias: number): string {
  return dias === 1 ? '1 dia' : `${dias} dias`;
}

export function formatarReais(valor: number): string {
  return valor.toLocaleString('pt-BR', { style: 'currency', currency: 'BRL' });
}

/** Converte uma competência no formato AAAA-MM. */
export function formatarCompetencia(competencia: string): string {
  return competencia.split('-').reverse().join('/');
}
