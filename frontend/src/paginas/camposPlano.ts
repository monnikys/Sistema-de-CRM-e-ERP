import type { Campo } from '../componentes/Formulario';
import { MODALIDADES, SITUACOES_PLANO } from '../formatos';

export const CAMPOS_PLANO: Campo[] = [
  { nome: 'nome', rotulo: 'Nome do plano' },
  { nome: 'cnpb', rotulo: 'CNPB', dica: 'Formato 0000.0000-00' },
  { nome: 'modalidade', rotulo: 'Modalidade', opcoes: MODALIDADES },
  { nome: 'dataInicio', rotulo: 'Início do plano', tipo: 'date' },
  { nome: 'situacao', rotulo: 'Situação', opcoes: SITUACOES_PLANO },
  {
    nome: 'dataFechamento',
    rotulo: 'Fechado a novas adesões em',
    tipo: 'date',
    visivel: ({ situacao }) => situacao !== '' && situacao !== 'ATIVO',
  },
];
