import { Link } from 'react-router';
import type { CobrancaResumo } from '../api/tipos';
import { formatarCompetencia, formatarData, formatarReais, SITUACOES_COBRANCA } from '../formatos';
import { Tabela } from './Tabela';

interface Propriedades {
  cobrancas: CobrancaResumo[];
  vazio: string;
  mostrarDevedor?: boolean;
}

export function TabelaCobrancas({ cobrancas, vazio, mostrarDevedor = false }: Propriedades) {
  return (
    <Tabela
      colunas={[
        'Número',
        ...(mostrarDevedor ? ['Quem deve'] : []),
        'Plano',
        'Competência',
        'Vencimento',
        'Valor',
        'A pagar',
        'Situação',
      ]}
      vazio={vazio}
      linhas={cobrancas.map((cobranca) => ({
        id: cobranca.id,
        celulas: [
          <Link key="numero" to={`/cobranca/${cobranca.id}`}>
            {cobranca.numero}
          </Link>,
          ...(mostrarDevedor ? [cobranca.pessoaId ? cobranca.nome : `${cobranca.nome} (patrocinador)`] : []),
          cobranca.plano,
          formatarCompetencia(cobranca.competencia),
          formatarData(cobranca.vencimento),
          formatarReais(cobranca.valor),
          formatarReais(cobranca.saldo),
          <span key="situacao" className={cobranca.vencida ? 'erro' : undefined}>
            {cobranca.vencida ? 'Vencida' : SITUACOES_COBRANCA[cobranca.situacao]}
            {cobranca.vencida && cobranca.notificadaEm && ', notificada'}
          </span>,
        ],
      }))}
    />
  );
}
