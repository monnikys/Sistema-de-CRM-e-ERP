import { useState } from 'react';
import { Link } from 'react-router';
import { useConsulta } from '../api/useConsulta';
import type { AgendaItem, Pagina } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Paginacao } from '../componentes/Paginacao';
import { Tabela } from '../componentes/Tabela';
import { formatarData, TIPOS_ATIVIDADE } from '../formatos';

/** Contatos e tarefas pendentes do funil de adesão. */
export function PaginaAgenda() {
  const [somenteMinhas, setSomenteMinhas] = useState(true);
  const [numero, setNumero] = useState(0);
  const { dados: agenda, erro } = useConsulta<Pagina<AgendaItem>>(
    `/api/adesao/agenda?somenteMinhas=${somenteMinhas}&pagina=${numero}`,
  );

  return (
    <>
      <Link to="/adesao">Voltar ao funil</Link>
      <div className="titulo">
        <h1>Agenda de contatos</h1>
        <label>
          <input
            type="checkbox"
            checked={somenteMinhas}
            onChange={(evento) => {
              setSomenteMinhas(evento.target.checked);
              setNumero(0);
            }}
          />{' '}
          Só das pessoas que acompanho
        </label>
      </div>
      {!agenda && <Aguarde erro={erro} />}
      {agenda && (
        <>
          <Tabela
            colunas={['Data', 'Pessoa', 'Atividade', 'Telefone', 'E-mail', 'Responsável']}
            vazio="Nenhuma atividade pendente."
            linhas={agenda.itens.map(({ atividade, ...item }) => ({
              id: atividade.id,
              celulas: [
                <span key="data" className={atividade.atrasada ? 'erro' : undefined}>
                  {formatarData(atividade.data)}
                  {atividade.atrasada && ' (atrasada)'}
                </span>,
                <Link key="pessoa" to={`/adesao/${item.oportunidadeId}`}>
                  {item.nome}
                </Link>,
                `${TIPOS_ATIVIDADE[atividade.tipo]}: ${atividade.descricao}`,
                item.telefone ?? 'Não informado',
                item.email ?? 'Não informado',
                item.responsavel,
              ],
            }))}
          />
          <Paginacao pagina={agenda} aoMudar={setNumero} />
        </>
      )}
    </>
  );
}
