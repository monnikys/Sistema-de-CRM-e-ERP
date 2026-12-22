import { useState } from 'react';
import { Link } from 'react-router';
import { useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Pagina, PedidoTitular, Tratamento } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Paginacao } from '../componentes/Paginacao';
import { Tabela } from '../componentes/Tabela';
import { BASES_LEGAIS, formatarData, SITUACOES_PEDIDO, TIPOS_PEDIDO } from '../formatos';

const TRATAMENTOS = '/api/privacidade/tratamentos';
const PEDIDOS = '/api/privacidade/pedidos';

type Edicao = { tipo: 'tratamento'; atual?: Tratamento } | { tipo: 'pedido'; atual: PedidoTitular };

/** Pedidos de titulares e inventário de tratamentos de dados (LGPD). */
export function PaginaPrivacidade() {
  const { chamar } = useApi();
  const [numero, setNumero] = useState(0);
  const caminhoPedidos = `${PEDIDOS}?pagina=${numero}`;
  const { dados: pedidos, erro: erroPedidos, definirDados: definirPedidos } =
    useConsulta<Pagina<PedidoTitular>>(caminhoPedidos);
  const { dados: tratamentos, erro, definirDados: definirTratamentos } = useConsulta<Tratamento[]>(TRATAMENTOS);
  const [edicao, setEdicao] = useState<Edicao | null>(null);

  if (!pedidos || !tratamentos) {
    return <Aguarde erro={erroPedidos ?? erro} />;
  }

  const fechar = () => setEdicao(null);

  if (edicao?.tipo === 'pedido') {
    const { atual } = edicao;
    return (
      <Formulario
        titulo={`Pedido ${atual.numero}: ${atual.nome}`}
        campos={[
          { nome: 'situacao', rotulo: 'Situação', opcoes: SITUACOES_PEDIDO },
          {
            nome: 'resposta',
            rotulo: 'Resposta ao titular',
            tipo: 'textarea',
            opcional: true,
            dica: 'Obrigatória para concluir o pedido. Depois de concluído, ele não pode ser alterado.',
          },
        ]}
        inicial={{ situacao: atual.situacao, resposta: atual.resposta ?? '' }}
        aoEnviar={async (valores) => {
          await chamar('PUT', `${PEDIDOS}/${atual.id}`, { ...valores, versao: atual.versao });
          definirPedidos(await chamar<Pagina<PedidoTitular>>('GET', caminhoPedidos));
          fechar();
        }}
        aoCancelar={fechar}
      />
    );
  }

  if (edicao?.tipo === 'tratamento') {
    const { atual } = edicao;
    return (
      <Formulario
        titulo={atual ? 'Editar tratamento' : 'Novo tratamento'}
        campos={[
          { nome: 'finalidade', rotulo: 'Finalidade' },
          { nome: 'baseLegal', rotulo: 'Base legal', opcoes: BASES_LEGAIS },
          { nome: 'dados', rotulo: 'Dados tratados', tipo: 'textarea' },
          { nome: 'origem', rotulo: 'Origem dos dados' },
          { nome: 'compartilhamento', rotulo: 'Compartilhado com', opcional: true },
          { nome: 'prazoGuarda', rotulo: 'Prazo de guarda' },
        ]}
        inicial={atual && { ...atual, compartilhamento: atual.compartilhamento ?? '', versao: '' }}
        aoEnviar={async (valores) => {
          if (atual) {
            await chamar('PUT', `${TRATAMENTOS}/${atual.id}`, { ...valores, versao: atual.versao });
          } else {
            await chamar('POST', TRATAMENTOS, valores);
          }
          definirTratamentos(await chamar<Tratamento[]>('GET', TRATAMENTOS));
          fechar();
        }}
        aoCancelar={fechar}
      />
    );
  }

  const botao = (rotulo: string, nova: Edicao) => (
    <button key="acao" type="button" className="discreto" onClick={() => setEdicao(nova)}>
      {rotulo}
    </button>
  );

  return (
    <>
      <div className="titulo">
        <h1>Privacidade (LGPD)</h1>
      </div>
      <section>
        <div className="titulo">
          <h2>Pedidos de titulares</h2>
        </div>
        <p className="vazio">Para registrar um pedido ou emitir o relatório de dados, abra o cadastro do participante.</p>
        <Tabela
          colunas={['Número', 'Titular', 'Pedido', 'Recebido em', 'Prazo', 'Situação', 'Ações']}
          vazio="Nenhum pedido registrado."
          linhas={pedidos.itens.map((pedido) => ({
            id: pedido.id,
            celulas: [
              pedido.numero,
              <Link key="titular" to={`/participantes/${pedido.pessoaId}`}>
                {pedido.nome}
              </Link>,
              TIPOS_PEDIDO[pedido.tipo],
              formatarData(pedido.dataPedido),
              <span key="prazo" className={pedido.atrasado ? 'erro' : undefined}>
                {formatarData(pedido.prazo)}
                {pedido.atrasado && ' (atrasado)'}
              </span>,
              SITUACOES_PEDIDO[pedido.situacao],
              pedido.dataConclusao
                ? `Concluído em ${formatarData(pedido.dataConclusao)}`
                : botao('Responder', { tipo: 'pedido', atual: pedido }),
            ],
          }))}
        />
        <Paginacao pagina={pedidos} aoMudar={setNumero} />
      </section>
      <section>
        <div className="titulo">
          <h2>Inventário de tratamentos</h2>
          <button type="button" className="secundario" onClick={() => setEdicao({ tipo: 'tratamento' })}>
            Novo tratamento
          </button>
        </div>
        <Tabela
          colunas={['Finalidade', 'Dados', 'Base legal', 'Compartilhado com', 'Prazo de guarda', 'Ações']}
          vazio="Nenhum tratamento cadastrado."
          linhas={tratamentos.map((tratamento) => ({
            id: tratamento.id,
            celulas: [
              tratamento.finalidade,
              tratamento.dados,
              BASES_LEGAIS[tratamento.baseLegal],
              tratamento.compartilhamento ?? 'Não compartilhado',
              tratamento.prazoGuarda,
              botao('Editar', { tipo: 'tratamento', atual: tratamento }),
            ],
          }))}
        />
      </section>
    </>
  );
}
