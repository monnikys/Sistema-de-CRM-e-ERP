import { useState, type ComponentProps } from 'react';
import { Link, useParams } from 'react-router';
import { useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Cobranca, Composicao, Recebimento } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import {
  formatarCompetencia,
  formatarData,
  formatarMomento,
  formatarPercentual,
  formatarReais,
  hoje,
  MEIOS_RECEBIMENTO,
  SITUACOES_COBRANCA,
  TIPOS_ANDAMENTO_COBRANCA,
} from '../formatos';
import { usePermissoes } from '../sessao/contexto';
import { AVISO_LGPD } from './avisos';
import { PARTES } from './camposCobranca';

type Edicao =
  | { tipo: 'recebimento' | 'contato' | 'notificacao' | 'atualizacao' | 'cancelamento' }
  | { tipo: 'estorno'; recebimento: Recebimento };

/** Ficha da cobrança: valores, encargos, recebimentos e histórico. */
export function PaginaCobranca() {
  const caminho = `/api/cobrancas/${useParams().id}`;
  const { chamar } = useApi();
  const { editarCadastros, verAuditoria } = usePermissoes();
  const { dados: cobranca, erro, definirDados } = useConsulta<Cobranca>(caminho);
  const [edicao, setEdicao] = useState<Edicao | null>(null);

  if (!cobranca) {
    return <Aguarde erro={erro} />;
  }

  const { versao, devido, vencida } = cobranca;
  const aberta = cobranca.situacao === 'ABERTA';
  const temRecebimento = cobranca.recebimentos.some(({ estornado }) => !estornado);

  /** Grava com a versão lida; a API sempre devolve a cobrança atualizada. */
  async function gravar(metodo: 'POST' | 'PUT', complemento: string, corpo: object) {
    definirDados(await chamar<Cobranca>(metodo, `${caminho}/${complemento}`, { ...corpo, versao }));
    setEdicao(null);
  }

  const motivo = { nome: 'motivo', rotulo: 'Motivo', tipo: 'textarea' as const };

  function formulario(atual: Edicao): Omit<ComponentProps<typeof Formulario>, 'aoCancelar'> {
    switch (atual.tipo) {
      case 'recebimento':
        return {
          titulo: 'Registrar recebimento',
          campos: [
            { nome: 'data', rotulo: 'Data do pagamento', tipo: 'date', dica: 'Os encargos são calculados até esta data.' },
            {
              nome: 'valor',
              rotulo: 'Valor recebido (R$)',
              tipo: 'number',
              dica: devido ? `Para quitar hoje: ${formatarReais(devido.total)}.` : undefined,
            },
            { nome: 'meio', rotulo: 'Meio de pagamento', opcoes: MEIOS_RECEBIMENTO },
            { nome: 'identificacao', rotulo: 'Documento no extrato do banco', opcional: true },
          ],
          inicial: { data: hoje(), valor: devido ? devido.total.toFixed(2) : '' },
          aoEnviar: (valores) => gravar('POST', 'recebimentos', valores),
        };
      case 'contato':
        return {
          titulo: 'Registrar contato',
          campos: [{ nome: 'descricao', rotulo: 'O que foi tratado', tipo: 'textarea', dica: AVISO_LGPD }],
          aoEnviar: (valores) => gravar('POST', 'contatos', valores),
        };
      case 'notificacao':
        return {
          titulo: 'Registrar notificação',
          campos: [
            {
              nome: 'data',
              rotulo: 'Data da notificação',
              tipo: 'date',
              dica: 'O prazo para regularizar conta desta data. A plataforma ainda não envia a notificação.',
            },
            { nome: 'descricao', rotulo: 'Como foi enviada', tipo: 'textarea', dica: 'Por exemplo, o código de rastreio da carta.' },
          ],
          inicial: { data: hoje() },
          aoEnviar: (valores) => gravar('PUT', 'notificacao', valores),
        };
      case 'atualizacao':
        return {
          titulo: 'Atualizar valor em atraso',
          campos: [
            {
              nome: 'valor',
              rotulo: 'Correção total (R$)',
              tipo: 'number',
              dica: 'Calcule pelo índice ou pela cota do plano. Substitui a correção anterior e entra na base da multa e dos juros.',
            },
            { ...motivo, rotulo: 'Memória do cálculo' },
          ],
          inicial: { valor: cobranca!.atualizacao ? String(cobranca!.atualizacao) : '' },
          aoEnviar: (valores) => gravar('PUT', 'atualizacao', valores),
        };
      case 'cancelamento':
        return {
          titulo: 'Cancelar cobrança',
          rotuloEnvio: 'Confirmar cancelamento',
          campos: [{ ...motivo, dica: 'O cancelamento não pode ser desfeito. Se preciso, emita outra cobrança.' }],
          aoEnviar: (valores) => gravar('PUT', 'cancelamento', valores),
        };
      case 'estorno':
        return {
          titulo: `Estornar recebimento de ${formatarReais(atual.recebimento.valor)}`,
          rotuloEnvio: 'Estornar',
          campos: [{ ...motivo, dica: 'Corrige um lançamento errado. Não devolve dinheiro a quem pagou.' }],
          aoEnviar: (valores) => gravar('PUT', `recebimentos/${atual.recebimento.id}/estorno`, valores),
        };
    }
  }

  if (edicao) {
    return <Formulario {...formulario(edicao)} key={edicao.tipo} aoCancelar={() => setEdicao(null)} />;
  }

  const botao = (rotulo: string, nova: Edicao) => (
    <button type="button" className="secundario" onClick={() => setEdicao(nova)}>
      {rotulo}
    </button>
  );
  const valores = [
    ...(Object.keys(PARTES) as (keyof Composicao)[]).map((parte) => ({ nome: PARTES[parte], valor: cobranca.composicao[parte] })),
    { nome: 'Atualização pelo atraso', valor: cobranca.atualizacao },
  ].filter(({ valor }) => valor > 0);

  return (
    <>
      <Link to="/cobranca">Voltar às cobranças</Link>
      <div className="titulo">
        <h1>Cobrança {cobranca.numero}</h1>
        {aberta && editarCadastros && (
          <button type="button" onClick={() => setEdicao({ tipo: 'recebimento' })}>
            Registrar recebimento
          </button>
        )}
      </div>
      <dl>
        <dt>Quem deve</dt>
        <dd>
          {cobranca.pessoaId ? (
            <Link to={`/participantes/${cobranca.pessoaId}`}>{cobranca.nome}</Link>
          ) : (
            `${cobranca.nome} (patrocinador)`
          )}
        </dd>
        <dt>Plano</dt>
        <dd>{cobranca.pessoaId ? `${cobranca.plano} (${cobranca.patrocinador})` : cobranca.plano}</dd>
        <dt>Competência</dt>
        <dd>
          {formatarCompetencia(cobranca.competencia)}
          {cobranca.programada ? ', cobrança mensal' : ', cobrança avulsa'}
        </dd>
        <dt>Vencimento</dt>
        <dd className={vencida ? 'erro' : undefined}>
          {formatarData(cobranca.vencimento)}
          {cobranca.limitePagamento !== cobranca.vencimento &&
            `, com pagamento sem encargos até ${formatarData(cobranca.limitePagamento)}`}
          {vencida && ' (vencida)'}
        </dd>
        <dt>Valor</dt>
        <dd>
          <strong>{formatarReais(cobranca.valor)}</strong>
          {valores.map(({ nome, valor }) => (
            <div key={nome}>
              {nome}: {formatarReais(valor)}
            </div>
          ))}
        </dd>
        <dt>Situação</dt>
        <dd>
          <strong>{SITUACOES_COBRANCA[cobranca.situacao]}</strong>
          {cobranca.dataQuitacao && ` em ${formatarData(cobranca.dataQuitacao)}`}
        </dd>
        {devido && (
          <>
            <dt>Para quitar hoje</dt>
            <dd>
              <strong>{formatarReais(devido.total)}</strong>
              {devido.multa + devido.juros > 0 &&
                ` (${formatarReais(devido.principal)}, mais multa de ${formatarReais(devido.multa)} e juros de ${formatarReais(devido.juros)})`}
            </dd>
          </>
        )}
        <dt>Encargos por atraso</dt>
        <dd>
          Multa de {formatarPercentual(cobranca.multaPercentual)} e juros de {formatarPercentual(cobranca.jurosMensal)}{' '}
          ao mês
        </dd>
        {(aberta || cobranca.notificadaEm) && (
          <>
            <dt>Notificação</dt>
            <dd>
              {cobranca.notificadaEm
                ? `Feita em ${formatarData(cobranca.notificadaEm)}, com prazo até ${formatarData(cobranca.regularizarAte)}`
                : `Prevista para ${formatarData(cobranca.notificarEm)}, se não houver pagamento`}
            </dd>
          </>
        )}
        {cobranca.descricao && (
          <>
            <dt>Descrição</dt>
            <dd className="texto">{cobranca.descricao}</dd>
          </>
        )}
        <dt>Emitida por</dt>
        <dd>
          {cobranca.criadaPor}, {formatarMomento(cobranca.criadaEm)}
        </dd>
      </dl>
      <div className="acoes">
        {aberta && editarCadastros && (
          <>
            {vencida && botao('Registrar notificação', { tipo: 'notificacao' })}
            {vencida && !temRecebimento && botao('Atualizar valor', { tipo: 'atualizacao' })}
            {!temRecebimento && botao('Cancelar cobrança', { tipo: 'cancelamento' })}
          </>
        )}
        {verAuditoria && cobranca.pessoaId && (
          <Link to={`/auditoria?titularId=${cobranca.pessoaId}`}>Quem acessou estes dados</Link>
        )}
      </div>
      <section>
        <div className="titulo">
          <h2>Recebimentos</h2>
        </div>
        <Tabela
          colunas={['Data', 'Valor', 'Distribuição', 'Meio', 'Documento', 'Usuário', ...(editarCadastros ? ['Ações'] : [])]}
          vazio="Nenhum recebimento."
          linhas={cobranca.recebimentos.map((item) => ({
            id: item.id,
            celulas: [
              formatarData(item.data),
              formatarReais(item.valor),
              item.estornado
                ? 'Estornado'
                : `Valor ${formatarReais(item.principal ?? 0)}, multa ${formatarReais(item.multa ?? 0)}, juros ${formatarReais(item.juros ?? 0)}`,
              MEIOS_RECEBIMENTO[item.meio],
              item.identificacao,
              item.registradoPor,
              ...(editarCadastros
                ? [
                    !item.estornado && (
                      <button
                        key="estornar"
                        type="button"
                        className="discreto"
                        onClick={() => setEdicao({ tipo: 'estorno', recebimento: item })}
                      >
                        Estornar
                      </button>
                    ),
                  ]
                : []),
            ],
          }))}
        />
      </section>
      <section>
        <div className="titulo">
          <h2>Histórico</h2>
          {aberta && botao('Registrar contato', { tipo: 'contato' })}
        </div>
        <Tabela
          colunas={['Data', 'Andamento', 'Descrição', 'Usuário']}
          vazio="Nenhum andamento desde a emissão."
          linhas={cobranca.andamentos.toReversed().map((andamento, posicao) => ({
            id: String(posicao),
            celulas: [
              formatarMomento(andamento.momento),
              TIPOS_ANDAMENTO_COBRANCA[andamento.tipo],
              <span key="descricao" className="texto">
                {andamento.descricao}
              </span>,
              andamento.autor,
            ],
          }))}
        />
      </section>
    </>
  );
}
