import { useState } from 'react';
import { Link } from 'react-router';
import { useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { CobrancaProgramada, CobrancaResumo, Pagina } from '../api/tipos';
import { formatarCompetencia, formatarReais } from '../formatos';
import { CAMPOS_COMPOSICAO, comComposicao, composicaoInicial } from '../paginas/camposCobranca';
import { usePermissoes } from '../sessao/contexto';
import { Aguarde } from './Aguarde';
import { Formulario } from './Formulario';
import { Paginacao } from './Paginacao';
import { Tabela } from './Tabela';
import { TabelaCobrancas } from './TabelaCobrancas';

const PROGRAMADAS = '/api/cobrancas/programadas';

interface Propriedades {
  pessoaId: string;
  /** Inscrições que podem ser cobradas: chave com o plano e o patrocinador, e nome exibido. */
  vinculos: Record<string, string>;
}

/** Cobranças e valores mensais programados, na ficha do participante. */
export function CobrancasDaPessoa({ pessoaId, vinculos }: Propriedades) {
  const { chamar } = useApi();
  const { editarCadastros } = usePermissoes();
  const caminho = `/api/cobrancas/pessoas/${pessoaId}`;
  const [numero, setNumero] = useState(0);
  const { dados: pagina, erro } = useConsulta<Pagina<CobrancaResumo>>(`${caminho}?pagina=${numero}`);
  const {
    dados: programadas,
    erro: erroProgramadas,
    definirDados,
  } = useConsulta<CobrancaProgramada[]>(`${caminho}/programadas`);
  const [edicao, setEdicao] = useState<{ atual?: CobrancaProgramada } | null>(null);

  if (!pagina || !programadas) {
    return (
      <section>
        <h2>Cobranças</h2>
        <Aguarde erro={erro ?? erroProgramadas} />
      </section>
    );
  }

  const chave = (item: CobrancaProgramada) => `${item.planoId}/${item.patrocinadorId}`;
  const usadas = new Set(programadas.map(chave));
  const livres = Object.fromEntries(Object.entries(vinculos).filter(([vinculo]) => !usadas.has(vinculo)));

  if (edicao) {
    const { atual } = edicao;
    const opcoes = atual ? { [chave(atual)]: `${atual.plano} (${atual.patrocinador})` } : livres;
    const chaves = Object.keys(opcoes);
    return (
      <section>
        <Formulario
          titulo={atual ? 'Alterar cobrança mensal' : 'Programar cobrança mensal'}
          campos={[
            { nome: 'vinculo', rotulo: 'Plano', opcoes, bloqueado: Boolean(atual) },
            { nome: 'inicio', rotulo: 'Primeira competência', tipo: 'month' },
            {
              nome: 'fim',
              rotulo: 'Última competência',
              tipo: 'month',
              opcional: true,
              dica: 'Preencha para encerrar a cobrança. As já emitidas não mudam.',
            },
            ...CAMPOS_COMPOSICAO,
          ]}
          inicial={{
            vinculo: chaves.length === 1 ? chaves[0] : '',
            inicio: atual?.inicio ?? '',
            fim: atual?.fim ?? '',
            ...composicaoInicial(atual?.composicao),
          }}
          aoEnviar={async ({ vinculo, ...valores }) => {
            const [planoId, patrocinadorId] = vinculo?.split('/') ?? [];
            const corpo = { ...comComposicao(valores), pessoaId, planoId, patrocinadorId, versao: atual?.versao };
            await (atual ? chamar('PUT', `${PROGRAMADAS}/${atual.id}`, corpo) : chamar('POST', PROGRAMADAS, corpo));
            definirDados(await chamar<CobrancaProgramada[]>('GET', `${caminho}/programadas`));
            setEdicao(null);
          }}
          aoCancelar={() => setEdicao(null)}
        />
      </section>
    );
  }

  return (
    <section>
      <div className="titulo">
        <h2>Cobranças</h2>
        {editarCadastros && (
          <div className="acoes">
            {Object.keys(livres).length > 0 && (
              <button type="button" className="secundario" onClick={() => setEdicao({})}>
                Programar cobrança mensal
              </button>
            )}
            <Link to={`/cobranca/nova?pessoaId=${pessoaId}`}>Nova cobrança avulsa</Link>
          </div>
        )}
      </div>
      {programadas.length > 0 && (
        <Tabela
          colunas={['Cobrança mensal', 'Valor', 'Período', ...(editarCadastros ? ['Ações'] : [])]}
          vazio=""
          linhas={programadas.map((item) => ({
            id: item.id,
            celulas: [
              `${item.plano} (${item.patrocinador})`,
              formatarReais(item.valor),
              item.fim
                ? `De ${formatarCompetencia(item.inicio)} a ${formatarCompetencia(item.fim)}`
                : `Desde ${formatarCompetencia(item.inicio)}`,
              ...(editarCadastros
                ? [
                    <button key="alterar" type="button" className="discreto" onClick={() => setEdicao({ atual: item })}>
                      Alterar
                    </button>,
                  ]
                : []),
            ],
          }))}
        />
      )}
      <TabelaCobrancas cobrancas={pagina.itens} vazio="Nenhuma cobrança emitida." />
      <Paginacao pagina={pagina} aoMudar={setNumero} />
    </section>
  );
}
