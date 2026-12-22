import { useEffect, useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Pagina, Participante, ParticipanteResumo, PlanoResumo } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import { usePermissoes } from '../sessao/contexto';
import { CAMPOS_PARTICIPANTE } from './camposParticipante';

export function PaginaParticipantes() {
  const { chamar } = useApi();
  const navegar = useNavigate();
  const { editarCadastros } = usePermissoes();
  const { dados: planos } = useConsulta<PlanoResumo[]>('/api/planos');
  const [texto, setTexto] = useState('');
  const [planoId, setPlanoId] = useState('');
  const [pesquisa, setPesquisa] = useState({ texto: '', planoId: '', pagina: 0 });
  const [resultado, setResultado] = useState<Pagina<ParticipanteResumo>>();
  const [erro, setErro] = useState<string>();
  const [incluindo, setIncluindo] = useState(false);

  useEffect(() => {
    let ativo = true;
    chamar<Pagina<ParticipanteResumo>>('POST', '/api/participantes/pesquisa', {
      ...pesquisa,
      planoId: pesquisa.planoId || null,
    })
      .then((pagina) => {
        if (ativo) {
          setResultado(pagina);
          setErro(undefined);
        }
      })
      .catch((falha: unknown) => {
        if (ativo) {
          setResultado(undefined);
          setErro(mensagemDeErro(falha));
        }
      });
    return () => {
      ativo = false;
    };
  }, [chamar, pesquisa]);

  if (incluindo) {
    return (
      <Formulario
        titulo="Novo participante"
        campos={[{ nome: 'cpf', rotulo: 'CPF' }, ...CAMPOS_PARTICIPANTE]}
        aoEnviar={async (valores) => {
          const participante = await chamar<Participante>('POST', '/api/participantes', valores);
          await navegar(`/participantes/${participante.id}`);
        }}
        aoCancelar={() => setIncluindo(false)}
      />
    );
  }

  function pesquisar(evento: FormEvent) {
    evento.preventDefault();
    setPesquisa({ texto, planoId, pagina: 0 });
  }

  const ultimaPagina = resultado ? Math.max(0, Math.ceil(resultado.total / resultado.tamanho) - 1) : 0;

  return (
    <>
      <div className="titulo">
        <h1>Participantes</h1>
        {editarCadastros && (
          <button type="button" onClick={() => setIncluindo(true)}>
            Novo participante
          </button>
        )}
      </div>
      <form className="pesquisa" role="search" onSubmit={pesquisar}>
        <label>
          Nome ou CPF completo
          <input value={texto} autoComplete="off" onChange={(evento) => setTexto(evento.target.value)} />
        </label>
        <label>
          Plano
          <select value={planoId} onChange={(evento) => setPlanoId(evento.target.value)}>
            <option value="">Todos</option>
            {planos?.map((plano) => (
              <option key={plano.id} value={plano.id}>
                {plano.nome}
              </option>
            ))}
          </select>
        </label>
        <button type="submit">Pesquisar</button>
      </form>
      {!resultado && <Aguarde erro={erro} />}
      {resultado && (
        <>
          <Tabela
            colunas={['Nome', 'CPF', 'Inscrições']}
            vazio="Nenhum participante encontrado."
            linhas={resultado.itens.map((item) => ({
              id: item.id,
              celulas: [
                <Link key="nome" to={`/participantes/${item.id}`}>
                  {item.nome}
                </Link>,
                item.cpf,
                item.quantidadeInscricoes,
              ],
            }))}
          />
          {ultimaPagina > 0 && (
            <div className="acoes">
              <button
                type="button"
                className="secundario"
                disabled={resultado.numero === 0}
                onClick={() => setPesquisa({ ...pesquisa, pagina: resultado.numero - 1 })}
              >
                Anterior
              </button>
              <span>
                Página {resultado.numero + 1} de {ultimaPagina + 1}
              </span>
              <button
                type="button"
                className="secundario"
                disabled={resultado.numero >= ultimaPagina}
                onClick={() => setPesquisa({ ...pesquisa, pagina: resultado.numero + 1 })}
              >
                Próxima
              </button>
            </div>
          )}
        </>
      )}
    </>
  );
}
