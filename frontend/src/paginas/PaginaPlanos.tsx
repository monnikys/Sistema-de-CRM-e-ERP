import { useState } from 'react';
import { Link, useNavigate } from 'react-router';
import { useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Plano, PlanoResumo } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import { formatarCnpb, MODALIDADES, SITUACOES_PLANO } from '../formatos';
import { usePermissoes } from '../sessao/contexto';
import { CAMPOS_PLANO } from './camposPlano';

export function PaginaPlanos() {
  const { chamar } = useApi();
  const navegar = useNavigate();
  const { editarCadastros } = usePermissoes();
  const { dados: planos, erro } = useConsulta<PlanoResumo[]>('/api/planos');
  const [incluindo, setIncluindo] = useState(false);

  if (!planos) {
    return <Aguarde erro={erro} />;
  }

  if (incluindo) {
    return (
      <Formulario
        titulo="Novo plano"
        campos={CAMPOS_PLANO}
        aoEnviar={async (valores) => {
          const plano = await chamar<Plano>('POST', '/api/planos', valores);
          await navegar(`/planos/${plano.id}`);
        }}
        aoCancelar={() => setIncluindo(false)}
      />
    );
  }

  return (
    <>
      <div className="titulo">
        <h1>Planos de benefícios</h1>
        {editarCadastros && (
          <button type="button" onClick={() => setIncluindo(true)}>
            Novo plano
          </button>
        )}
      </div>
      <Tabela
        colunas={['Plano', 'CNPB', 'Modalidade', 'Situação']}
        vazio="Nenhum plano cadastrado."
        linhas={planos.map((plano) => ({
          id: plano.id,
          celulas: [
            <Link key="nome" to={`/planos/${plano.id}`}>
              {plano.nome}
            </Link>,
            formatarCnpb(plano.cnpb),
            MODALIDADES[plano.modalidade],
            SITUACOES_PLANO[plano.situacao],
          ],
        }))}
      />
    </>
  );
}
