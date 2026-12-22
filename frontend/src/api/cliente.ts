import { useMemo } from 'react';
import { useAutenticacao } from '../autenticacao/contexto';

/** Erro devolvido pela API, com a mensagem pronta para exibição e os campos inválidos. */
export class ErroApi extends Error {
  readonly situacao: number;
  readonly campos: Record<string, string>;

  constructor(situacao: number, mensagem: string, campos: Record<string, string> = {}) {
    super(mensagem);
    this.situacao = situacao;
    this.campos = campos;
  }
}

type Metodo = 'GET' | 'POST' | 'PUT';

export interface Api {
  chamar: <T>(metodo: Metodo, caminho: string, corpo?: unknown) => Promise<T>;
}

/** Cliente da API do backend, que envia o token do usuário em cada chamada. */
export function useApi(): Api {
  const { obterToken } = useAutenticacao();
  return useMemo(
    () => ({
      chamar: async <T>(metodo: Metodo, caminho: string, corpo?: unknown) => {
        const cabecalhos: Record<string, string> = { Authorization: `Bearer ${await obterToken()}` };
        if (corpo !== undefined) {
          cabecalhos['Content-Type'] = 'application/json';
        }
        const resposta = await fetch(caminho, {
          method: metodo,
          headers: cabecalhos,
          body: corpo === undefined ? undefined : JSON.stringify(corpo),
        });
        if (!resposta.ok) {
          throw await lerErro(resposta);
        }
        return (await resposta.json()) as T;
      },
    }),
    [obterToken],
  );
}

async function lerErro(resposta: Response): Promise<ErroApi> {
  if (resposta.status === 403) {
    return new ErroApi(403, 'Seu perfil não permite esta operação.');
  }
  try {
    const problema = (await resposta.json()) as { detail?: string; campos?: Record<string, string> };
    if (problema.detail && resposta.status < 500) {
      return new ErroApi(resposta.status, problema.detail, problema.campos);
    }
  } catch {
    // Resposta sem corpo ou fora do formato esperado: usa a mensagem genérica.
  }
  return new ErroApi(resposta.status, 'Não foi possível concluir a operação. Tente novamente.');
}

export function mensagemDeErro(erro: unknown): string {
  return erro instanceof ErroApi ? erro.message : 'Não foi possível conectar ao sistema. Tente novamente.';
}
