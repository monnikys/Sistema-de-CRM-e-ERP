import { createContext, useContext } from 'react';

export type EstadoAutenticacao =
  | { situacao: 'carregando' }
  | { situacao: 'erro'; mensagem: string }
  | { situacao: 'anonimo' }
  | { situacao: 'autenticado' };

export interface Autenticacao {
  estado: EstadoAutenticacao;
  entrar: () => void;
  sair: () => void;
  /** Devolve um token de acesso válido, renovando-o quando estiver perto de expirar. */
  obterToken: () => Promise<string>;
}

export const ContextoAutenticacao = createContext<Autenticacao | null>(null);

export function useAutenticacao(): Autenticacao {
  const autenticacao = useContext(ContextoAutenticacao);
  if (!autenticacao) {
    throw new Error('useAutenticacao deve ser usado dentro de ProvedorAutenticacao');
  }
  return autenticacao;
}
