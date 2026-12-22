/** Nomes exibidos para os códigos devolvidos pela API. */
export const PERFIS: Record<string, string> = {
  administrador: 'Administrador',
  gestor: 'Gestor',
  atendente: 'Atendente',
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
