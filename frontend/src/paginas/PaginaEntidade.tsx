import { useEffect, useState } from 'react';
import { ErroApi, mensagemDeErro, useApi } from '../api/cliente';
import type { Entidade } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { formatarCnpj } from '../formatos';
import { usePermissoes } from '../sessao/contexto';

export function PaginaEntidade() {
  const { chamar } = useApi();
  const { editarEntidade } = usePermissoes();
  // Nulo indica que a entidade ainda não foi cadastrada; indefinido, que a consulta não terminou.
  const [entidade, setEntidade] = useState<Entidade | null>();
  const [erro, setErro] = useState<string>();
  const [editando, setEditando] = useState(false);

  useEffect(() => {
    chamar<Entidade>('GET', '/api/entidade')
      .then(setEntidade)
      .catch((falha: unknown) => {
        if (falha instanceof ErroApi && falha.situacao === 404) {
          setEntidade(null);
        } else {
          setErro(mensagemDeErro(falha));
        }
      });
  }, [chamar]);

  if (entidade === undefined) {
    return <Aguarde erro={erro} />;
  }

  if (editando) {
    return (
      <Formulario
        titulo="Dados da entidade"
        campos={[
          { nome: 'razaoSocial', rotulo: 'Razão social' },
          { nome: 'sigla', rotulo: 'Sigla' },
          { nome: 'cnpj', rotulo: 'CNPJ' },
          { nome: 'codigoPrevic', rotulo: 'Código na Previc', opcional: true },
        ]}
        inicial={
          entidade
            ? {
                razaoSocial: entidade.razaoSocial,
                sigla: entidade.sigla,
                cnpj: formatarCnpj(entidade.cnpj),
                codigoPrevic: entidade.codigoPrevic ?? '',
              }
            : undefined
        }
        aoEnviar={async (valores) => {
          setEntidade(await chamar<Entidade>('PUT', '/api/entidade', { ...valores, versao: entidade?.versao }));
          setEditando(false);
        }}
        aoCancelar={() => setEditando(false)}
      />
    );
  }

  return (
    <>
      <div className="titulo">
        <h1>{entidade?.razaoSocial ?? 'Entidade'}</h1>
        {editarEntidade && (
          <button type="button" onClick={() => setEditando(true)}>
            {entidade ? 'Editar' : 'Cadastrar entidade'}
          </button>
        )}
      </div>
      {entidade ? (
        <dl>
          <dt>Sigla</dt>
          <dd>{entidade.sigla}</dd>
          <dt>CNPJ</dt>
          <dd>{formatarCnpj(entidade.cnpj)}</dd>
          <dt>Código na Previc</dt>
          <dd>{entidade.codigoPrevic ?? 'Não informado'}</dd>
        </dl>
      ) : (
        <p className="vazio">A entidade ainda não foi cadastrada.</p>
      )}
    </>
  );
}
