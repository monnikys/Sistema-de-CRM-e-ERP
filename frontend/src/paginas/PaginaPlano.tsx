import { useState } from 'react';
import { Link, useParams } from 'react-router';
import { useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Convenio, Patrocinador, Plano, Regulamento } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import { formatarCnpb, formatarData, MODALIDADES, SITUACOES_PLANO, TIPOS_PATROCINADOR } from '../formatos';
import { usePermissoes } from '../sessao/contexto';
import { CAMPOS_PLANO } from './camposPlano';

type Edicao =
  | { tipo: 'plano' }
  | { tipo: 'regulamento'; atual?: Regulamento }
  | { tipo: 'convenio'; atual?: Convenio };

export function PaginaPlano() {
  const caminho = `/api/planos/${useParams().id}`;
  const { chamar } = useApi();
  const { editarCadastros } = usePermissoes();
  const { dados: plano, erro, definirDados } = useConsulta<Plano>(caminho);
  const { dados: patrocinadores } = useConsulta<Patrocinador[]>('/api/patrocinadores');
  const [edicao, setEdicao] = useState<Edicao | null>(null);

  if (!plano) {
    return <Aguarde erro={erro} />;
  }

  const fechar = () => setEdicao(null);

  /** Grava o plano ou um item dele; a API sempre devolve o plano atualizado. */
  async function gravar(metodo: 'POST' | 'PUT', endereco: string, corpo: unknown) {
    definirDados(await chamar<Plano>(metodo, endereco, corpo));
    fechar();
  }

  if (edicao?.tipo === 'plano') {
    return (
      <Formulario
        titulo="Editar plano"
        campos={CAMPOS_PLANO}
        inicial={{
          nome: plano.nome,
          cnpb: formatarCnpb(plano.cnpb),
          modalidade: plano.modalidade,
          dataInicio: plano.dataInicio,
          situacao: plano.situacao,
          dataFechamento: plano.dataFechamento ?? '',
        }}
        aoEnviar={(valores) => gravar('PUT', caminho, { ...valores, versao: plano.versao })}
        aoCancelar={fechar}
      />
    );
  }

  if (edicao?.tipo === 'regulamento') {
    const { atual } = edicao;
    return (
      <Formulario
        titulo={atual ? 'Editar regulamento' : 'Novo regulamento'}
        campos={[
          { nome: 'identificacao', rotulo: 'Identificação' },
          {
            nome: 'inicioVigencia',
            rotulo: 'Início da vigência',
            tipo: 'date',
            dica: 'O regulamento anterior vale até a véspera desta data.',
          },
        ]}
        inicial={atual && { identificacao: atual.identificacao, inicioVigencia: atual.inicioVigencia }}
        aoEnviar={(valores) =>
          atual
            ? gravar('PUT', `${caminho}/regulamentos/${atual.id}`, valores)
            : gravar('POST', `${caminho}/regulamentos`, valores)
        }
        aoCancelar={fechar}
      />
    );
  }

  if (edicao?.tipo === 'convenio') {
    const { atual } = edicao;
    const vinculados = new Set(plano.convenios.map((convenio) => convenio.patrocinadorId));
    const disponiveis = (patrocinadores ?? []).filter(({ id }) => id === atual?.patrocinadorId || !vinculados.has(id));
    return (
      <Formulario
        titulo={atual ? 'Editar convênio de adesão' : 'Vincular patrocinador'}
        campos={[
          {
            nome: 'patrocinadorId',
            rotulo: 'Patrocinador ou instituidor',
            opcoes: Object.fromEntries(disponiveis.map(({ id, razaoSocial }) => [id, razaoSocial])),
            bloqueado: atual !== undefined,
          },
          { nome: 'dataInicio', rotulo: 'Início do convênio', tipo: 'date' },
          { nome: 'dataFim', rotulo: 'Fim do convênio', tipo: 'date', opcional: true },
        ]}
        inicial={
          atual && {
            patrocinadorId: atual.patrocinadorId,
            dataInicio: atual.dataInicio,
            dataFim: atual.dataFim ?? '',
          }
        }
        aoEnviar={(valores) =>
          atual
            ? gravar('PUT', `${caminho}/convenios/${atual.id}`, valores)
            : gravar('POST', `${caminho}/convenios`, valores)
        }
        aoCancelar={fechar}
      />
    );
  }

  const botaoEditar = (nova: Edicao) => (
    <button key="editar" type="button" className="discreto" onClick={() => setEdicao(nova)}>
      Editar
    </button>
  );
  const colunaAcoes = editarCadastros ? ['Ações'] : [];

  return (
    <>
      <Link to="/planos">Voltar aos planos</Link>
      <div className="titulo">
        <h1>{plano.nome}</h1>
        {editarCadastros && (
          <button type="button" onClick={() => setEdicao({ tipo: 'plano' })}>
            Editar plano
          </button>
        )}
      </div>
      <dl>
        <dt>CNPB</dt>
        <dd>{formatarCnpb(plano.cnpb)}</dd>
        <dt>Modalidade</dt>
        <dd>{MODALIDADES[plano.modalidade]}</dd>
        <dt>Situação</dt>
        <dd>
          {SITUACOES_PLANO[plano.situacao]}
          {plano.dataFechamento && `, sem novas adesões desde ${formatarData(plano.dataFechamento)}`}
        </dd>
        <dt>Início</dt>
        <dd>{formatarData(plano.dataInicio)}</dd>
      </dl>

      <section>
        <div className="titulo">
          <h2>Regulamentos</h2>
          {editarCadastros && (
            <button type="button" className="secundario" onClick={() => setEdicao({ tipo: 'regulamento' })}>
              Novo regulamento
            </button>
          )}
        </div>
        <Tabela
          colunas={['Identificação', 'Início da vigência', 'Fim da vigência', 'Situação', ...colunaAcoes]}
          vazio="Nenhum regulamento cadastrado."
          linhas={plano.regulamentos.map((regulamento) => ({
            id: regulamento.id,
            celulas: [
              regulamento.identificacao,
              formatarData(regulamento.inicioVigencia),
              formatarData(regulamento.fimVigencia) || 'Sem data',
              regulamento.vigente ? <strong key="vigente">Vigente</strong> : 'Fora de vigência',
              ...(editarCadastros ? [botaoEditar({ tipo: 'regulamento', atual: regulamento })] : []),
            ],
          }))}
        />
      </section>

      <section>
        <div className="titulo">
          <h2>Patrocinadores e instituidores</h2>
          {editarCadastros && (
            <button type="button" className="secundario" onClick={() => setEdicao({ tipo: 'convenio' })}>
              Vincular patrocinador
            </button>
          )}
        </div>
        <Tabela
          colunas={['Razão social', 'Tipo', 'Início do convênio', 'Fim do convênio', ...colunaAcoes]}
          vazio="Nenhum patrocinador vinculado."
          linhas={plano.convenios.map((convenio) => ({
            id: convenio.id,
            celulas: [
              convenio.razaoSocial,
              TIPOS_PATROCINADOR[convenio.tipo],
              formatarData(convenio.dataInicio),
              formatarData(convenio.dataFim) || 'Sem data',
              ...(editarCadastros ? [botaoEditar({ tipo: 'convenio', atual: convenio })] : []),
            ],
          }))}
        />
      </section>
    </>
  );
}
