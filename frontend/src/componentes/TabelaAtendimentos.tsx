import { Link } from 'react-router';
import type { AtendimentoResumo } from '../api/tipos';
import { formatarData, RESULTADOS_ATENDIMENTO, SITUACOES_ATENDIMENTO, TIPOS_ATENDIMENTO } from '../formatos';
import { Tabela } from './Tabela';

interface Propriedades {
  atendimentos: AtendimentoResumo[];
  vazio: string;
  /** Na ficha da pessoa, o nome seria repetido em todas as linhas. */
  mostrarPessoa?: boolean;
}

export function TabelaAtendimentos({ atendimentos, vazio, mostrarPessoa = false }: Propriedades) {
  return (
    <Tabela
      colunas={['Protocolo', ...(mostrarPessoa ? ['Pessoa'] : []), 'Assunto', 'Prazo', 'Situação', 'Responsável']}
      vazio={vazio}
      linhas={atendimentos.map((item) => ({
        id: item.id,
        celulas: [
          <Link key="protocolo" to={`/atendimento/${item.id}`}>
            {item.protocolo}
          </Link>,
          ...(mostrarPessoa ? [item.nome] : []),
          `${item.assunto} (${TIPOS_ATENDIMENTO[item.tipo].toLowerCase()})`,
          <span key="prazo" className={item.atrasado ? 'erro' : undefined}>
            {formatarData(item.prazo)}
            {item.atrasado && ' (atrasado)'}
          </span>,
          item.resultado
            ? `${RESULTADOS_ATENDIMENTO[item.resultado]} em ${formatarData(item.dataConclusao)}`
            : SITUACOES_ATENDIMENTO[item.situacao],
          item.responsavel,
        ],
      }))}
    />
  );
}
