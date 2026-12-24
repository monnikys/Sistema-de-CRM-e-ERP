import { fireEvent, render, screen, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter } from 'react-router';
import { afterEach, describe, expect, it, vi } from 'vitest';
import { Aplicacao } from './Aplicacao';
import { ContextoAutenticacao, type Autenticacao, type EstadoAutenticacao } from './autenticacao/contexto';

function renderizar(estado: EstadoAutenticacao, endereco = '/') {
  const autenticacao: Autenticacao = {
    estado,
    entrar: vi.fn(),
    sair: vi.fn(),
    obterToken: vi.fn().mockResolvedValue('token-de-teste'),
  };
  render(
    <MemoryRouter initialEntries={[endereco]}>
      <ContextoAutenticacao.Provider value={autenticacao}>
        <Aplicacao />
      </ContextoAutenticacao.Provider>
    </MemoryRouter>,
  );
  return autenticacao;
}

type Resposta = { situacao?: number; corpo: unknown };

/** Simula o backend: cada chave é o método e o caminho, como em "GET /api/planos". */
function simularApi(perfis: string[], respostas: Record<string, Resposta>, acessoRestrito = false) {
  const todas: Record<string, Resposta> = {
    'GET /api/sessao': { corpo: { login: 'gestora.teste', nome: 'Gestora de Teste', perfis, acessoRestrito } },
    ...respostas,
  };
  const buscar = vi.fn((caminho: string, opcoes: RequestInit) => {
    const resposta = todas[`${opcoes.method} ${caminho}`];
    if (!resposta) {
      throw new Error(`Chamada inesperada: ${opcoes.method} ${caminho}`);
    }
    return Promise.resolve(new Response(JSON.stringify(resposta.corpo), { status: resposta.situacao ?? 200 }));
  });
  vi.stubGlobal('fetch', buscar);
  return buscar;
}

const PLANO = {
  id: 'p1',
  cnpb: '2006000222',
  nome: 'Plano CD',
  modalidade: 'CD',
  situacao: 'ATIVO',
  dataInicio: '2006-01-01',
  dataFechamento: null,
  versao: 3,
  regulamentos: [
    { id: 'r1', identificacao: 'Original', inicioVigencia: '2006-01-01', fimVigencia: '2019-12-31', vigente: false },
    { id: 'r2', identificacao: 'Atual', inicioVigencia: '2020-01-01', fimVigencia: null, vigente: true },
  ],
  convenios: [],
};

describe('Aplicacao', () => {
  afterEach(() => vi.unstubAllGlobals());

  it('mostra a tela de entrada para usuário não autenticado', async () => {
    const autenticacao = renderizar({ situacao: 'anonimo' });

    await userEvent.click(screen.getByRole('button', { name: 'Entrar' }));

    expect(autenticacao.entrar).toHaveBeenCalledOnce();
  });

  it('avisa quando o serviço de login não responde', () => {
    renderizar({ situacao: 'erro', mensagem: 'Não foi possível conectar ao serviço de login.' });

    expect(screen.getByRole('alert')).toHaveTextContent('Não foi possível conectar ao serviço de login.');
  });

  it('mostra o usuário, o perfil e a entidade, e envia o token', async () => {
    const buscar = simularApi(['gestor', 'offline_access'], {
      'GET /api/entidade': {
        corpo: { cnpj: '12ABC34501DE35', razaoSocial: 'Fundo Exemplo', sigla: 'FEX', codigoPrevic: null, versao: 0 },
      },
    });
    renderizar({ situacao: 'autenticado' });

    expect(await screen.findByRole('heading', { name: 'Fundo Exemplo' })).toBeInTheDocument();
    expect(screen.getByText('12.ABC.345/01DE-35')).toBeInTheDocument();
    expect(screen.getByText('Gestora de Teste')).toBeInTheDocument();
    expect(screen.getByText('Gestor')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Editar' })).not.toBeInTheDocument();
    expect(buscar).toHaveBeenCalledWith(
      '/api/sessao',
      expect.objectContaining({ headers: { Authorization: 'Bearer token-de-teste' } }),
    );
  });

  it('orienta o usuário sem perfil de acesso', async () => {
    simularApi(['offline_access'], {});
    renderizar({ situacao: 'autenticado' });

    expect(await screen.findByRole('alert')).toHaveTextContent('ainda não tem um perfil de acesso');
    expect(screen.queryByRole('navigation')).not.toBeInTheDocument();
  });

  it('mostra os erros de cada campo e preserva o que foi digitado', async () => {
    simularApi(['gestor'], {
      'GET /api/patrocinadores': { corpo: [] },
      'POST /api/patrocinadores': {
        situacao: 400,
        corpo: { detail: 'Verifique os campos informados.', campos: { cnpj: 'CNPJ inválido' } },
      },
    });
    renderizar({ situacao: 'autenticado' }, '/patrocinadores');

    await userEvent.click(await screen.findByRole('button', { name: 'Novo patrocinador' }));
    await userEvent.type(screen.getByLabelText('Razão social'), 'Empresa');
    await userEvent.type(screen.getByLabelText('CNPJ'), '123');
    await userEvent.selectOptions(screen.getByLabelText('Tipo'), 'Patrocinador');
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(await screen.findByText('CNPJ inválido')).toBeInTheDocument();
    expect(screen.getByLabelText('CNPJ')).toBeInvalid();
    expect(screen.getByLabelText('Razão social')).toHaveValue('Empresa');
  });

  it('pede a data de fechamento só para plano que não está ativo e envia a versão lida', async () => {
    const buscar = simularApi(['gestor'], {
      'GET /api/planos/p1': { corpo: PLANO },
      'GET /api/patrocinadores': { corpo: [] },
      'PUT /api/planos/p1': { corpo: { ...PLANO, situacao: 'EM_EXTINCAO', dataFechamento: '2024-01-31' } },
    });
    renderizar({ situacao: 'autenticado' }, '/planos/p1');

    await userEvent.click(await screen.findByRole('button', { name: 'Editar plano' }));
    expect(screen.queryByLabelText('Fechado a novas adesões em')).not.toBeInTheDocument();
    await userEvent.selectOptions(screen.getByLabelText('Situação'), 'Em extinção');
    await userEvent.type(screen.getByLabelText('Fechado a novas adesões em'), '2024-01-31');
    await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));

    expect(await screen.findByText('Em extinção, sem novas adesões desde 31/01/2024')).toBeInTheDocument();
    const [, opcoes] = buscar.mock.calls.find(([, { method }]) => method === 'PUT')!;
    expect(JSON.parse(opcoes.body as string)).toMatchObject({ versao: 3, dataFechamento: '2024-01-31' });
  });

  it('destaca o regulamento vigente e não oferece edição ao atendente', async () => {
    simularApi(['atendente'], {
      'GET /api/planos/p1': { corpo: PLANO },
      'GET /api/patrocinadores': { corpo: [] },
    });
    renderizar({ situacao: 'autenticado' }, '/planos/p1');

    const linha = (await screen.findByText('Atual')).closest('tr')!;
    expect(within(linha).getByText('Vigente')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: /Editar|Novo|Vincular/ })).not.toBeInTheDocument();
  });

  it('pesquisa participantes sem colocar o texto no endereço', async () => {
    const buscar = simularApi(['atendente'], {
      'GET /api/planos': { corpo: [] },
      'POST /api/participantes/pesquisa': {
        corpo: {
          itens: [{ id: 'a1', cpf: '***.982.247-**', nome: 'Ana Souza', quantidadeInscricoes: 2 }],
          numero: 0,
          tamanho: 20,
          total: 1,
        },
      },
    });
    renderizar({ situacao: 'autenticado' }, '/participantes');

    await userEvent.type(await screen.findByLabelText('Nome ou CPF completo'), '529.982.247-25');
    await userEvent.click(screen.getByRole('button', { name: 'Pesquisar' }));

    expect(await screen.findByRole('link', { name: 'Ana Souza' })).toBeInTheDocument();
    const [caminho, opcoes] = buscar.mock.calls.at(-1)!;
    expect(caminho).toBe('/api/participantes/pesquisa');
    expect(JSON.parse(opcoes.body as string)).toEqual({ texto: '529.982.247-25', planoId: null, pagina: 0 });
  });

  it('mostra o funil por etapa e pesquisa sem colocar o nome no endereço', async () => {
    const item = {
      id: 'o1',
      nome: 'Ana Souza',
      planoId: 'p1',
      patrocinadorId: 'e1',
      etapa: 'NOVA',
      responsavel: 'atendente.teste',
      proximaAtividade: '2026-01-10',
      atrasada: true,
      atualizadaEm: '2026-01-01T12:00:00Z',
    };
    const buscar = simularApi(['atendente'], {
      'GET /api/planos': { corpo: [PLANO] },
      'GET /api/adesao/funil?somenteMinhas=false': {
        corpo: {
          etapas: [{ etapa: 'NOVA', total: 12, itens: [item] }],
          aderiram: 3,
          perdidas: 1,
          motivos: { SEM_INTERESSE: 1 },
        },
      },
      'POST /api/adesao/oportunidades/pesquisa': { corpo: { itens: [item], numero: 0, tamanho: 20, total: 1 } },
    });
    renderizar({ situacao: 'autenticado' }, '/adesao');

    const coluna = await screen.findByRole('region', { name: 'Nova' });
    expect(within(coluna).getByText('Próximo contato: 10/01/2026 (atrasado)')).toBeInTheDocument();
    expect(screen.getByText('Motivo: sem interesse')).toBeInTheDocument();
    await userEvent.type(screen.getByLabelText('Nome'), 'Ana');
    await userEvent.click(screen.getByRole('button', { name: 'Pesquisar' }));

    expect(await screen.findByRole('button', { name: 'Voltar ao quadro' })).toBeInTheDocument();
    const [caminho, opcoes] = buscar.mock.calls.at(-1)!;
    expect(caminho).toBe('/api/adesao/oportunidades/pesquisa');
    expect(JSON.parse(opcoes.body as string)).toMatchObject({ texto: 'Ana', etapa: null, planoId: null });
  });

  describe('proposta de adesão', () => {
    const oportunidade = {
      id: 'o1',
      nome: 'Ana Souza',
      email: null,
      telefone: null,
      planoId: 'p1',
      patrocinadorId: 'e1',
      origem: 'EVENTO',
      etapa: 'EM_PROPOSTA',
      motivoPerda: null,
      responsavel: 'atendente.teste',
      pessoaId: null,
      criadaEm: '2026-01-01T12:00:00Z',
      versao: 4,
      beneficioDefinido: false,
      atividades: [],
      propostas: [
        {
          id: 'a1',
          numero: 7,
          situacao: 'EM_ANALISE',
          cpf: '***.982.247-**',
          dataNascimento: '1990-01-01',
          matricula: '77',
          percentualContribuicao: 5.5,
          regimeTributario: null,
          regulamento: 'Atual',
          dataAssinatura: '2026-01-02',
          enviadaPor: 'atendente.teste',
          decididaPor: null,
          decididaEm: null,
          motivo: null,
        },
      ],
    };
    const respostas = {
      'GET /api/adesao/oportunidades/o1': { corpo: oportunidade },
      'GET /api/planos/p1': { corpo: PLANO },
    };

    it('pede o motivo na devolução e envia a versão lida', async () => {
      const buscar = simularApi(['gestor'], {
        ...respostas,
        'PUT /api/adesao/oportunidades/o1/propostas/a1/decisao': { corpo: { ...oportunidade, versao: 5 } },
      });
      renderizar({ situacao: 'autenticado' }, '/adesao/o1');

      expect(await screen.findByText('Contribuição 5,5%')).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: 'Editar' })).not.toBeInTheDocument();
      await userEvent.click(screen.getByRole('button', { name: 'Analisar' }));
      expect(screen.queryByLabelText('Motivo')).not.toBeInTheDocument();
      await userEvent.selectOptions(screen.getByLabelText('Decisão'), 'Devolver para correção');
      expect(screen.queryByLabelText('Data de inscrição')).not.toBeInTheDocument();
      await userEvent.type(screen.getByLabelText('Motivo'), 'Corrigir a matrícula');
      await userEvent.click(screen.getByRole('button', { name: 'Confirmar decisão' }));

      expect(await screen.findByRole('heading', { name: 'Ana Souza' })).toBeInTheDocument();
      const [, opcoes] = buscar.mock.calls.find(([, { method }]) => method === 'PUT')!;
      expect(JSON.parse(opcoes.body as string)).toEqual({
        decisao: 'DEVOLVER',
        dataInscricao: null,
        motivo: 'Corrigir a matrícula',
        versao: 4,
      });
    });

    it('não oferece a análise a quem enviou a proposta', async () => {
      const propostas = [{ ...oportunidade.propostas[0], enviadaPor: 'gestora.teste' }];
      simularApi(['gestor'], {
        ...respostas,
        'GET /api/adesao/oportunidades/o1': { corpo: { ...oportunidade, propostas } },
      });
      renderizar({ situacao: 'autenticado' }, '/adesao/o1');

      expect(await screen.findByText(/Outra pessoa, com perfil de gestor/)).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: 'Analisar' })).not.toBeInTheDocument();
    });
  });

  describe('atendimento', () => {
    const resumo = {
      id: 't1',
      protocolo: '2026.000007',
      pessoaId: 'a1',
      nome: 'Ana Souza',
      assunto: 'Extrato e saldo',
      tipo: 'INFORMACAO',
      situacao: 'ABERTO',
      resultado: null,
      responsavel: 'atendente.teste',
      recebidoEm: '2026-01-05',
      prazo: '2026-01-10',
      atrasado: true,
      dataConclusao: null,
    };
    const atendimento = {
      ...resumo,
      representante: null,
      email: null,
      telefone: '(61) 5555-0001',
      planoId: 'p1',
      plano: 'Plano CD',
      patrocinador: 'Empresa',
      canal: 'TELEFONE',
      assuntoId: 's1',
      descricao: 'Pediu o extrato',
      limitePrazo: '2026-02-04',
      resposta: null,
      criadoPor: 'atendente.teste',
      criadoEm: '2026-01-05T12:00:00Z',
      versao: 2,
      andamentos: [],
    };
    const assuntos = {
      'GET /api/atendimentos/assuntos': {
        corpo: [
          { id: 's1', nome: 'Extrato e saldo', prazoDias: 5, ativo: true, versao: 0 },
          { id: 's2', nome: 'Assunto antigo', prazoDias: 5, ativo: false, versao: 0 },
        ],
      },
    };

    it('mostra os prazos e pesquisa sem colocar o texto no endereço', async () => {
      const buscar = simularApi(['atendente'], {
        ...assuntos,
        'GET /api/atendimentos/painel': {
          corpo: { pendentes: 4, atrasados: 1, vencemEmBreve: 2, concluidos: 3, concluidosNoPrazo: 2, assuntos: [] },
        },
        'POST /api/atendimentos/pesquisa': { corpo: { itens: [resumo], numero: 0, tamanho: 20, total: 1 } },
      });
      renderizar({ situacao: 'autenticado' }, '/atendimento');

      expect(await screen.findByText('67%')).toBeInTheDocument();
      expect(await screen.findByText('10/01/2026 (atrasado)')).toBeInTheDocument();
      await userEvent.type(screen.getByLabelText('Protocolo ou nome'), 'Ana');
      await userEvent.click(screen.getByLabelText('Só os atrasados'));
      await userEvent.click(screen.getByRole('button', { name: 'Pesquisar' }));

      expect(await screen.findByRole('link', { name: '2026.000007' })).toBeInTheDocument();
      const [, opcoes] = buscar.mock.calls.at(-1)!;
      expect(JSON.parse(opcoes.body as string)).toMatchObject({ texto: 'Ana', somenteAtrasados: true, situacao: null });
    });

    it('registra pelo participante, com o único plano já escolhido', async () => {
      const buscar = simularApi(['atendente'], {
        ...assuntos,
        'GET /api/participantes/a1': {
          corpo: {
            id: 'a1',
            nome: 'Ana Souza',
            email: null,
            telefone: '(61) 5555-0001',
            inscricoes: [{ id: 'i1', planoId: 'p1', patrocinadorId: 'e1' }],
          },
        },
        'GET /api/planos': { corpo: [PLANO] },
        'GET /api/patrocinadores': { corpo: [{ id: 'e1', razaoSocial: 'Empresa' }] },
        'POST /api/atendimentos': { situacao: 201, corpo: atendimento },
        'GET /api/atendimentos/t1': { corpo: atendimento },
      });
      renderizar({ situacao: 'autenticado' }, '/atendimento/novo?pessoaId=a1');

      await userEvent.selectOptions(await screen.findByLabelText('Tipo'), 'Pedido de informação');
      expect(screen.queryByRole('option', { name: /Assunto antigo/ })).not.toBeInTheDocument();
      await userEvent.selectOptions(screen.getByLabelText('Assunto'), 'Extrato e saldo (prazo: 5 dias)');
      await userEvent.selectOptions(screen.getByLabelText('Canal'), 'Telefone');
      await userEvent.type(screen.getByLabelText('Descrição'), 'Pediu o extrato');
      expect(screen.queryByLabelText('Resposta dada')).not.toBeInTheDocument();
      await userEvent.click(screen.getByRole('button', { name: 'Registrar' }));

      expect(await screen.findByRole('heading', { name: 'Protocolo 2026.000007' })).toBeInTheDocument();
      const [, opcoes] = buscar.mock.calls.find(([, { method }]) => method === 'POST')!;
      expect(JSON.parse(opcoes.body as string)).toMatchObject({
        pessoaId: 'a1',
        planoId: 'p1',
        patrocinadorId: 'e1',
        telefone: '(61) 5555-0001',
        resposta: null,
      });
    });

    it('conclui com a versão lida e só oferece a mudança de prazo a quem pode', async () => {
      const concluido = {
        ...atendimento,
        situacao: 'CONCLUIDO',
        resultado: 'ATENDIDO',
        resposta: 'Extrato enviado',
        dataConclusao: '2026-01-12',
        atrasado: false,
      };
      const buscar = simularApi(['atendente'], {
        ...assuntos,
        'GET /api/atendimentos/t1': { corpo: atendimento },
        'PUT /api/atendimentos/t1/conclusao': { corpo: concluido },
      });
      renderizar({ situacao: 'autenticado' }, '/atendimento/t1');

      await userEvent.click(await screen.findByRole('button', { name: 'Concluir' }));
      await userEvent.selectOptions(screen.getByLabelText('Resultado'), 'Atendido');
      await userEvent.type(screen.getByLabelText('Resposta dada à pessoa'), 'Extrato enviado');
      await userEvent.click(screen.getByRole('button', { name: 'Concluir' }));

      expect(await screen.findByRole('button', { name: 'Reabrir' })).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: 'Alterar prazo' })).not.toBeInTheDocument();
      const [, opcoes] = buscar.mock.calls.find(([, { method }]) => method === 'PUT')!;
      expect(JSON.parse(opcoes.body as string)).toEqual({ resultado: 'ATENDIDO', resposta: 'Extrato enviado', versao: 2 });
    });
  });

  describe('cobrança', () => {
    const resumo = {
      id: 'c1',
      numero: 12,
      pessoaId: 'a1',
      nome: 'Ana Souza',
      plano: 'Plano CD',
      competencia: '2026-01',
      valor: 1000,
      vencimento: '2026-02-10',
      situacao: 'ABERTA',
      saldo: 1000,
      vencida: true,
      notificadaEm: null,
    };
    const cobranca = {
      ...resumo,
      programada: true,
      patrocinador: 'Empresa',
      composicao: {
        contribuicaoParticipante: 500,
        contribuicaoPatronal: 450,
        contribuicaoExtraordinaria: 0,
        custeioAdministrativo: 50,
      },
      atualizacao: 0,
      descricao: null,
      limitePagamento: '2026-02-10',
      multaPercentual: 2,
      jurosMensal: 1,
      dataQuitacao: null,
      notificarEm: '2026-03-12',
      regularizarAte: null,
      devido: { principal: 1000, multa: 20, juros: 10, total: 1030 },
      criadaPor: 'gestora.teste',
      criadaEm: '2026-01-20T12:00:00Z',
      versao: 3,
      recebimentos: [],
      andamentos: [],
    };
    const total = { quantidade: 1, saldo: 1000 };
    const zero = { quantidade: 0, saldo: 0 };
    /** O formato monetário separa o símbolo com um espaço que não quebra linha. */
    const reais = (valor: string) => new RegExp(`R\\$\\s${valor.replaceAll('.', '\\.')}`);

    it('mostra os totais e pesquisa sem colocar o nome no endereço', async () => {
      const buscar = simularApi(['atendente'], {
        'GET /api/planos': { corpo: [PLANO] },
        'GET /api/cobrancas/painel': {
          corpo: {
            aVencer: zero,
            vencidas: total,
            ate30Dias: zero,
            ate60Dias: total,
            ate90Dias: zero,
            acima90Dias: zero,
            aNotificar: 1,
            recebidoNoMes: 250.5,
          },
        },
        'POST /api/cobrancas/pesquisa': { corpo: { itens: [resumo], numero: 0, tamanho: 20, total: 1 } },
      });
      renderizar({ situacao: 'autenticado' }, '/cobranca');

      expect(await screen.findByText(reais('250,50'))).toBeInTheDocument();
      expect(await screen.findByText('Vencida')).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: 'Gerar cobranças do mês' })).not.toBeInTheDocument();
      await userEvent.type(screen.getByLabelText('Número ou nome'), 'Ana');
      await userEvent.click(screen.getByLabelText('Só as vencidas'));
      await userEvent.click(screen.getByRole('button', { name: 'Pesquisar' }));

      expect(await screen.findByRole('link', { name: '12' })).toBeInTheDocument();
      const [caminho, opcoes] = buscar.mock.calls.at(-1)!;
      expect(caminho).toBe('/api/cobrancas/pesquisa');
      expect(JSON.parse(opcoes.body as string)).toMatchObject({ texto: 'Ana', somenteVencidas: true, competencia: null });
    });

    it('sugere o valor com encargos no recebimento e envia a versão lida', async () => {
      const buscar = simularApi(['gestor'], {
        'GET /api/cobrancas/c1': { corpo: cobranca },
        'POST /api/cobrancas/c1/recebimentos': {
          situacao: 201,
          corpo: { ...cobranca, situacao: 'PAGA', vencida: false, dataQuitacao: '2026-03-12', devido: null },
        },
      });
      renderizar({ situacao: 'autenticado' }, '/cobranca/c1');

      await userEvent.click(await screen.findByRole('button', { name: 'Registrar recebimento' }));
      expect(screen.getByLabelText('Valor recebido (R$)')).toHaveValue(1030);
      await userEvent.selectOptions(screen.getByLabelText('Meio de pagamento'), 'Pix');
      await userEvent.click(screen.getByRole('button', { name: 'Salvar' }));

      expect(await screen.findByText('Paga')).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: 'Registrar recebimento' })).not.toBeInTheDocument();
      const [, opcoes] = buscar.mock.calls.find(([, { method }]) => method === 'POST')!;
      expect(JSON.parse(opcoes.body as string)).toMatchObject({ valor: '1030.00', meio: 'PIX', versao: 3 });
    });

    it('oferece ao atendente só o registro de contato', async () => {
      simularApi(['atendente'], { 'GET /api/cobrancas/c1': { corpo: cobranca } });
      renderizar({ situacao: 'autenticado' }, '/cobranca/c1');

      expect(await screen.findByRole('button', { name: 'Registrar contato' })).toBeInTheDocument();
      expect(screen.queryByRole('button', { name: /recebimento|notificação|Atualizar|Cancelar/ })).not.toBeInTheDocument();
    });

    it('confere os totais antes de gerar as cobranças do mês', async () => {
      const buscar = simularApi(['gestor'], {
        'GET /api/planos': { corpo: [PLANO] },
        'POST /api/cobrancas/geracao': {
          corpo: {
            simulada: true,
            competencia: '2026-01',
            vencimento: '2026-02-10',
            quantidade: 2,
            valor: 1500,
            existentes: 1,
            semInscricao: 0,
          },
        },
      });
      renderizar({ situacao: 'autenticado' }, '/cobranca/geracao');

      await userEvent.selectOptions(await screen.findByLabelText('Plano'), 'Plano CD');
      await userEvent.click(screen.getByRole('button', { name: 'Conferir' }));
      await userEvent.click(await screen.findByRole('button', { name: 'Gerar 2 cobranças' }));

      const envios = buscar.mock.calls
        .filter(([, { method }]) => method === 'POST')
        .map(([, { body }]) => JSON.parse(body as string) as { simular: boolean; competencia: string });
      expect(envios.map(({ simular }) => simular)).toEqual([true, false]);
      expect(envios[1].competencia).toBe('2026-01');
    });
  });

  it('mostra no menu só o que cada perfil pode abrir', async () => {
    simularApi(['auditor'], { 'GET /api/planos': { corpo: [] } });
    renderizar({ situacao: 'autenticado' }, '/planos');

    const menu = await screen.findByRole('navigation');
    expect(within(menu).getByRole('link', { name: 'Auditoria' })).toBeInTheDocument();
    for (const nome of ['Adesão', 'Atendimento', 'Cobrança', 'Participantes', 'Cargas', 'Privacidade', 'Acessos']) {
      expect(within(menu).queryByRole('link', { name: nome })).not.toBeInTheDocument();
    }
  });

  it('não oferece alterações do fundo a gestor com acesso restrito', async () => {
    simularApi(['gestor'], { 'GET /api/planos': { corpo: [] } }, true);
    renderizar({ situacao: 'autenticado' }, '/planos');

    expect(await screen.findByText('Gestor (acesso restrito)')).toBeInTheDocument();
    expect(await screen.findByText('Nenhum plano cadastrado.')).toBeInTheDocument();
    expect(screen.queryByRole('button', { name: 'Novo plano' })).not.toBeInTheDocument();
    expect(screen.queryByRole('link', { name: 'Cargas' })).not.toBeInTheDocument();
  });

  it('envia o arquivo da carga e mostra as linhas rejeitadas', async () => {
    const carga = {
      id: 'c1',
      arquivo: 'participantes.csv',
      usuario: 'gestora.teste',
      situacao: 'CONCLUIDA',
      recebidaEm: '2026-12-22T12:00:00Z',
      atualizadaEm: '2026-12-22T12:00:01Z',
      total: 2,
      pendentes: 0,
      incluidas: 1,
      atualizadas: 0,
      semAlteracao: 0,
      rejeitadas: 1,
    };
    const detalhe = { carga, rejeicoes: [{ linha: 3, motivo: 'cpf: CPF inválido.' }] };
    const buscar = simularApi(['gestor'], {
      'GET /api/cargas?pagina=0': { corpo: { itens: [], numero: 0, tamanho: 20, total: 0 } },
      'POST /api/cargas': { situacao: 202, corpo: detalhe },
      'GET /api/cargas/c1': { corpo: detalhe },
    });
    renderizar({ situacao: 'autenticado' }, '/cargas');

    await userEvent.upload(await screen.findByLabelText('Arquivo CSV'), new File(['cpf;nome'], 'participantes.csv', { type: 'text/csv' }));
    // O jsdom não reconhece o arquivo simulado na validação do campo; por isso, envia direto.
    fireEvent.submit(screen.getByLabelText('Arquivo CSV').closest('form')!);

    expect(await screen.findByText('cpf: CPF inválido.')).toBeInTheDocument();
    expect(screen.getByRole('button', { name: 'Reprocessar' })).toBeInTheDocument();
    const [, opcoes] = buscar.mock.calls.find(([, { method }]) => method === 'POST')!;
    expect(opcoes.body).toBeInstanceOf(FormData);
    expect(opcoes.headers).not.toHaveProperty('Content-Type');
  });

  it('pede confirmação para remover a última autorização de um usuário', async () => {
    simularApi(['administrador'], {
      'GET /api/autorizacoes': { corpo: [{ id: 'a1', login: 'rh.alfa', planoId: 'p1', patrocinadorId: null }] },
      'GET /api/planos': { corpo: [PLANO] },
      'GET /api/patrocinadores': { corpo: [] },
      'DELETE /api/autorizacoes/a1': { situacao: 422, corpo: { detail: 'Esta é a última autorização do usuário.' } },
    });
    renderizar({ situacao: 'autenticado' }, '/acessos');

    await userEvent.click(await screen.findByRole('button', { name: 'Remover' }));

    expect(await screen.findByRole('alert')).toHaveTextContent('Esta é a última autorização do usuário.');
    expect(screen.getByRole('button', { name: 'Remover mesmo assim' })).toBeInTheDocument();
  });
});
