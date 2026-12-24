import { useState } from 'react';
import { Link } from 'react-router';
import { useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { PlanoResumo, RegraCobranca } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import { formatarDias, formatarPercentual } from '../formatos';
import { usePermissoes } from '../sessao/contexto';

const REGRAS = '/api/cobrancas/regras';

/** Vencimento, encargos e prazos de notificação de cada plano. */
export function PaginaRegrasCobranca() {
  const { chamar } = useApi();
  const { editarFundo } = usePermissoes();
  const { dados: regras, erro, definirDados } = useConsulta<RegraCobranca[]>(REGRAS);
  const { dados: planos, erro: erroPlanos } = useConsulta<PlanoResumo[]>('/api/planos');
  const [edicao, setEdicao] = useState<PlanoResumo | null>(null);

  if (!regras || !planos) {
    return <Aguarde erro={erro ?? erroPlanos} />;
  }

  const regraDe = (planoId: string) => regras.find((regra) => regra.planoId === planoId);

  if (edicao) {
    const atual = regraDe(edicao.id);
    const texto = (valor?: number) => (valor === undefined ? '' : String(valor));
    return (
      <Formulario
        titulo={`Regra de cobrança: ${edicao.nome}`}
        campos={[
          { nome: 'diaVencimento', rotulo: 'Dia do vencimento', tipo: 'number', dica: 'De 1 a 28.' },
          {
            nome: 'mesSeguinte',
            rotulo: 'Mês do vencimento',
            opcoes: { sim: 'Seguinte ao da competência', nao: 'O mesmo da competência' },
          },
          { nome: 'multaPercentual', rotulo: 'Multa por atraso (%)', tipo: 'number', dica: 'Cobrada uma única vez.' },
          { nome: 'jurosMensal', rotulo: 'Juros ao mês (%)', tipo: 'number', dica: 'Simples, contados por dia.' },
          { nome: 'diasNotificacao', rotulo: 'Notificar após (dias de atraso)', tipo: 'number' },
          { nome: 'diasRegularizacao', rotulo: 'Prazo para regularizar (dias)', tipo: 'number' },
        ]}
        inicial={{
          diaVencimento: texto(atual?.diaVencimento),
          mesSeguinte: atual ? (atual.mesSeguinte ? 'sim' : 'nao') : '',
          multaPercentual: texto(atual?.multaPercentual),
          jurosMensal: texto(atual?.jurosMensal),
          diasNotificacao: texto(atual?.diasNotificacao),
          diasRegularizacao: texto(atual?.diasRegularizacao),
        }}
        aoEnviar={async ({ mesSeguinte, ...valores }) => {
          await chamar('PUT', `${REGRAS}/${edicao.id}`, {
            ...valores,
            mesSeguinte: mesSeguinte === 'sim',
            versao: atual?.versao,
          });
          definirDados(await chamar<RegraCobranca[]>('GET', REGRAS));
          setEdicao(null);
        }}
        aoCancelar={() => setEdicao(null)}
      />
    );
  }

  return (
    <>
      <Link to="/cobranca">Voltar às cobranças</Link>
      <div className="titulo">
        <h1>Regras de cobrança dos planos</h1>
      </div>
      <p>Siga o regulamento e o plano de custeio. Uma mudança vale só para as próximas cobranças.</p>
      <Tabela
        colunas={['Plano', 'Vencimento', 'Multa', 'Juros ao mês', 'Notificar após', 'Regularizar em', ...(editarFundo ? ['Ações'] : [])]}
        vazio="Nenhum plano cadastrado."
        linhas={planos.map((plano) => {
          const regra = regraDe(plano.id);
          return {
            id: plano.id,
            celulas: [
              plano.nome,
              regra ? `Dia ${regra.diaVencimento} do ${regra.mesSeguinte ? 'mês seguinte' : 'próprio mês'}` : 'Não definida',
              regra && formatarPercentual(regra.multaPercentual),
              regra && formatarPercentual(regra.jurosMensal),
              regra && formatarDias(regra.diasNotificacao),
              regra && formatarDias(regra.diasRegularizacao),
              ...(editarFundo
                ? [
                    <button key="editar" type="button" className="discreto" onClick={() => setEdicao(plano)}>
                      {regra ? 'Editar' : 'Definir'}
                    </button>,
                  ]
                : []),
            ],
          };
        })}
      />
    </>
  );
}
