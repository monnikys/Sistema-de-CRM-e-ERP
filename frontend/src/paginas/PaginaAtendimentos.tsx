import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { AssuntoAtendimento, AtendimentoResumo, Pagina, PainelAtendimento } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Paginacao } from '../componentes/Paginacao';
import { Tabela } from '../componentes/Tabela';
import { TabelaAtendimentos } from '../componentes/TabelaAtendimentos';
import { formatarPercentual, SITUACOES_ATENDIMENTO, TIPOS_ATENDIMENTO } from '../formatos';

const SEM_FILTROS = {
  texto: '',
  situacao: '',
  assuntoId: '',
  tipo: '',
  somenteMeus: false,
  somenteAtrasados: false,
};

type Filtros = typeof SEM_FILTROS;

/** Central de atendimento: indicadores de prazo, pesquisa e fila. */
export function PaginaAtendimentos() {
  const navegar = useNavigate();
  const { dados: painel, erro } = useConsulta<PainelAtendimento>('/api/atendimentos/painel');
  const { dados: assuntos, erro: erroAssuntos } = useConsulta<AssuntoAtendimento[]>('/api/atendimentos/assuntos');
  const [formulario, setFormulario] = useState(SEM_FILTROS);
  const [filtros, setFiltros] = useState(SEM_FILTROS);

  if (!painel || !assuntos) {
    return <Aguarde erro={erro ?? erroAssuntos} />;
  }

  function pesquisar(evento: FormEvent) {
    evento.preventDefault();
    setFiltros({ ...formulario, texto: formulario.texto.trim() });
  }

  const selecao = (rotulo: string, campo: 'situacao' | 'assuntoId' | 'tipo', vazio: string, opcoes: [string, string][]) => (
    <label>
      {rotulo}
      <select
        value={formulario[campo]}
        onChange={(evento) => setFormulario({ ...formulario, [campo]: evento.target.value })}
      >
        <option value="">{vazio}</option>
        {opcoes.map(([codigo, nome]) => (
          <option key={codigo} value={codigo}>
            {nome}
          </option>
        ))}
      </select>
    </label>
  );
  const marcacao = (rotulo: string, campo: 'somenteMeus' | 'somenteAtrasados') => (
    <label className="marcacao">
      <input
        type="checkbox"
        checked={formulario[campo]}
        onChange={(evento) => setFormulario({ ...formulario, [campo]: evento.target.checked })}
      />
      {rotulo}
    </label>
  );

  return (
    <>
      <div className="titulo">
        <h1>Atendimento</h1>
        <div className="acoes">
          <Link to="/atendimento/assuntos">Assuntos e prazos</Link>
          <button type="button" onClick={() => void navegar('/atendimento/novo')}>
            Novo atendimento
          </button>
        </div>
      </div>
      <dl className="indicadores">
        <Indicador nome="Pendentes" valor={painel.pendentes} />
        <Indicador nome="Atrasados" valor={painel.atrasados} alerta={painel.atrasados > 0} />
        <Indicador nome="Vencem em até 3 dias" valor={painel.vencemEmBreve} />
        <Indicador nome="Concluídos em 30 dias" valor={painel.concluidos} />
        <Indicador
          nome="Concluídos no prazo"
          valor={
            painel.concluidos
              ? formatarPercentual(Math.round((100 * painel.concluidosNoPrazo) / painel.concluidos))
              : 'Sem dados'
          }
        />
      </dl>
      <form className="pesquisa" role="search" onSubmit={pesquisar}>
        <label>
          Protocolo ou nome
          <input
            value={formulario.texto}
            autoComplete="off"
            onChange={(evento) => setFormulario({ ...formulario, texto: evento.target.value })}
          />
        </label>
        {selecao('Situação', 'situacao', 'Todos os pendentes', Object.entries(SITUACOES_ATENDIMENTO))}
        {selecao('Tipo', 'tipo', 'Todos', Object.entries(TIPOS_ATENDIMENTO))}
        {selecao('Assunto', 'assuntoId', 'Todos', assuntos.map(({ id, nome }) => [id, nome]))}
        {marcacao('Só os meus', 'somenteMeus')}
        {marcacao('Só os atrasados', 'somenteAtrasados')}
        <button type="submit">Pesquisar</button>
      </form>
      <Lista key={JSON.stringify(filtros)} filtros={filtros} />
      {painel.assuntos.length > 0 && (
        <section>
          <div className="titulo">
            <h2>Pendentes por assunto</h2>
          </div>
          <Tabela
            colunas={['Assunto', 'Pendentes', 'Atrasados', 'Vencem em até 3 dias']}
            vazio=""
            linhas={painel.assuntos.map((item) => ({
              id: item.assuntoId,
              celulas: [
                item.assunto,
                item.pendentes,
                <span key="atrasados" className={item.atrasados ? 'erro' : undefined}>
                  {item.atrasados}
                </span>,
                item.vencemEmBreve,
              ],
            }))}
          />
        </section>
      )}
    </>
  );
}

function Indicador({ nome, valor, alerta = false }: { nome: string; valor: number | string; alerta?: boolean }) {
  return (
    <div>
      <dt>{nome}</dt>
      <dd className={alerta ? 'erro' : undefined}>{valor}</dd>
    </div>
  );
}

function Lista({ filtros }: { filtros: Filtros }) {
  const { chamar } = useApi();
  const [numero, setNumero] = useState(0);
  const [resultado, setResultado] = useState<Pagina<AtendimentoResumo>>();
  const [erro, setErro] = useState<string>();

  useEffect(() => {
    let ativo = true;
    chamar<Pagina<AtendimentoResumo>>('POST', '/api/atendimentos/pesquisa', {
      ...filtros,
      situacao: filtros.situacao || null,
      assuntoId: filtros.assuntoId || null,
      tipo: filtros.tipo || null,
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
      <TabelaAtendimentos atendimentos={resultado.itens} vazio="Nenhum atendimento encontrado." mostrarPessoa />
      <Paginacao pagina={resultado} aoMudar={setNumero} />
    </>
  );
}
