import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router';
import { mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { DetalheCarga } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Tabela } from '../componentes/Tabela';
import { formatarMomento, SITUACOES_CARGA } from '../formatos';

const INTERVALO_ATUALIZACAO = 2000;

export function PaginaCarga() {
  const caminho = `/api/cargas/${useParams().id}`;
  const { chamar } = useApi();
  const { dados: detalhe, erro, definirDados } = useConsulta<DetalheCarga>(caminho);
  const [aviso, setAviso] = useState<string | null>(null);

  // Enquanto a carga está em processamento, consulta de novo a cada resposta recebida.
  useEffect(() => {
    if (detalhe?.carga.situacao !== 'PROCESSANDO') {
      return;
    }
    const espera = setTimeout(() => {
      chamar<DetalheCarga>('GET', caminho)
        .then(definirDados)
        .catch((falha: unknown) => setAviso(mensagemDeErro(falha)));
    }, INTERVALO_ATUALIZACAO);
    return () => clearTimeout(espera);
  }, [chamar, caminho, detalhe, definirDados]);

  if (!detalhe) {
    return <Aguarde erro={erro} />;
  }

  async function reprocessar() {
    setAviso(null);
    try {
      definirDados(await chamar<DetalheCarga>('POST', `${caminho}/reprocessamento`));
    } catch (falha) {
      setAviso(mensagemDeErro(falha));
    }
  }

  const { carga, rejeicoes } = detalhe;
  return (
    <>
      <Link to="/cargas">Voltar às cargas</Link>
      <div className="titulo">
        <h1>{carga.arquivo}</h1>
        {(carga.rejeitadas > 0 || carga.pendentes > 0) && (
          <button type="button" className="secundario" onClick={() => void reprocessar()}>
            Reprocessar
          </button>
        )}
      </div>
      {aviso && (
        <p className="erro" role="alert">
          {aviso}
        </p>
      )}
      <dl>
        <dt>Situação</dt>
        <dd role="status">
          {SITUACOES_CARGA[carga.situacao]}
          {carga.pendentes > 0 && `, faltam ${carga.pendentes} de ${carga.total} linhas`}
        </dd>
        <dt>Recebida em</dt>
        <dd>
          {formatarMomento(carga.recebidaEm)}, por {carga.usuario}
        </dd>
        <dt>Participantes incluídos</dt>
        <dd>{carga.incluidas}</dd>
        <dt>Cadastros atualizados</dt>
        <dd>{carga.atualizadas}</dd>
        <dt>Sem alteração</dt>
        <dd>{carga.semAlteracao}</dd>
        <dt>Rejeitadas</dt>
        <dd>{carga.rejeitadas}</dd>
      </dl>
      <section>
        <div className="titulo">
          <h2>Linhas rejeitadas</h2>
        </div>
        {carga.rejeitadas > 0 && (
          <p>
            Reprocesse a carga se o problema estava no cadastro, como um plano ausente. Se estava no arquivo, corrija-o
            e envie-o de novo: as linhas já aceitas não são duplicadas.
          </p>
        )}
        <Tabela
          colunas={['Linha do arquivo', 'Motivo']}
          vazio="Nenhuma linha rejeitada."
          linhas={rejeicoes.map(({ linha, motivo }) => ({ id: String(linha), celulas: [linha, motivo] }))}
        />
        {rejeicoes.length < carga.rejeitadas && <p>Mostrando as primeiras {rejeicoes.length} rejeições.</p>}
      </section>
    </>
  );
}
