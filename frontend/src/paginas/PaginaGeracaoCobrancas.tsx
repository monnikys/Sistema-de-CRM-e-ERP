import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { GeracaoCobrancas, PlanoResumo } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { formatarCompetencia, formatarData, formatarReais, hoje } from '../formatos';

/** Emissão mensal em dois passos: primeiro a conferência dos totais, depois a gravação. */
export function PaginaGeracaoCobrancas() {
  const { chamar } = useApi();
  const navegar = useNavigate();
  const { dados: planos, erro } = useConsulta<PlanoResumo[]>('/api/planos');
  const [planoId, setPlanoId] = useState<string | null>(null);
  const [resultado, setResultado] = useState<GeracaoCobrancas | null>(null);
  const [falha, setFalha] = useState<string | null>(null);
  const [gerando, setGerando] = useState(false);

  if (!planos) {
    return <Aguarde erro={erro} />;
  }

  if (!resultado) {
    return (
      <Formulario
        titulo="Gerar cobranças do mês"
        rotuloEnvio="Conferir"
        campos={[
          { nome: 'planoId', rotulo: 'Plano', opcoes: Object.fromEntries(planos.map(({ id, nome }) => [id, nome])) },
          {
            nome: 'competencia',
            rotulo: 'Competência',
            tipo: 'month',
            dica: 'São usados os valores mensais programados na ficha de cada participante. Nada é gravado neste passo.',
          },
        ]}
        inicial={{ competencia: hoje().slice(0, 7) }}
        aoEnviar={async (valores) => {
          setPlanoId(valores.planoId);
          setResultado(await chamar<GeracaoCobrancas>('POST', '/api/cobrancas/geracao', { ...valores, simular: true }));
        }}
        aoCancelar={() => void navegar('/cobranca')}
      />
    );
  }

  async function gerar({ competencia }: GeracaoCobrancas) {
    setGerando(true);
    setFalha(null);
    try {
      setResultado(
        await chamar<GeracaoCobrancas>('POST', '/api/cobrancas/geracao', { planoId, competencia, simular: false }),
      );
    } catch (ocorrido) {
      setFalha(mensagemDeErro(ocorrido));
    }
    setGerando(false);
  }

  const { simulada, quantidade } = resultado;
  return (
    <>
      <div className="titulo">
        <h1>{simulada ? 'Conferir antes de gerar' : 'Cobranças geradas'}</h1>
      </div>
      {falha && (
        <p className="erro" role="alert">
          {falha}
        </p>
      )}
      <dl>
        <dt>Plano</dt>
        <dd>{planos.find(({ id }) => id === planoId)?.nome}</dd>
        <dt>Competência</dt>
        <dd>
          {formatarCompetencia(resultado.competencia)}, com vencimento em {formatarData(resultado.vencimento)}
        </dd>
        <dt>{simulada ? 'Cobranças a gerar' : 'Cobranças geradas'}</dt>
        <dd>{quantidade}</dd>
        <dt>Valor total</dt>
        <dd>{formatarReais(resultado.valor)}</dd>
        <dt>Já emitidas antes</dt>
        <dd>{resultado.existentes}</dd>
        <dt>Não cobradas, por desligamento do plano</dt>
        <dd>{resultado.semInscricao}</dd>
      </dl>
      <div className="acoes">
        {simulada && quantidade > 0 && (
          <button type="button" disabled={gerando} onClick={() => void gerar(resultado)}>
            {gerando ? 'Aguarde...' : `Gerar ${quantidade === 1 ? '1 cobrança' : `${quantidade} cobranças`}`}
          </button>
        )}
        {simulada && (
          <button type="button" className="secundario" disabled={gerando} onClick={() => setResultado(null)}>
            Escolher outro mês ou plano
          </button>
        )}
        <Link to="/cobranca">Voltar às cobranças</Link>
      </div>
    </>
  );
}
