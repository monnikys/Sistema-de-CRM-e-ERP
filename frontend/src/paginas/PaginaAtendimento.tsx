import { useState, type ComponentProps } from 'react';
import { Link, useParams } from 'react-router';
import { useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { AssuntoAtendimento, Atendimento } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import {
  CANAIS,
  formatarData,
  formatarMomento,
  RESULTADOS_ATENDIMENTO,
  SITUACOES_ATENDIMENTO,
  TIPOS_ANDAMENTO,
  TIPOS_ATENDIMENTO,
} from '../formatos';
import { usePermissoes } from '../sessao/contexto';
import { AVISO_LGPD } from './avisos';

type Edicao =
  | 'contato'
  | 'anotacao'
  | 'encaminhamento'
  | 'espera'
  | 'classificacao'
  | 'prazo'
  | 'conclusao'
  | 'reabertura';

/** Ficha do atendimento: pedido, prazo, resposta e histórico. */
export function PaginaAtendimento() {
  const caminho = `/api/atendimentos/${useParams().id}`;
  const { chamar } = useApi();
  const { editarCadastros, verAuditoria } = usePermissoes();
  const { dados: atendimento, erro, definirDados } = useConsulta<Atendimento>(caminho);
  const { dados: assuntos, erro: erroAssuntos } = useConsulta<AssuntoAtendimento[]>('/api/atendimentos/assuntos');
  const [edicao, setEdicao] = useState<Edicao | null>(null);

  if (!atendimento || !assuntos) {
    return <Aguarde erro={erro ?? erroAssuntos} />;
  }

  const { situacao, versao } = atendimento;
  const pendente = situacao !== 'CONCLUIDO';
  const aguardando = situacao === 'AGUARDANDO';

  /** Grava com a versão lida; a API sempre devolve o atendimento atualizado. */
  async function gravar(metodo: 'POST' | 'PUT', complemento: string, corpo: object) {
    definirDados(await chamar<Atendimento>(metodo, `${caminho}/${complemento}`, { ...corpo, versao }));
    setEdicao(null);
  }

  const motivo = { nome: 'motivo', rotulo: 'Motivo', tipo: 'textarea' as const };
  const formularios: Record<Edicao, () => Omit<ComponentProps<typeof Formulario>, 'aoCancelar'>> = {
    contato: () => ({
      titulo: 'Registrar contato com a pessoa',
      campos: [{ nome: 'descricao', rotulo: 'O que foi tratado', tipo: 'textarea', dica: AVISO_LGPD }],
      aoEnviar: (valores) => gravar('POST', 'andamentos', { ...valores, contato: true }),
    }),
    anotacao: () => ({
      titulo: 'Incluir anotação interna',
      campos: [
        {
          nome: 'descricao',
          rotulo: 'Anotação',
          tipo: 'textarea',
          dica: `${AVISO_LGPD} A anotação aparece no relatório de dados do titular.`,
        },
      ],
      aoEnviar: (valores) => gravar('POST', 'andamentos', { ...valores, contato: false }),
    }),
    encaminhamento: () => ({
      titulo: 'Encaminhar atendimento',
      rotuloEnvio: 'Encaminhar',
      campos: [{ nome: 'responsavel', rotulo: 'Novo responsável', dica: 'Nome de usuário, como em maria.silva.' }, motivo],
      aoEnviar: (valores) => gravar('PUT', 'encaminhamento', valores),
    }),
    espera: () => ({
      titulo: aguardando ? 'Retomar atendimento' : 'Aguardar a pessoa',
      campos: [{ ...motivo, dica: aguardando ? undefined : 'O prazo continua correndo durante a espera.' }],
      aoEnviar: (valores) => gravar('PUT', 'espera', { ...valores, aguardando: !aguardando }),
    }),
    classificacao: () => ({
      titulo: 'Corrigir classificação',
      campos: [
        { nome: 'tipo', rotulo: 'Tipo', opcoes: TIPOS_ATENDIMENTO },
        {
          nome: 'assuntoId',
          rotulo: 'Assunto',
          opcoes: Object.fromEntries(
            assuntos
              .filter(({ id, ativo }) => ativo || id === atendimento.assuntoId)
              .map(({ id, nome }) => [id, nome]),
          ),
          dica: 'O prazo será recalculado.',
        },
      ],
      inicial: { tipo: atendimento.tipo, assuntoId: atendimento.assuntoId },
      aoEnviar: (valores) => gravar('PUT', 'classificacao', valores),
    }),
    prazo: () => ({
      titulo: 'Alterar prazo',
      campos: [
        {
          nome: 'prazo',
          rotulo: 'Novo prazo',
          tipo: 'date',
          dica: atendimento.limitePrazo
            ? `Pedido de informação: no máximo ${formatarData(atendimento.limitePrazo)}.`
            : undefined,
        },
        motivo,
      ],
      inicial: { prazo: atendimento.prazo },
      aoEnviar: (valores) => gravar('PUT', 'prazo', valores),
    }),
    conclusao: () => ({
      titulo: 'Concluir atendimento',
      rotuloEnvio: 'Concluir',
      campos: [
        { nome: 'resultado', rotulo: 'Resultado', opcoes: RESULTADOS_ATENDIMENTO },
        {
          nome: 'resposta',
          rotulo: 'Resposta dada à pessoa',
          tipo: 'textarea',
          dica: 'Ao negar uma informação, cite o motivo previsto na norma e avise que cabe pedido de reconsideração.',
        },
      ],
      aoEnviar: (valores) => gravar('PUT', 'conclusao', valores),
    }),
    reabertura: () => ({
      titulo: 'Reabrir atendimento',
      rotuloEnvio: 'Reabrir',
      campos: [{ ...motivo, dica: 'O protocolo é mantido e um novo prazo começa hoje.' }],
      aoEnviar: (valores) => gravar('PUT', 'reabertura', valores),
    }),
  };

  if (edicao) {
    return <Formulario {...formularios[edicao]()} key={edicao} aoCancelar={() => setEdicao(null)} />;
  }

  const botao = (rotulo: string, nova: Edicao, classe: string | undefined = 'secundario') => (
    <button type="button" className={classe} onClick={() => setEdicao(nova)}>
      {rotulo}
    </button>
  );

  return (
    <>
      <Link to="/atendimento">Voltar aos atendimentos</Link>
      <div className="titulo">
        <h1>Protocolo {atendimento.protocolo}</h1>
        {pendente ? (
          <button type="button" onClick={() => setEdicao('conclusao')}>
            Concluir
          </button>
        ) : (
          botao('Reabrir', 'reabertura')
        )}
      </div>
      <dl>
        <dt>Pessoa</dt>
        <dd>
          {atendimento.pessoaId ? (
            <Link to={`/participantes/${atendimento.pessoaId}`}>{atendimento.nome}</Link>
          ) : (
            `${atendimento.nome} (sem cadastro)`
          )}
        </dd>
        {atendimento.representante && (
          <>
            <dt>Representante</dt>
            <dd>{atendimento.representante}</dd>
          </>
        )}
        <dt>Contato para resposta</dt>
        <dd>{[atendimento.telefone, atendimento.email].filter(Boolean).join(', ') || 'Não informado'}</dd>
        <dt>Plano</dt>
        <dd>{atendimento.plano ? `${atendimento.plano} (${atendimento.patrocinador})` : 'Assunto geral'}</dd>
        <dt>Tipo e assunto</dt>
        <dd>
          {TIPOS_ATENDIMENTO[atendimento.tipo]}: {atendimento.assunto}
        </dd>
        <dt>Descrição</dt>
        <dd className="texto">{atendimento.descricao}</dd>
        <dt>Situação</dt>
        <dd>
          <strong>{SITUACOES_ATENDIMENTO[situacao]}</strong>
          {atendimento.resultado &&
            ` em ${formatarData(atendimento.dataConclusao)}: ${RESULTADOS_ATENDIMENTO[atendimento.resultado].toLowerCase()}`}
        </dd>
        <dt>Prazo</dt>
        <dd className={atendimento.atrasado ? 'erro' : undefined}>
          {formatarData(atendimento.prazo)}
          {atendimento.atrasado && ' (atrasado)'}
        </dd>
        {atendimento.resposta && (
          <>
            <dt>Resposta</dt>
            <dd className="texto">{atendimento.resposta}</dd>
          </>
        )}
        <dt>Responsável</dt>
        <dd>{atendimento.responsavel}</dd>
        <dt>Recebido em</dt>
        <dd>
          {formatarData(atendimento.recebidoEm)}, canal: {CANAIS[atendimento.canal].toLowerCase()}
        </dd>
        <dt>Registrado por</dt>
        <dd>
          {atendimento.criadoPor}, {formatarMomento(atendimento.criadoEm)}
        </dd>
      </dl>
      <div className="acoes">
        {pendente && (
          <>
            {botao(aguardando ? 'Retomar' : 'Aguardar a pessoa', 'espera')}
            {botao('Encaminhar', 'encaminhamento')}
            {botao('Corrigir classificação', 'classificacao')}
            {editarCadastros && botao('Alterar prazo', 'prazo')}
          </>
        )}
        {verAuditoria && (
          <Link to={`/auditoria?titularId=${atendimento.pessoaId ?? atendimento.id}`}>Quem acessou estes dados</Link>
        )}
      </div>
      <section>
        <div className="titulo">
          <h2>Histórico</h2>
          {pendente && (
            <div className="acoes">
              {botao('Registrar contato', 'contato')}
              {botao('Incluir anotação', 'anotacao')}
            </div>
          )}
        </div>
        <Tabela
          colunas={['Data', 'Andamento', 'Descrição', 'Usuário']}
          vazio="Nenhum andamento desde o registro."
          linhas={atendimento.andamentos.toReversed().map((andamento, posicao) => ({
            id: String(posicao),
            celulas: [
              formatarMomento(andamento.momento),
              TIPOS_ANDAMENTO[andamento.tipo],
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
