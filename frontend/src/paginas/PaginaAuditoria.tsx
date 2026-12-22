import type { FormEvent } from 'react';
import { useSearchParams } from 'react-router';
import { useConsulta } from '../api/useConsulta';
import type { Pagina, RegistroAuditoria } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Paginacao } from '../componentes/Paginacao';
import { Tabela } from '../componentes/Tabela';
import { ACOES_AUDITORIA, formatarMomento, RECURSOS_AUDITORIA } from '../formatos';

const FILTROS = ['usuario', 'acao', 'inicio', 'fim'];

/** Consulta à trilha de auditoria. Os filtros ficam no endereço e não contêm dados pessoais. */
export function PaginaAuditoria() {
  const [filtros, setFiltros] = useSearchParams();
  const { dados: pagina, erro } = useConsulta<Pagina<RegistroAuditoria>>(`/api/auditoria?${filtros}`);
  const titular = filtros.get('titularId');

  function pesquisar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    const formulario = new FormData(evento.currentTarget);
    const novos = new URLSearchParams(titular ? { titularId: titular } : undefined);
    for (const nome of FILTROS) {
      const valor = formulario.get(nome);
      if (typeof valor === 'string' && valor.trim()) {
        novos.set(nome, valor.trim());
      }
    }
    setFiltros(novos);
  }

  return (
    <>
      <div className="titulo">
        <h1>Trilha de auditoria</h1>
      </div>
      <form className="pesquisa" role="search" onSubmit={pesquisar}>
        <label>
          Usuário
          <input name="usuario" defaultValue={filtros.get('usuario') ?? ''} autoComplete="off" />
        </label>
        <label>
          Operação
          <select name="acao" defaultValue={filtros.get('acao') ?? ''}>
            <option value="">Todas</option>
            {Object.entries(ACOES_AUDITORIA).map(([codigo, nome]) => (
              <option key={codigo} value={codigo}>
                {nome}
              </option>
            ))}
          </select>
        </label>
        <label>
          De
          <input name="inicio" type="date" defaultValue={filtros.get('inicio') ?? ''} />
        </label>
        <label>
          Até
          <input name="fim" type="date" defaultValue={filtros.get('fim') ?? ''} />
        </label>
        <button type="submit">Pesquisar</button>
      </form>
      {titular && (
        <p>
          Somente registros sobre um participante.{' '}
          <button type="button" className="discreto" onClick={() => setFiltros({})}>
            Ver todos
          </button>
        </p>
      )}
      {!pagina && <Aguarde erro={erro} />}
      {pagina && (
        <>
          <Tabela
            colunas={['Data e hora', 'Usuário', 'Origem', 'Operação', 'Recurso', 'Pessoas', 'Detalhes']}
            vazio="Nenhum registro encontrado."
            linhas={pagina.itens.map((registro) => ({
              id: String(registro.id),
              celulas: [
                formatarMomento(registro.momento),
                registro.usuario,
                registro.origem ?? 'Processamento interno',
                ACOES_AUDITORIA[registro.acao] ?? registro.acao,
                RECURSOS_AUDITORIA[registro.recurso] ?? registro.recurso,
                registro.titulares.length,
                <Detalhes key="detalhes" registro={registro} />,
              ],
            }))}
          />
          <Paginacao
            pagina={pagina}
            aoMudar={(numero) => {
              const novos = new URLSearchParams(filtros);
              novos.set('pagina', String(numero));
              setFiltros(novos);
            }}
          />
        </>
      )}
    </>
  );
}

function Detalhes({ registro }: { registro: RegistroAuditoria }) {
  if (Object.keys(registro.detalhes).length === 0) {
    return null;
  }
  return (
    <details>
      <summary>Ver</summary>
      <pre>{JSON.stringify(registro.detalhes, null, 2)}</pre>
    </details>
  );
}
