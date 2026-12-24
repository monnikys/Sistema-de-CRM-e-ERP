import { useContext, useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router';
import { mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type {
  AssuntoAtendimento,
  Atendimento,
  Pagina,
  Participante,
  ParticipanteResumo,
  Patrocinador,
  PlanoResumo,
} from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario, type Campo } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import { CANAIS, formatarDias, hoje, TIPOS_ATENDIMENTO } from '../formatos';
import { ContextoSessao } from '../sessao/contexto';
import { AVISO_LGPD } from './avisos';

/** Registro de um atendimento: primeiro a pessoa, depois o pedido. */
export function PaginaNovoAtendimento() {
  const [parametros] = useSearchParams();
  const pessoaId = parametros.get('pessoaId');
  const [semCadastro, setSemCadastro] = useState(false);
  if (pessoaId) {
    return <RegistroDeParticipante key={pessoaId} pessoaId={pessoaId} />;
  }
  return semCadastro ? <Registro /> : <EscolhaDaPessoa aoAtenderSemCadastro={() => setSemCadastro(true)} />;
}

function EscolhaDaPessoa({ aoAtenderSemCadastro }: { aoAtenderSemCadastro: () => void }) {
  const { chamar } = useApi();
  const acessoRestrito = useContext(ContextoSessao)?.acessoRestrito;
  const [texto, setTexto] = useState('');
  const [resultado, setResultado] = useState<Pagina<ParticipanteResumo>>();
  const [erro, setErro] = useState<string>();

  async function pesquisar(evento: FormEvent) {
    evento.preventDefault();
    setErro(undefined);
    try {
      setResultado(
        await chamar<Pagina<ParticipanteResumo>>('POST', '/api/participantes/pesquisa', { texto, pagina: 0 }),
      );
    } catch (falha) {
      setErro(mensagemDeErro(falha));
    }
  }

  return (
    <>
      <Link to="/atendimento">Voltar aos atendimentos</Link>
      <div className="titulo">
        <h1>Novo atendimento: quem é a pessoa?</h1>
        {!acessoRestrito && (
          <button type="button" className="secundario" onClick={aoAtenderSemCadastro}>
            Pessoa sem cadastro
          </button>
        )}
      </div>
      <form className="pesquisa" role="search" onSubmit={(evento) => void pesquisar(evento)}>
        <label>
          Nome ou CPF completo
          <input value={texto} required autoComplete="off" onChange={(evento) => setTexto(evento.target.value)} />
        </label>
        <button type="submit">Pesquisar</button>
      </form>
      {erro && (
        <p className="erro" role="alert">
          {erro}
        </p>
      )}
      {resultado && (
        <Tabela
          colunas={['Nome', 'CPF']}
          vazio="Nenhum participante encontrado."
          linhas={resultado.itens.map((item) => ({
            id: item.id,
            celulas: [
              <Link key="nome" to={`/atendimento/novo?pessoaId=${item.id}`}>
                {item.nome}
              </Link>,
              item.cpf,
            ],
          }))}
        />
      )}
      {resultado && resultado.total > resultado.itens.length && (
        <p className="vazio">Há mais resultados. Pesquise pelo nome completo ou pelo CPF.</p>
      )}
    </>
  );
}

function RegistroDeParticipante({ pessoaId }: { pessoaId: string }) {
  const { dados: participante, erro } = useConsulta<Participante>(`/api/participantes/${pessoaId}`);
  const { dados: planos, erro: erroPlanos } = useConsulta<PlanoResumo[]>('/api/planos');
  const { dados: patrocinadores, erro: erroPatrocinadores } = useConsulta<Patrocinador[]>('/api/patrocinadores');
  if (!participante || !planos || !patrocinadores) {
    return <Aguarde erro={erro ?? erroPlanos ?? erroPatrocinadores} />;
  }
  const vinculos = Object.fromEntries(
    participante.inscricoes.map(({ planoId, patrocinadorId }) => [
      `${planoId}/${patrocinadorId}`,
      `${planos.find(({ id }) => id === planoId)?.nome} (${patrocinadores.find(({ id }) => id === patrocinadorId)?.razaoSocial})`,
    ]),
  );
  return <Registro participante={participante} vinculos={vinculos} />;
}

interface PropriedadesRegistro {
  participante?: Participante;
  /** Planos da pessoa: chave com o plano e o patrocinador, e nome exibido. */
  vinculos?: Record<string, string>;
}

function Registro({ participante, vinculos = {} }: PropriedadesRegistro) {
  const { chamar } = useApi();
  const navegar = useNavigate();
  const acessoRestrito = useContext(ContextoSessao)?.acessoRestrito;
  const { dados: assuntos, erro } = useConsulta<AssuntoAtendimento[]>('/api/atendimentos/assuntos');
  if (!assuntos) {
    return <Aguarde erro={erro} />;
  }

  const chaves = Object.keys(vinculos);
  const campos: Campo[] = [
    ...(participante
      ? [
          {
            nome: 'vinculo',
            rotulo: 'Plano',
            opcoes: vinculos,
            textoVazio: acessoRestrito ? 'Selecione' : 'Assunto geral, sem plano',
            opcional: !acessoRestrito,
          },
        ]
      : [{ nome: 'nome', rotulo: 'Nome completo' }]),
    {
      nome: 'tipo',
      rotulo: 'Tipo',
      opcoes: TIPOS_ATENDIMENTO,
      dica: 'O pedido de informação tem prazo máximo de 30 dias.',
    },
    {
      nome: 'assuntoId',
      rotulo: 'Assunto',
      opcoes: Object.fromEntries(
        assuntos.filter(({ ativo }) => ativo).map(({ id, nome, prazoDias }) => [id, `${nome} (prazo: ${formatarDias(prazoDias)})`]),
      ),
    },
    { nome: 'canal', rotulo: 'Canal', opcoes: CANAIS },
    { nome: 'recebidoEm', rotulo: 'Recebido em', tipo: 'date', dica: 'O prazo conta desta data.' },
    { nome: 'representante', rotulo: 'Representante', opcional: true, dica: 'Preencha se outra pessoa fizer o pedido.' },
    { nome: 'email', rotulo: 'E-mail para resposta', tipo: 'email', opcional: true },
    { nome: 'telefone', rotulo: 'Telefone para resposta', tipo: 'tel', opcional: true },
    { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea', dica: AVISO_LGPD },
    { nome: 'resolvido', rotulo: 'Já foi resolvido neste contato?', opcoes: { nao: 'Não', sim: 'Sim' } },
    { nome: 'resposta', rotulo: 'Resposta dada', tipo: 'textarea', visivel: ({ resolvido }) => resolvido === 'sim' },
    {
      nome: 'responsavel',
      rotulo: 'Responsável',
      opcional: true,
      dica: 'Usuário que cuidará do pedido. Em branco, fica com você.',
      visivel: ({ resolvido }) => resolvido !== 'sim',
    },
  ];

  return (
    <Formulario
      titulo={`Novo atendimento: ${participante?.nome ?? 'pessoa sem cadastro'}`}
      rotuloEnvio="Registrar"
      campos={campos}
      inicial={{
        vinculo: chaves.length === 1 ? chaves[0] : '',
        recebidoEm: hoje(),
        email: participante?.email ?? '',
        telefone: participante?.telefone ?? '',
        resolvido: 'nao',
      }}
      aoEnviar={async (valores) => {
        const [planoId, patrocinadorId] = valores.vinculo?.split('/') ?? [];
        const criado = await chamar<Atendimento>('POST', '/api/atendimentos', {
          ...valores,
          vinculo: undefined,
          resolvido: undefined,
          pessoaId: participante?.id,
          planoId,
          patrocinadorId,
        });
        await navegar(`/atendimento/${criado.id}`);
      }}
      aoCancelar={() => void navegar(participante ? `/participantes/${participante.id}` : '/atendimento')}
    />
  );
}
