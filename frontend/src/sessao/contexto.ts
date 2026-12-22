import { createContext, useContext } from 'react';
import type { UsuarioAutenticado } from '../api/tipos';

export const ContextoSessao = createContext<UsuarioAutenticado | null>(null);

/** Permissões usadas para mostrar ou esconder ações. A verificação que vale é a do backend. */
export function usePermissoes() {
  const perfis = useContext(ContextoSessao)?.perfis ?? [];
  const administrador = perfis.includes('administrador');
  return { editarEntidade: administrador, editarCadastros: administrador || perfis.includes('gestor') };
}
