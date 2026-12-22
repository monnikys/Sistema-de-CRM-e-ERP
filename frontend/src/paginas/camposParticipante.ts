import type { Campo } from '../componentes/Formulario';

export const CAMPOS_PARTICIPANTE: Campo[] = [
  { nome: 'nome', rotulo: 'Nome completo' },
  { nome: 'dataNascimento', rotulo: 'Data de nascimento', tipo: 'date' },
  { nome: 'email', rotulo: 'E-mail', tipo: 'email', opcional: true },
  { nome: 'telefone', rotulo: 'Telefone', tipo: 'tel', opcional: true },
];
