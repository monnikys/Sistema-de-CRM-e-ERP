export interface UsuarioAutenticado {
  login: string;
  nome: string | null;
  perfis: string[];
}

/** Consulta no backend os dados do usuário autenticado. */
export async function buscarUsuarioAtual(token: string): Promise<UsuarioAutenticado> {
  const resposta = await fetch('/api/sessao', {
    headers: { Authorization: `Bearer ${token}` },
  });
  if (!resposta.ok) {
    throw new Error(`Falha ao consultar a sessão (código ${resposta.status}).`);
  }
  return (await resposta.json()) as UsuarioAutenticado;
}
