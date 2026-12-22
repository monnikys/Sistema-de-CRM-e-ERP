import { useState } from 'react';
import { useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Patrocinador } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import { formatarCnpj, TIPOS_PATROCINADOR } from '../formatos';
import { usePermissoes } from '../sessao/contexto';

const CAMINHO = '/api/patrocinadores';

export function PaginaPatrocinadores() {
  const { chamar } = useApi();
  const { editarCadastros } = usePermissoes();
  const { dados: patrocinadores, erro, definirDados } = useConsulta<Patrocinador[]>(CAMINHO);
  const [edicao, setEdicao] = useState<Patrocinador | 'novo' | null>(null);

  if (!patrocinadores) {
    return <Aguarde erro={erro} />;
  }

  if (edicao) {
    const atual = edicao === 'novo' ? null : edicao;
    return (
      <Formulario
        titulo={atual ? 'Editar patrocinador' : 'Novo patrocinador'}
        campos={[
          { nome: 'razaoSocial', rotulo: 'Razão social' },
          { nome: 'cnpj', rotulo: 'CNPJ' },
          { nome: 'tipo', rotulo: 'Tipo', opcoes: TIPOS_PATROCINADOR },
        ]}
        inicial={
          atual ? { razaoSocial: atual.razaoSocial, cnpj: formatarCnpj(atual.cnpj), tipo: atual.tipo } : undefined
        }
        aoEnviar={async (valores) => {
          if (atual) {
            await chamar('PUT', `${CAMINHO}/${atual.id}`, { ...valores, versao: atual.versao });
          } else {
            await chamar('POST', CAMINHO, valores);
          }
          definirDados(await chamar<Patrocinador[]>('GET', CAMINHO));
          setEdicao(null);
        }}
        aoCancelar={() => setEdicao(null)}
      />
    );
  }

  return (
    <>
      <div className="titulo">
        <h1>Patrocinadores e instituidores</h1>
        {editarCadastros && (
          <button type="button" onClick={() => setEdicao('novo')}>
            Novo patrocinador
          </button>
        )}
      </div>
      <Tabela
        colunas={['Razão social', 'CNPJ', 'Tipo', ...(editarCadastros ? ['Ações'] : [])]}
        vazio="Nenhum patrocinador cadastrado."
        linhas={patrocinadores.map((patrocinador) => ({
          id: patrocinador.id,
          celulas: [
            patrocinador.razaoSocial,
            formatarCnpj(patrocinador.cnpj),
            TIPOS_PATROCINADOR[patrocinador.tipo],
            ...(editarCadastros
              ? [
                  <button key="editar" type="button" className="discreto" onClick={() => setEdicao(patrocinador)}>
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
