import type { Composicao } from '../api/tipos';
import type { Campo, Valores } from '../componentes/Formulario';

/** Partes do valor cobrado, na ordem de exibição. */
export const PARTES: Record<keyof Composicao, string> = {
  contribuicaoParticipante: 'Contribuição do participante',
  contribuicaoPatronal: 'Contribuição patronal',
  contribuicaoExtraordinaria: 'Contribuição extraordinária',
  custeioAdministrativo: 'Custeio administrativo',
};

const partes = Object.entries(PARTES) as [keyof Composicao, string][];

/** O nome do campo repete o caminho usado pela API, para que os erros apareçam no lugar certo. */
export const CAMPOS_COMPOSICAO: Campo[] = partes.map(([parte, rotulo]) => ({
  nome: `composicao.${parte}`,
  rotulo: `${rotulo} (R$)`,
  tipo: 'number',
  opcional: true,
}));

export function composicaoInicial(composicao?: Composicao): Valores {
  return Object.fromEntries(
    partes.map(([parte]) => [`composicao.${parte}`, composicao?.[parte] ? String(composicao[parte]) : '']),
  );
}

/** Separa a composição dos demais valores do formulário; uma parte em branco vale zero. */
export function comComposicao(valores: Record<string, string | null>) {
  const demais = Object.fromEntries(Object.entries(valores).filter(([nome]) => !nome.startsWith('composicao.')));
  const composicao = Object.fromEntries(partes.map(([parte]) => [parte, valores[`composicao.${parte}`] ?? '0']));
  return { ...demais, composicao };
}
