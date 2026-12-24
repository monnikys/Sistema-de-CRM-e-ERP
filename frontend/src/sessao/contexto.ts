import { createContext, useContext } from 'react';
import type { UsuarioAutenticado } from '../api/tipos';

export const ContextoSessao = createContext<UsuarioAutenticado | null>(null);

/** Permissões usadas para mostrar ou esconder ações. A verificação que vale é a do backend. */
export function permissoesDe(usuario: UsuarioAutenticado | null | undefined) {
  const possui = (...perfis: string[]) => perfis.some((perfil) => usuario?.perfis.includes(perfil));
  const editarCadastros = possui('administrador', 'gestor');
  return {
    editarEntidade: possui('administrador'),
    /** Alterar participantes e inscrições que o usuário pode ver. */
    editarCadastros,
    /** Alterar o que vale para o fundo todo: planos, patrocinadores, novas pessoas e cargas. */
    editarFundo: editarCadastros && !usuario?.acessoRestrito,
    verParticipantes: possui('administrador', 'gestor', 'atendente', 'encarregado', 'rh-patrocinador'),
    /** Trabalhar o funil de adesão; analisar propostas exige também editar cadastros. */
    verAdesao: possui('administrador', 'gestor', 'atendente'),
    /** Registrar e responder atendimentos; alterar prazos exige também editar cadastros. */
    verAtendimento: possui('administrador', 'gestor', 'atendente'),
    /** Consultar cobranças e registrar contatos; emitir e receber exige também editar cadastros. */
    verCobranca: possui('administrador', 'gestor', 'atendente'),
    verAuditoria: possui('administrador', 'auditor'),
    verPrivacidade: possui('administrador', 'encarregado'),
    administrarAcessos: possui('administrador'),
  };
}

export function usePermissoes() {
  return permissoesDe(useContext(ContextoSessao));
}
