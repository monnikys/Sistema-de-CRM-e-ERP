import { useState } from 'react';
import { Link } from 'react-router';
import { useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { AssuntoAtendimento } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import { formatarDias } from '../formatos';
import { usePermissoes } from '../sessao/contexto';

const ASSUNTOS = '/api/atendimentos/assuntos';

/** Assuntos de atendimento e prazo de resposta de cada um. */
export function PaginaAssuntos() {
  const { chamar } = useApi();
  const { editarFundo } = usePermissoes();
  const { dados: assuntos, erro, definirDados } = useConsulta<AssuntoAtendimento[]>(ASSUNTOS);
  const [edicao, setEdicao] = useState<{ atual?: AssuntoAtendimento } | null>(null);

  if (!assuntos) {
    return <Aguarde erro={erro} />;
  }

  if (edicao) {
    const { atual } = edicao;
    return (
      <Formulario
        titulo={atual ? 'Editar assunto' : 'Novo assunto'}
        campos={[
          { nome: 'nome', rotulo: 'Assunto' },
          {
            nome: 'prazoDias',
            rotulo: 'Prazo em dias corridos',
            tipo: 'number',
            dica: 'Vale para os próximos registros. Em pedidos de informação, o limite é de 30 dias.',
          },
          { nome: 'ativo', rotulo: 'Disponível para novos atendimentos?', opcoes: { sim: 'Sim', nao: 'Não' } },
        ]}
        inicial={{
          nome: atual?.nome ?? '',
          prazoDias: atual ? String(atual.prazoDias) : '',
          ativo: (atual?.ativo ?? true) ? 'sim' : 'nao',
        }}
        aoEnviar={async ({ nome, prazoDias, ativo }) => {
          const corpo = { nome, prazoDias, ativo: ativo === 'sim', versao: atual?.versao };
          await (atual ? chamar('PUT', `${ASSUNTOS}/${atual.id}`, corpo) : chamar('POST', ASSUNTOS, corpo));
          definirDados(await chamar<AssuntoAtendimento[]>('GET', ASSUNTOS));
          setEdicao(null);
        }}
        aoCancelar={() => setEdicao(null)}
      />
    );
  }

  return (
    <>
      <Link to="/atendimento">Voltar aos atendimentos</Link>
      <div className="titulo">
        <h1>Assuntos e prazos</h1>
        {editarFundo && (
          <button type="button" onClick={() => setEdicao({})}>
            Novo assunto
          </button>
        )}
      </div>
      <Tabela
        colunas={['Assunto', 'Prazo', 'Situação', ...(editarFundo ? ['Ações'] : [])]}
        vazio="Nenhum assunto cadastrado."
        linhas={assuntos.map((assunto) => ({
          id: assunto.id,
          celulas: [
            assunto.nome,
            formatarDias(assunto.prazoDias),
            assunto.ativo ? 'Ativo' : 'Inativo',
            ...(editarFundo
              ? [
                  <button key="editar" type="button" className="discreto" onClick={() => setEdicao({ atual: assunto })}>
                    Editar
                  </button>,
                ]
              : []),
          ],
        }))}
      />
    </>
  );
}
