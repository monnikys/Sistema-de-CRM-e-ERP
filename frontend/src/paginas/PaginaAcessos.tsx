import { useState } from 'react';
import { ErroApi, mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Autorizacao, Patrocinador, PlanoResumo } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';

const CAMINHO = '/api/autorizacoes';

/** Restrição de usuários a planos e patrocinadores. */
export function PaginaAcessos() {
  const { chamar } = useApi();
  const { dados: autorizacoes, erro, definirDados } = useConsulta<Autorizacao[]>(CAMINHO);
  const { dados: planos, erro: erroPlanos } = useConsulta<PlanoResumo[]>('/api/planos');
  const { dados: patrocinadores, erro: erroPatrocinadores } = useConsulta<Patrocinador[]>('/api/patrocinadores');
  const [incluindo, setIncluindo] = useState(false);
  const [aviso, setAviso] = useState<string | null>(null);
  const [aConfirmar, setAConfirmar] = useState<string | null>(null);

  if (!autorizacoes || !planos || !patrocinadores) {
    return <Aguarde erro={erro ?? erroPlanos ?? erroPatrocinadores} />;
  }

  const nomesPlanos = Object.fromEntries(planos.map(({ id, nome }) => [id, nome]));
  const nomesPatrocinadores = Object.fromEntries(patrocinadores.map(({ id, razaoSocial }) => [id, razaoSocial]));

  async function recarregar() {
    definirDados(await chamar<Autorizacao[]>('GET', CAMINHO));
  }

  async function remover(id: string, confirmada: boolean) {
    setAviso(null);
    setAConfirmar(null);
    try {
      await chamar('DELETE', `${CAMINHO}/${id}${confirmada ? '?confirmada=true' : ''}`);
      await recarregar();
    } catch (falha) {
      setAviso(mensagemDeErro(falha));
      // A API pede confirmação para remover a última autorização de um usuário.
      if (falha instanceof ErroApi && falha.situacao === 422) {
        setAConfirmar(id);
      }
    }
  }

  if (incluindo) {
    return (
      <Formulario
        titulo="Nova autorização"
        campos={[
          { nome: 'login', rotulo: 'Usuário', dica: 'Nome de usuário usado no login, sem senha' },
          { nome: 'planoId', rotulo: 'Plano', opcoes: nomesPlanos, opcional: true, textoVazio: 'Todos' },
          {
            nome: 'patrocinadorId',
            rotulo: 'Patrocinador ou instituidor',
            opcoes: nomesPatrocinadores,
            opcional: true,
            textoVazio: 'Todos',
          },
        ]}
        aoEnviar={async (valores) => {
          await chamar('POST', CAMINHO, valores);
          await recarregar();
          setIncluindo(false);
        }}
        aoCancelar={() => setIncluindo(false)}
      />
    );
  }

  return (
    <>
      <div className="titulo">
        <h1>Acesso por plano e patrocinador</h1>
        <button type="button" onClick={() => setIncluindo(true)}>
          Nova autorização
        </button>
      </div>
      <p>
        Um usuário com autorizações vê somente o que está nelas. O RH de um patrocinador só vê participantes depois de
        autorizado; gestores e atendentes sem autorização veem todo o fundo.
      </p>
      {aviso && (
        <p className="erro" role="alert">
          {aviso}{' '}
          {aConfirmar && (
            <button type="button" className="discreto" onClick={() => void remover(aConfirmar, true)}>
              Remover mesmo assim
            </button>
          )}
        </p>
      )}
      <Tabela
        colunas={['Usuário', 'Plano', 'Patrocinador', 'Ações']}
        vazio="Nenhum usuário com acesso restrito."
        linhas={autorizacoes.map(({ id, login, planoId, patrocinadorId }) => ({
          id,
          celulas: [
            login,
            planoId ? nomesPlanos[planoId] : 'Todos',
            patrocinadorId ? nomesPatrocinadores[patrocinadorId] : 'Todos',
            <button key="remover" type="button" className="discreto" onClick={() => void remover(id, false)}>
              Remover
            </button>,
          ],
        }))}
      />
    </>
  );
}
