import { useContext, useState } from 'react';
import { Link, useParams } from 'react-router';
import { mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Atividade, Oportunidade, Plano, PropostaAdesao } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario, type Campo } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import {
  ETAPAS,
  formatarData,
  formatarMomento,
  formatarPercentual,
  hoje,
  MOTIVOS_PERDA,
  ORIGENS,
  REGIMES_TRIBUTARIOS,
  SITUACOES_PROPOSTA,
  TIPOS_ATIVIDADE,
} from '../formatos';
import { ContextoSessao, usePermissoes } from '../sessao/contexto';
import { camposOportunidade } from './camposOportunidade';

const ETAPAS_MANUAIS = ['NOVA', 'CONTATADA', 'INTERESSADA', 'PERDIDA'];
const DECISOES = { APROVAR: 'Aprovar e inscrever', DEVOLVER: 'Devolver para correção', RECUSAR: 'Recusar' };
const AVISO_LGPD = 'Registre só o necessário. Não inclua dados de saúde nem opiniões sobre a pessoa.';

type Edicao =
  | { tipo: 'dados' | 'etapa' | 'contato' | 'agendamento' }
  | { tipo: 'conclusao'; atividade: Atividade }
  | { tipo: 'proposta'; atual?: PropostaAdesao }
  | { tipo: 'envio' | 'decisao' | 'cancelamento'; atual: PropostaAdesao };

/** Ficha de quem pode aderir a um plano: dados, contatos e propostas. */
export function PaginaOportunidade() {
  const caminho = `/api/adesao/oportunidades/${useParams().id}`;
  const { dados: oportunidade, erro, definirDados } = useConsulta<Oportunidade>(caminho);
  if (!oportunidade) {
    return <Aguarde erro={erro} />;
  }
  return <Ficha caminho={caminho} oportunidade={oportunidade} definirDados={definirDados} />;
}

interface Propriedades {
  caminho: string;
  oportunidade: Oportunidade;
  definirDados: (dados: Oportunidade) => void;
}

function Ficha({ caminho, oportunidade, definirDados }: Propriedades) {
  const { chamar } = useApi();
  const { editarCadastros, verAuditoria } = usePermissoes();
  const login = useContext(ContextoSessao)?.login.toLowerCase();
  const { dados: plano, erro } = useConsulta<Plano>(`/api/planos/${oportunidade.planoId}`);
  const [edicao, setEdicao] = useState<Edicao | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);

  if (!plano) {
    return <Aguarde erro={erro} />;
  }

  const fechar = () => setEdicao(null);

  /** Grava com a versão lida; a API sempre devolve a oportunidade atualizada. */
  async function gravar(metodo: 'POST' | 'PUT', complemento: string, corpo: object) {
    definirDados(
      await chamar<Oportunidade>(metodo, `${caminho}${complemento}`, { ...corpo, versao: oportunidade.versao }),
    );
    fechar();
  }

  const formulario = edicao && formularioDe(edicao);
  if (formulario) {
    return <Formulario {...formulario} key={edicao.tipo} aoCancelar={fechar} />;
  }

  function formularioDe(
    atual: Edicao,
  ): Omit<React.ComponentProps<typeof Formulario>, 'aoCancelar'> {
    switch (atual.tipo) {
      case 'dados':
        return {
          titulo: 'Editar oportunidade',
          campos: camposOportunidade(plano!.convenios),
          inicial: {
            nome: oportunidade.nome,
            patrocinadorId: oportunidade.patrocinadorId,
            email: oportunidade.email ?? '',
            telefone: oportunidade.telefone ?? '',
            origem: oportunidade.origem,
            responsavel: oportunidade.responsavel,
          },
          aoEnviar: (valores) => gravar('PUT', '', { ...valores, planoId: oportunidade.planoId }),
        };
      case 'etapa':
        return {
          titulo: 'Mudar etapa',
          campos: [
            {
              nome: 'etapa',
              rotulo: 'Etapa',
              opcoes: Object.fromEntries(
                ETAPAS_MANUAIS.filter((etapa) => etapa !== oportunidade.etapa).map((etapa) => [etapa, ETAPAS[etapa]]),
              ),
              dica: 'As etapas "Em proposta" e "Aderiu" mudam sozinhas, conforme a proposta.',
            },
            {
              nome: 'motivo',
              rotulo: 'Motivo da perda',
              opcoes: MOTIVOS_PERDA,
              dica: 'Com "Não quer ser contatada", a oportunidade não pode ser reaberta.',
              visivel: ({ etapa }) => etapa === 'PERDIDA',
            },
          ],
          aoEnviar: (valores) => gravar('PUT', '/etapa', valores),
        };
      case 'contato':
      case 'agendamento': {
        const concluida = atual.tipo === 'contato';
        return {
          titulo: concluida ? 'Registrar contato feito' : 'Agendar atividade',
          campos: [
            { nome: 'tipo', rotulo: 'Tipo', opcoes: TIPOS_ATIVIDADE },
            { nome: 'data', rotulo: 'Data', tipo: 'date' },
            { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea', dica: AVISO_LGPD },
          ],
          inicial: { data: concluida ? hoje() : '' },
          aoEnviar: (valores) => gravar('POST', '/atividades', { ...valores, concluida }),
        };
      }
      case 'conclusao':
        return {
          titulo: `Concluir: ${atual.atividade.descricao}`,
          rotuloEnvio: 'Concluir',
          campos: [{ nome: 'resultado', rotulo: 'Resultado', tipo: 'textarea', opcional: true, dica: AVISO_LGPD }],
          aoEnviar: (valores) => gravar('PUT', `/atividades/${atual.atividade.id}/conclusao`, valores),
        };
      case 'proposta':
        return {
          titulo: atual.atual ? `Editar proposta ${atual.atual.numero}` : 'Nova proposta de adesão',
          campos: camposProposta(oportunidade.beneficioDefinido, atual.atual),
          inicial: atual.atual && {
            dataNascimento: atual.atual.dataNascimento,
            matricula: atual.atual.matricula,
            percentualContribuicao: String(atual.atual.percentualContribuicao ?? ''),
            regimeTributario: atual.atual.regimeTributario ?? '',
          },
          aoEnviar: (valores) =>
            atual.atual
              ? gravar('PUT', `/propostas/${atual.atual.id}`, valores)
              : gravar('POST', '/propostas', valores),
        };
      case 'envio':
        return {
          titulo: `Enviar proposta ${atual.atual.numero} para análise`,
          rotuloEnvio: 'Enviar para análise',
          campos: [
            { nome: 'dataAssinatura', rotulo: 'Assinada em', tipo: 'date' },
            {
              nome: 'documentos',
              rotulo: 'A pessoa recebeu o regulamento e o material explicativo?',
              opcoes: { sim: 'Sim', nao: 'Ainda não' },
            },
          ],
          aoEnviar: ({ dataAssinatura, documentos }) =>
            gravar('PUT', `/propostas/${atual.atual.id}/envio`, {
              dataAssinatura,
              documentosEntregues: documentos === 'sim',
            }),
        };
      case 'decisao':
        return {
          titulo: `Analisar proposta ${atual.atual.numero}`,
          rotuloEnvio: 'Confirmar decisão',
          campos: [
            { nome: 'decisao', rotulo: 'Decisão', opcoes: DECISOES },
            {
              nome: 'dataInscricao',
              rotulo: 'Data de inscrição',
              tipo: 'date',
              dica: 'Entre a assinatura da proposta e hoje.',
              visivel: ({ decisao }) => decisao === 'APROVAR',
            },
            {
              nome: 'motivo',
              rotulo: 'Motivo',
              tipo: 'textarea',
              visivel: ({ decisao }) => decisao === 'DEVOLVER' || decisao === 'RECUSAR',
            },
          ],
          inicial: { dataInscricao: hoje() },
          aoEnviar: (valores) => gravar('PUT', `/propostas/${atual.atual.id}/decisao`, valores),
        };
      case 'cancelamento':
        return {
          titulo: `Cancelar proposta ${atual.atual.numero}`,
          rotuloEnvio: 'Cancelar proposta',
          campos: [{ nome: 'motivo', rotulo: 'Motivo', tipo: 'textarea' }],
          aoEnviar: (valores) => gravar('PUT', `/propostas/${atual.atual.id}/cancelamento`, valores),
        };
    }
  }

  const aberta = oportunidade.etapa !== 'ADERIU' && oportunidade.etapa !== 'PERDIDA';
  const emAndamento = oportunidade.propostas.find(
    ({ situacao }) => situacao === 'EM_PREENCHIMENTO' || situacao === 'EM_ANALISE',
  );
  const emAnalise = emAndamento?.situacao === 'EM_ANALISE';
  const podeMudarEtapa =
    oportunidade.etapa !== 'ADERIU' && !emAndamento && oportunidade.motivoPerda !== 'NAO_QUER_CONTATO';
  const botao = (rotulo: string, nova: Edicao, classe = 'discreto') => (
    <button key={rotulo} type="button" className={classe} onClick={() => setEdicao(nova)}>
      {rotulo}
    </button>
  );

  async function atualizar() {
    setAviso(null);
    try {
      definirDados(await chamar<Oportunidade>('GET', caminho));
    } catch (falha) {
      setAviso(mensagemDeErro(falha));
    }
  }

  function acoesDaProposta(proposta: PropostaAdesao) {
    if (proposta !== emAndamento) {
      return null;
    }
    const cancelar = botao('Cancelar', { tipo: 'cancelamento', atual: proposta });
    if (!emAnalise) {
      return (
        <div className="acoes">
          {botao('Editar', { tipo: 'proposta', atual: proposta })}
          {botao('Enviar para análise', { tipo: 'envio', atual: proposta })}
          {cancelar}
        </div>
      );
    }
    return (
      <div className="acoes">
        {editarCadastros && proposta.enviadaPor !== login && botao('Analisar', { tipo: 'decisao', atual: proposta })}
        {cancelar}
      </div>
    );
  }

  return (
    <>
      <Link to="/adesao">Voltar ao funil</Link>
      <div className="titulo">
        <h1>{oportunidade.nome}</h1>
        <div className="acoes">
          {podeMudarEtapa && botao('Mudar etapa', { tipo: 'etapa' }, 'secundario')}
          {aberta && !emAnalise && botao('Editar', { tipo: 'dados' }, 'secundario')}
        </div>
      </div>
      {aviso && (
        <p className="erro" role="alert">
          {aviso}
        </p>
      )}
      {emAnalise && (
        <p className="aviso">
          {emAndamento.enviadaPor === login
            ? 'A proposta está em análise. Outra pessoa, com perfil de gestor ou administrador, precisa decidir.'
            : 'A proposta está em análise. Os dados ficam bloqueados até a decisão.'}{' '}
          <button type="button" className="discreto" onClick={() => void atualizar()}>
            Atualizar
          </button>
        </p>
      )}
      <dl>
        <dt>Etapa</dt>
        <dd>
          <strong>{ETAPAS[oportunidade.etapa]}</strong>
          {oportunidade.motivoPerda && `: ${MOTIVOS_PERDA[oportunidade.motivoPerda].toLowerCase()}`}
        </dd>
        <dt>Plano</dt>
        <dd>{plano.nome}</dd>
        <dt>Patrocinador</dt>
        <dd>
          {plano.convenios.find(({ patrocinadorId }) => patrocinadorId === oportunidade.patrocinadorId)?.razaoSocial}
        </dd>
        <dt>E-mail</dt>
        <dd>{oportunidade.email ?? 'Não informado'}</dd>
        <dt>Telefone</dt>
        <dd>{oportunidade.telefone ?? 'Não informado'}</dd>
        <dt>Origem</dt>
        <dd>{ORIGENS[oportunidade.origem]}</dd>
        <dt>Responsável</dt>
        <dd>{oportunidade.responsavel}</dd>
        <dt>Cadastrada em</dt>
        <dd>{formatarMomento(oportunidade.criadaEm)}</dd>
      </dl>
      <div className="acoes">
        {oportunidade.pessoaId && (
          <Link to={`/participantes/${oportunidade.pessoaId}`}>Abrir cadastro do participante</Link>
        )}
        {verAuditoria && <Link to={`/auditoria?titularId=${oportunidade.id}`}>Quem acessou este cadastro</Link>}
      </div>
      <section>
        <div className="titulo">
          <h2>Propostas de adesão</h2>
          {aberta && !emAndamento && botao('Nova proposta', { tipo: 'proposta' }, 'secundario')}
        </div>
        <Tabela
          colunas={['Número', 'Situação', 'Dados', 'Assinatura', 'Ações']}
          vazio="Nenhuma proposta."
          linhas={oportunidade.propostas.map((proposta) => ({
            id: proposta.id,
            celulas: [
              proposta.numero,
              <SituacaoDaProposta key="situacao" proposta={proposta} />,
              <DadosDaProposta key="dados" proposta={proposta} beneficioDefinido={oportunidade.beneficioDefinido} />,
              proposta.dataAssinatura && `${formatarData(proposta.dataAssinatura)} (regulamento: ${proposta.regulamento})`,
              acoesDaProposta(proposta),
            ],
          }))}
        />
      </section>
      <section>
        <div className="titulo">
          <h2>Contatos e tarefas</h2>
          {aberta && (
            <div className="acoes">
              {botao('Registrar contato', { tipo: 'contato' }, 'secundario')}
              {botao('Agendar', { tipo: 'agendamento' }, 'secundario')}
            </div>
          )}
        </div>
        <Tabela
          colunas={['Data', 'Tipo', 'Descrição', 'Situação']}
          vazio="Nenhum contato registrado."
          linhas={oportunidade.atividades.map((atividade) => ({
            id: atividade.id,
            celulas: [
              <span key="data" className={atividade.atrasada && aberta ? 'erro' : undefined}>
                {formatarData(atividade.data)}
                {atividade.atrasada && aberta && ' (atrasada)'}
              </span>,
              TIPOS_ATIVIDADE[atividade.tipo],
              atividade.descricao,
              atividade.concluidaEm ? (
                <>
                  Concluída por {atividade.concluidaPor}
                  {atividade.resultado && `: ${atividade.resultado}`}
                </>
              ) : aberta ? (
                botao('Concluir', { tipo: 'conclusao', atividade })
              ) : (
                'Não realizada'
              ),
            ],
          }))}
        />
      </section>
    </>
  );
}

function SituacaoDaProposta({ proposta }: { proposta: PropostaAdesao }) {
  return (
    <>
      <strong>{SITUACOES_PROPOSTA[proposta.situacao]}</strong>
      {proposta.situacao === 'EM_ANALISE' && <div>Enviada por {proposta.enviadaPor}</div>}
      {proposta.decididaPor && <div>Decidida por {proposta.decididaPor}</div>}
      {proposta.motivo && (
        <div>
          {proposta.situacao === 'EM_PREENCHIMENTO' ? 'Devolvida' : 'Motivo'}: {proposta.motivo}
        </div>
      )}
    </>
  );
}

function DadosDaProposta({ proposta, beneficioDefinido }: { proposta: PropostaAdesao; beneficioDefinido: boolean }) {
  return (
    <>
      <div>CPF {proposta.cpf}</div>
      <div>Nascimento {formatarData(proposta.dataNascimento)}</div>
      <div>Matrícula {proposta.matricula}</div>
      {!beneficioDefinido && (
        <>
          <div>
            Contribuição{' '}
            {proposta.percentualContribuicao ? formatarPercentual(proposta.percentualContribuicao) : 'não informada'}
          </div>
          <div>
            Tributação{' '}
            {proposta.regimeTributario ? REGIMES_TRIBUTARIOS[proposta.regimeTributario].toLowerCase() : 'a decidir'}
          </div>
        </>
      )}
    </>
  );
}

/** Em plano BD, a contribuição segue o regulamento e não há escolha de regime tributário. */
function camposProposta(beneficioDefinido: boolean, atual?: PropostaAdesao): Campo[] {
  return [
    {
      nome: 'cpf',
      rotulo: 'CPF',
      opcional: atual !== undefined,
      dica: atual && `Em branco, mantém o CPF atual (${atual.cpf}).`,
    },
    { nome: 'dataNascimento', rotulo: 'Data de nascimento', tipo: 'date' },
    { nome: 'matricula', rotulo: 'Matrícula' },
    ...(beneficioDefinido
      ? []
      : ([
          {
            nome: 'percentualContribuicao',
            rotulo: 'Contribuição (% do salário)',
            tipo: 'number',
            opcional: true,
            dica: 'Confira os limites no regulamento do plano.',
          },
          {
            nome: 'regimeTributario',
            rotulo: 'Regime tributário',
            opcoes: REGIMES_TRIBUTARIOS,
            textoVazio: 'Decidir depois',
            opcional: true,
            dica: 'A escolha pode ser feita até o benefício ou o primeiro resgate.',
          },
        ] satisfies Campo[])),
  ];
}
