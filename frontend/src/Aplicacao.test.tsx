import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { Aplicacao } from './Aplicacao';
import { ContextoAutenticacao, type Autenticacao, type EstadoAutenticacao } from './autenticacao/contexto';

function renderizar(estado: EstadoAutenticacao, sobrescritas: Partial<Autenticacao> = {}) {
  const autenticacao: Autenticacao = {
    estado,
    entrar: vi.fn(),
    sair: vi.fn(),
    obterToken: vi.fn().mockResolvedValue('token-de-teste'),
    ...sobrescritas,
  };
  render(
    <ContextoAutenticacao.Provider value={autenticacao}>
      <Aplicacao />
    </ContextoAutenticacao.Provider>,
  );
  return autenticacao;
}

describe('Aplicacao', () => {
  afterEach(() => vi.unstubAllGlobals());

  it('mostra a tela de entrada para usuário não autenticado', async () => {
    const autenticacao = renderizar({ situacao: 'anonimo' });

    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }));

    expect(autenticacao.entrar).toHaveBeenCalledOnce();
  });

  it('mostra o nome e os perfis do usuário autenticado', async () => {
    const resposta = { login: 'gestora.teste', nome: 'Gestora de Teste', perfis: ['gestor', 'offline_access'] };
    const buscar = vi.fn().mockResolvedValue(new Response(JSON.stringify(resposta)));
    vi.stubGlobal('fetch', buscar);

    renderizar({ situacao: 'autenticado' });

    expect(await screen.findByText('Gestora de Teste')).toBeInTheDocument();
    expect(screen.getByText('Perfis: Gestor')).toBeInTheDocument();
    expect(buscar).toHaveBeenCalledWith('/api/sessao', {
      headers: { Authorization: 'Bearer token-de-teste' },
    });
  });

  it('avisa quando o serviço de login não responde', () => {
    renderizar({ situacao: 'erro', mensagem: 'Não foi possível conectar ao serviço de login.' });

    expect(screen.getByRole('alert')).toHaveTextContent('Não foi possível conectar ao serviço de login.');
  });
});
