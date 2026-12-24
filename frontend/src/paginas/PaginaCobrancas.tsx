import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate, useSearchParams } from 'react-router';
import { mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { CobrancaResumo, Pagina, PainelCobranca, PlanoResumo } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Indicador } from '../componentes/Indicador';
import { Paginacao } from '../componentes/Paginacao';
import { Tabela } from '../componentes/Tabela';
import { TabelaCobrancas } from '../componentes/TabelaCobrancas';
import { formatarReais, SITUACOES_COBRANCA } from '../formatos';
import { usePermissoes } from '../sessao/contexto';

const SEM_FILTROS = {
  texto: '',
  situacao: '',
  planoId: '',
  competencia: '',
  somenteVencidas: false,
  somenteANotificar: false,
};

type Filtros = typeof SEM_FILTROS;

/** Central de cobrança: totais, atrasos por faixa e pesquisa. */
export function PaginaCobrancas() {
  const navegar = useNavigate();
  const { editarCadastros, editarFundo } = usePermissoes();
  const [parametros] = useSearchParams();
  const { dados: painel, erro } = useConsulta<PainelCobranca>('/api/cobrancas/painel');
  const { dados: planos, erro: erroPlanos } = useConsulta<PlanoResumo[]>('/api/planos');
  const [formulario, setFormulario] = useState<Filtros>(() => ({
    ...SEM_FILTROS,
    somenteANotificar: parametros.has('a-notificar'),
  }));
  const [filtros, setFiltros] = useState(formulario);

  if (!painel || !planos) {
    return <Aguarde erro={erro ?? erroPlanos} />;
  }

  function pesquisar(evento: FormEvent) {
    evento.preventDefault();
    setFiltros({ ...formulario, texto: formulario.texto.trim() });
  }

  const selecao = (rotulo: string, campo: 'situacao' | 'planoId', vazio: string | null, opcoes: [string, string][]) => (
    <label>
      {rotulo}
      <select
        value={formulario[campo]}
        onChange={(evento) => setFormulario({ ...formulario, [campo]: evento.target.value })}
      >
        {vazio !== null && <option value="">{vazio}</option>}
        {opcoes.map(([codigo, nome]) => (
          <option key={codigo} value={codigo}>
            {nome}
          </option>
        ))}
      </select>
    </label>
  );
  const marcacao = (rotulo: string, campo: 'somenteVencidas' | 'somenteANotificar') => (
    <label className="marcacao">
      <input
        type="checkbox"
        checked={formulario[campo]}
        onChange={(evento) => setFormulario({ ...formulario, [campo]: evento.target.checked })}
      />
      {rotulo}
    </label>
  );
  const faixas = [
    { nome: 'Até 30 dias', total: painel.ate30Dias },
    { nome: 'De 31 a 60 dias', total: painel.ate60Dias },
    { nome: 'De 61 a 90 dias', total: painel.ate90Dias },
    { nome: 'Mais de 90 dias', total: painel.acima90Dias },
  ];

  return (
    <>
      <div className="titulo">
        <h1>Cobrança</h1>
        <div className="acoes">
          <Link to="/cobranca/inadimplencia">Inadimplência</Link>
          <Link to="/cobranca/regras">Regras dos planos</Link>
          {editarCadastros && <Link to="/cobranca/nova">Cobrar patrocinador</Link>}
          {editarFundo && (
            <button type="button" onClick={() => void navegar('/cobranca/geracao')}>
              Gerar cobranças do mês
            </button>
          )}
        </div>
      </div>
      <dl className="indicadores">
        <Indicador nome="A vencer" valor={formatarReais(painel.aVencer.saldo)} />
        <Indicador
          nome="Vencido, sem encargos"
          valor={formatarReais(painel.vencidas.saldo)}
          alerta={painel.vencidas.quantidade > 0}
        />
        <Indicador nome="Cobranças a notificar" valor={painel.aNotificar} alerta={painel.aNotificar > 0} />
        <Indicador nome="Recebido no mês" valor={formatarReais(painel.recebidoNoMes)} />
      </dl>
      <form className="pesquisa" role="search" onSubmit={pesquisar}>
        <label>
          Número ou nome
          <input
            value={formulario.texto}
            autoComplete="off"
            onChange={(evento) => setFormulario({ ...formulario, texto: evento.target.value })}
          />
        </label>
        {selecao('Situação', 'situacao', null, [
          ['', SITUACOES_COBRANCA.ABERTA],
          ...Object.entries(SITUACOES_COBRANCA).filter(([codigo]) => codigo !== 'ABERTA'),
        ])}
        {selecao('Plano', 'planoId', 'Todos', planos.map(({ id, nome }) => [id, nome]))}
        <label>
          Competência
          <input
            type="month"
            value={formulario.competencia}
            onChange={(evento) => setFormulario({ ...formulario, competencia: evento.target.value })}
          />
        </label>
        {marcacao('Só as vencidas', 'somenteVencidas')}
        {marcacao('Só as que faltam notificar', 'somenteANotificar')}
        <button type="submit">Pesquisar</button>
      </form>
      <Lista key={JSON.stringify(filtros)} filtros={filtros} />
      {painel.vencidas.quantidade > 0 && (
        <section>
          <div className="titulo">
            <h2>Atrasos por faixa</h2>
          </div>
          <Tabela
            colunas={['Atraso', 'Cobranças', 'Valor sem encargos']}
            vazio=""
            linhas={faixas.map(({ nome, total }) => ({
              id: nome,
              celulas: [nome, total.quantidade, formatarReais(total.saldo)],
            }))}
          />
        </section>
      )}
    </>
  );
}

function Lista({ filtros }: { filtros: Filtros }) {
  const { chamar } = useApi();
  const [numero, setNumero] = useState(0);
  const [resultado, setResultado] = useState<Pagina<CobrancaResumo>>();
  const [erro, setErro] = useState<string>();

  useEffect(() => {
    let ativo = true;
    chamar<Pagina<CobrancaResumo>>('POST', '/api/cobrancas/pesquisa', {
      ...filtros,
      situacao: filtros.situacao || null,
      planoId: filtros.planoId || null,
      competencia: filtros.competencia || null,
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
      <TabelaCobrancas cobrancas={resultado.itens} vazio="Nenhuma cobrança encontrada." mostrarDevedor />
      <Paginacao pagina={resultado} aoMudar={setNumero} />
    </>
  );
}
