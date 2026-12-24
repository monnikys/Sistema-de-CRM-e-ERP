import type { Convenio } from '../api/tipos';
import type { Campo } from '../componentes/Formulario';
import { ORIGENS } from '../formatos';

/** Campos da oportunidade; os patrocinadores são os que têm convênio com o plano já escolhido. */
export function camposOportunidade(convenios: Convenio[]): Campo[] {
  return [
    { nome: 'nome', rotulo: 'Nome completo' },
    {
      nome: 'patrocinadorId',
      rotulo: 'Patrocinador ou instituidor',
      opcoes: Object.fromEntries(convenios.map(({ patrocinadorId, razaoSocial }) => [patrocinadorId, razaoSocial])),
    },
    { nome: 'email', rotulo: 'E-mail', tipo: 'email', opcional: true },
    { nome: 'telefone', rotulo: 'Telefone', tipo: 'tel', opcional: true },
    { nome: 'origem', rotulo: 'Origem', opcoes: ORIGENS },
    {
      nome: 'responsavel',
      rotulo: 'Responsável',
      opcional: true,
      dica: 'Usuário que fará o acompanhamento. Em branco, fica com você.',
    },
  ];
}
