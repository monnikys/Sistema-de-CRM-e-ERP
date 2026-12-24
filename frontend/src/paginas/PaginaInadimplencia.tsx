import { useState } from 'react';
import { Link } from 'react-router';
import { useConsulta } from '../api/useConsulta';
import type { Devedor, Pagina } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Paginacao } from '../componentes/Paginacao';
import { Tabela } from '../componentes/Tabela';
import { formatarData, formatarReais } from '../formatos';

/** Quem tem cobranças vencidas, do atraso mais antigo ao mais recente. */
export function PaginaInadimplencia() {
  const [numero, setNumero] = useState(0);
  const { dados: pagina, erro } = useConsulta<Pagina<Devedor>>(`/api/cobrancas/inadimplencia?pagina=${numero}`);

  if (!pagina) {
    return <Aguarde erro={erro} />;
  }
  return (
    <>
      <Link to="/cobranca">Voltar às cobranças</Link>
      <div className="titulo">
        <h1>Inadimplência</h1>
        <Link to="/cobranca?a-notificar">Cobranças que faltam notificar</Link>
      </div>
      <p>
        A plataforma mostra os prazos, mas não cancela inscrições. Essa decisão é do fundo, conforme o regulamento do
        plano.
      </p>
      <Tabela
        colunas={['Quem deve', 'Plano', 'Vencidas', 'Valor sem encargos', 'Desde', 'Notificação']}
        vazio="Nenhuma cobrança vencida."
        linhas={pagina.itens.map((devedor) => ({
          id: `${devedor.pessoaId}/${devedor.planoId}/${devedor.patrocinadorId}`,
          celulas: [
            devedor.pessoaId ? (
              <Link key="nome" to={`/participantes/${devedor.pessoaId}`}>
                {devedor.nome}
              </Link>
            ) : (
              `${devedor.nome} (patrocinador)`
            ),
            devedor.plano,
            devedor.quantidade,
            formatarReais(devedor.saldo),
            formatarData(devedor.vencidaDesde),
            <Notificacao key="notificacao" devedor={devedor} />,
          ],
        }))}
      />
      <Paginacao pagina={pagina} aoMudar={setNumero} />
    </>
  );
}

function Notificacao({ devedor }: { devedor: Devedor }) {
  const { quantidade, semNotificacao, regularizacaoVencida } = devedor;
  if (regularizacaoVencida > 0) {
    return <span className="erro">{regularizacaoVencida} com prazo para regularizar vencido</span>;
  }
  return semNotificacao > 0 ? `${quantidade - semNotificacao} de ${quantidade} notificadas` : 'Todas notificadas';
}
