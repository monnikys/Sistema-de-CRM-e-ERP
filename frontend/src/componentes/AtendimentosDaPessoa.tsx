import { useState } from 'react';
import { Link } from 'react-router';
import { useConsulta } from '../api/useConsulta';
import type { AtendimentoResumo, Pagina } from '../api/tipos';
import { Aguarde } from './Aguarde';
import { Paginacao } from './Paginacao';
import { TabelaAtendimentos } from './TabelaAtendimentos';

/** Histórico de atendimentos na ficha do participante. */
export function AtendimentosDaPessoa({ pessoaId }: { pessoaId: string }) {
  const [numero, setNumero] = useState(0);
  const { dados: pagina, erro } = useConsulta<Pagina<AtendimentoResumo>>(
    `/api/atendimentos/pessoas/${pessoaId}?pagina=${numero}`,
  );
  return (
    <section>
      <div className="titulo">
        <h2>Atendimentos</h2>
        <Link to={`/atendimento/novo?pessoaId=${pessoaId}`}>Novo atendimento</Link>
      </div>
      {pagina ? (
        <>
          <TabelaAtendimentos atendimentos={pagina.itens} vazio="Nenhum atendimento registrado." />
          <Paginacao pagina={pagina} aoMudar={setNumero} />
        </>
      ) : (
        <Aguarde erro={erro} />
      )}
    </section>
  );
}
