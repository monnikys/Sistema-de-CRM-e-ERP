import { afterEach, describe, expect, it } from 'vitest';
import { lerConfiguracaoIdentidade } from './configuracao';

describe('configuração da identidade', () => {
  afterEach(() => {
    delete window.configuracaoPlataforma;
  });

  it('usa os valores do ambiente do fundo', () => {
    window.configuracaoPlataforma = {
      identidadeUrl: 'https://identidade.fundo.exemplo',
      identidadeRealm: 'fundo',
      identidadeCliente: 'interface',
    };
    expect(lerConfiguracaoIdentidade()).toEqual({
      url: 'https://identidade.fundo.exemplo',
      realm: 'fundo',
      clientId: 'interface',
    });
  });

  it('usa o ambiente local quando nada foi configurado', () => {
    window.configuracaoPlataforma = {};
    expect(lerConfiguracaoIdentidade().url).toBe('http://localhost:8180');
  });
});
