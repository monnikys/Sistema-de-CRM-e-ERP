import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Funil, Oportunidade, OportunidadeResumo, Pagina, Plano, PlanoResumo } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Paginacao } from '../componentes/Paginacao';
import { Tabela } from '../componentes/Tabela';
import { ETAPAS, formatarData, MOTIVOS_PERDA } from '../formatos';
import { camposOportunidade } from './camposOportunidade';

const SEM_FILTROS = { texto: '', etapa: '', planoId: '', somenteMinhas: false };

/** Funil de adesão: quadro por etapa ou, quando há nome ou etapa na pesquisa, lista completa. */
export function PaginaAdesao() {
  const { chamar } = useApi();
  const navegar = useNavigate();
  const { dados: planos, erro } = useConsulta<PlanoResumo[]>('/api/planos');
  const [formulario, setFormulario] = useState(SEM_FILTROS);
  const [filtros, setFiltros] = useState(SEM_FILTROS);
  const [inclusao, setInclusao] = useState<'plano' | Plano | null>(null);

  if (!planos) {
    return <Aguarde erro={erro} />;
  }

  const fechar = () => setInclusao(null);

  // O cadastro é feito em dois passos, pois os patrocinadores dependem do plano escolhido.
  if (inclusao === 'plano') {
    return (
      <Formulario
        key="plano"
        titulo="Nova oportunidade: escolha o plano"
        rotuloEnvio="Continuar"
        campos={[
          {
            nome: 'planoId',
            rotulo: 'Plano',
            opcoes: Object.fromEntries(
              planos.filter(({ situacao }) => situacao === 'ATIVO').map(({ id, nome }) => [id, nome]),
            ),
            dica: 'Só aparecem os planos abertos a novas adesões.',
          },
        ]}
        aoEnviar={async ({ planoId }) => setInclusao(await chamar<Plano>('GET', `/api/planos/${planoId}`))}
        aoCancelar={fechar}
      />
    );
  }

  if (inclusao) {
    return (
      <Formulario
        key="oportunidade"
        titulo={`Nova oportunidade: ${inclusao.nome}`}
        campos={camposOportunidade(inclusao.convenios)}
        aoEnviar={async (valores) => {
          const criada = await chamar<Oportunidade>('POST', '/api/adesao/oportunidades', {
            ...valores,
            planoId: inclusao.id,
          });
          await navegar(`/adesao/${criada.id}`);
        }}
        aoCancelar={fechar}
      />
    );
  }

  function pesquisar(evento: FormEvent) {
    evento.preventDefault();
    setFiltros({ ...formulario, texto: formulario.texto.trim() });
  }

  function verEtapa(etapa: string) {
    const novos = { ...filtros, etapa };
    setFormulario(novos);
    setFiltros(novos);
  }

  const nomesPlanos = Object.fromEntries(planos.map(({ id, nome }) => [id, nome]));
  return (
    <>
      <div className="titulo">
        <h1>Adesão</h1>
        <div className="acoes">
          <Link to="/adesao/agenda">Agenda de contatos</Link>
          <button type="button" onClick={() => setInclusao('plano')}>
            Nova oportunidade
          </button>
        </div>
      </div>
      <form className="pesquisa" role="search" onSubmit={pesquisar}>
        <label>
          Nome
          <input
            value={formulario.texto}
            autoComplete="off"
            onChange={(evento) => setFormulario({ ...formulario, texto: evento.target.value })}
          />
        </label>
        <label>
          Plano
          <select
            value={formulario.planoId}
            onChange={(evento) => setFormulario({ ...formulario, planoId: evento.target.value })}
          >
            <option value="">Todos</option>
            {planos.map((plano) => (
              <option key={plano.id} value={plano.id}>
                {plano.nome}
              </option>
            ))}
          </select>
        </label>
        <label>
          Etapa
          <select
            value={formulario.etapa}
            onChange={(evento) => setFormulario({ ...formulario, etapa: evento.target.value })}
          >
            <option value="">Todas</option>
            {Object.entries(ETAPAS).map(([codigo, nome]) => (
              <option key={codigo} value={codigo}>
                {nome}
              </option>
            ))}
          </select>
        </label>
        <label className="marcacao">
          <input
            type="checkbox"
            checked={formulario.somenteMinhas}
            onChange={(evento) => setFormulario({ ...formulario, somenteMinhas: evento.target.checked })}
          />
          Só as minhas
        </label>
        <button type="submit">Pesquisar</button>
      </form>
      {filtros.texto || filtros.etapa ? (
        <>
          <button
            type="button"
            className="discreto"
            onClick={() => {
              setFormulario(SEM_FILTROS);
              setFiltros(SEM_FILTROS);
            }}
          >
            Voltar ao quadro
          </button>
          <Lista key={JSON.stringify(filtros)} filtros={filtros} nomesPlanos={nomesPlanos} />
        </>
      ) : (
        <Quadro
          caminho={`/api/adesao/funil?somenteMinhas=${filtros.somenteMinhas}${filtros.planoId && `&planoId=${filtros.planoId}`}`}
          nomesPlanos={nomesPlanos}
          aoVerEtapa={verEtapa}
        />
      )}
    </>
  );
}

interface PropriedadesQuadro {
  caminho: string;
  nomesPlanos: Record<string, string>;
  aoVerEtapa: (etapa: string) => void;
}

function Quadro({ caminho, nomesPlanos, aoVerEtapa }: PropriedadesQuadro) {
  const { dados: funil, erro } = useConsulta<Funil>(caminho);
  if (!funil) {
    return <Aguarde erro={erro} />;
  }
  return (
    <>
      <div className="quadro">
        {funil.etapas.map(({ etapa, total, itens }) => (
          <section key={etapa} aria-label={ETAPAS[etapa]}>
            <h2>
              {ETAPAS[etapa]} <span>{total}</span>
            </h2>
            <ul>
              {itens.map((item) => (
                <li key={item.id}>
                  <Link to={`/adesao/${item.id}`}>{item.nome}</Link>
                  <small>{nomesPlanos[item.planoId]}</small>
                  <small>{item.responsavel}</small>
                  <small className={item.atrasada ? 'erro' : undefined}>{proximoContato(item)}</small>
                </li>
              ))}
            </ul>
            {total > itens.length && (
              <p>
                <button type="button" className="discreto" onClick={() => aoVerEtapa(etapa)}>
                  Ver todas
                </button>
              </p>
            )}
          </section>
        ))}
      </div>
      <p className="vazio">Em cada etapa aparecem primeiro as pessoas sem movimento há mais tempo.</p>
      <section>
        <div className="titulo">
          <h2>Resultado</h2>
        </div>
        <dl>
          <dt>Aderiram</dt>
          <dd>{funil.aderiram}</dd>
          <dt>Perdidas</dt>
          <dd>{funil.perdidas}</dd>
          {Object.entries(funil.motivos).map(([motivo, total]) => (
            <div key={motivo} style={{ display: 'contents' }}>
              <dt>Motivo: {MOTIVOS_PERDA[motivo].toLowerCase()}</dt>
              <dd>{total}</dd>
            </div>
          ))}
        </dl>
      </section>
    </>
  );
}

function proximoContato(item: OportunidadeResumo): string {
  if (!item.proximaAtividade) {
    return 'Sem próximo contato';
  }
  return `Próximo contato: ${formatarData(item.proximaAtividade)}${item.atrasada ? ' (atrasado)' : ''}`;
}

interface PropriedadesLista {
  filtros: typeof SEM_FILTROS;
  nomesPlanos: Record<string, string>;
}

function Lista({ filtros, nomesPlanos }: PropriedadesLista) {
  const { chamar } = useApi();
  const [numero, setNumero] = useState(0);
  const [resultado, setResultado] = useState<Pagina<OportunidadeResumo>>();
  const [erro, setErro] = useState<string>();

  useEffect(() => {
    let ativo = true;
    chamar<Pagina<OportunidadeResumo>>('POST', '/api/adesao/oportunidades/pesquisa', {
      ...filtros,
      etapa: filtros.etapa || null,
      planoId: filtros.planoId || null,
      pagina: numero,
    })
      .then((pagina) => ativo && setResultado(pagina))
      .catch((falha: unknown) => ativo && setErro(mensagemDeErro(falha)));
    return () => {
      ativo = false;
    };
  }, [chamar, filtros, numero]);

  if (!resultado || erro) {
    return <Aguarde erro={erro} />;
  }
  return (
    <>
      <Tabela
        colunas={['Nome', 'Plano', 'Etapa', 'Responsável', 'Próximo contato']}
        vazio="Nenhuma oportunidade encontrada."
        linhas={resultado.itens.map((item) => ({
          id: item.id,
          celulas: [
            <Link key="nome" to={`/adesao/${item.id}`}>
              {item.nome}
            </Link>,
            nomesPlanos[item.planoId],
            ETAPAS[item.etapa],
            item.responsavel,
            <span key="proximo" className={item.atrasada ? 'erro' : undefined}>
              {formatarData(item.proximaAtividade)}
              {item.atrasada && ' (atrasado)'}
            </span>,
          ],
        }))}
      />
      <Paginacao pagina={resultado} aoMudar={setNumero} />
    </>
  );
}
