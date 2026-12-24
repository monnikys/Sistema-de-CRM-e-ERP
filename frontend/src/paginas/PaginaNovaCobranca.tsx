import { useState } from 'react';
import { useNavigate, useSearchParams } from 'react-router';
import { useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Cobranca, Participante, Patrocinador, Plano, PlanoResumo } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { hoje } from '../formatos';
import { CAMPOS_COMPOSICAO, comComposicao } from './camposCobranca';

/** Cobrança avulsa: do participante, quando a página é aberta pela ficha dele, ou do patrocinador. */
export function PaginaNovaCobranca() {
  const [parametros] = useSearchParams();
  const pessoaId = parametros.get('pessoaId');
  return pessoaId ? <DoParticipante key={pessoaId} pessoaId={pessoaId} /> : <DoPatrocinador />;
}

function DoParticipante({ pessoaId }: { pessoaId: string }) {
  const { dados: participante, erro } = useConsulta<Participante>(`/api/participantes/${pessoaId}`);
  const { dados: planos, erro: erroPlanos } = useConsulta<PlanoResumo[]>('/api/planos');
  const { dados: patrocinadores, erro: erroPatrocinadores } = useConsulta<Patrocinador[]>('/api/patrocinadores');
  if (!participante || !planos || !patrocinadores) {
    return <Aguarde erro={erro ?? erroPlanos ?? erroPatrocinadores} />;
  }
  return (
    <Emissao
      titulo={`Nova cobrança: ${participante.nome}`}
      pessoaId={pessoaId}
      rotuloVinculo="Plano"
      vinculos={Object.fromEntries(
        participante.inscricoes.map(({ planoId, patrocinadorId }) => [
          `${planoId}/${patrocinadorId}`,
          `${planos.find(({ id }) => id === planoId)?.nome} (${patrocinadores.find(({ id }) => id === patrocinadorId)?.razaoSocial})`,
        ]),
      )}
      voltarPara={`/participantes/${pessoaId}`}
    />
  );
}

/** Em dois passos, pois os patrocinadores dependem do plano. */
function DoPatrocinador() {
  const { chamar } = useApi();
  const navegar = useNavigate();
  const { dados: planos, erro } = useConsulta<PlanoResumo[]>('/api/planos');
  const [plano, setPlano] = useState<Plano | null>(null);
  if (!planos) {
    return <Aguarde erro={erro} />;
  }
  if (!plano) {
    return (
      <Formulario
        key="plano"
        titulo="Cobrar patrocinador: escolha o plano"
        rotuloEnvio="Continuar"
        campos={[
          { nome: 'planoId', rotulo: 'Plano', opcoes: Object.fromEntries(planos.map(({ id, nome }) => [id, nome])) },
        ]}
        aoEnviar={async ({ planoId }) => setPlano(await chamar<Plano>('GET', `/api/planos/${planoId}`))}
        aoCancelar={() => void navegar('/cobranca')}
      />
    );
  }
  return (
    <Emissao
      key="emissao"
      titulo={`Cobrar patrocinador: ${plano.nome}`}
      rotuloVinculo="Patrocinador"
      vinculos={Object.fromEntries(
        plano.convenios.map(({ patrocinadorId, razaoSocial }) => [`${plano.id}/${patrocinadorId}`, razaoSocial]),
      )}
      voltarPara="/cobranca"
    />
  );
}

interface PropriedadesEmissao {
  titulo: string;
  pessoaId?: string;
  rotuloVinculo: string;
  /** Chave com o plano e o patrocinador, e nome exibido. */
  vinculos: Record<string, string>;
  voltarPara: string;
}

function Emissao({ titulo, pessoaId, rotuloVinculo, vinculos, voltarPara }: PropriedadesEmissao) {
  const { chamar } = useApi();
  const navegar = useNavigate();
  const chaves = Object.keys(vinculos);
  return (
    <Formulario
      titulo={titulo}
      rotuloEnvio="Emitir"
      campos={[
        { nome: 'vinculo', rotulo: rotuloVinculo, opcoes: vinculos },
        { nome: 'competencia', rotulo: 'Competência', tipo: 'month' },
        {
          nome: 'vencimento',
          rotulo: 'Vencimento',
          tipo: 'date',
          opcional: true,
          dica: 'Em branco, vale o dia definido na regra do plano.',
        },
        ...CAMPOS_COMPOSICAO.map((campo) =>
          !pessoaId && campo.nome === 'composicao.contribuicaoParticipante'
            ? { ...campo, dica: 'Total descontado em folha dos participantes.' }
            : campo,
        ),
        { nome: 'descricao', rotulo: 'Descrição', tipo: 'textarea', opcional: true },
      ]}
      inicial={{ vinculo: chaves.length === 1 ? chaves[0] : '', competencia: hoje().slice(0, 7) }}
      aoEnviar={async ({ vinculo, ...valores }) => {
        const [planoId, patrocinadorId] = vinculo?.split('/') ?? [];
        const criada = await chamar<Cobranca>('POST', '/api/cobrancas', {
          ...comComposicao(valores),
          pessoaId,
          planoId,
          patrocinadorId,
        });
        await navegar(`/cobranca/${criada.id}`);
      }}
      aoCancelar={() => void navegar(voltarPara)}
    />
  );
}
