import { Link, useParams } from 'react-router';
import { useConsulta } from '../api/useConsulta';
import type { RelatorioTitular } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Tabela } from '../componentes/Tabela';
import { BASES_LEGAIS, formatarData, formatarMomento, SITUACOES_INSCRICAO } from '../formatos';

/** Relatório com todos os dados de um titular, para impressão ou gravação em PDF pelo navegador. */
export function PaginaRelatorioTitular() {
  const { id } = useParams();
  const { dados: relatorio, erro } = useConsulta<RelatorioTitular>(`/api/privacidade/titulares/${id}/relatorio`);

  if (!relatorio) {
    return <Aguarde erro={erro} />;
  }

  const { titular, tratamentos } = relatorio;
  const conta = titular.contaBancaria;
  return (
    <>
      <Link to={`/participantes/${id}`} className="nao-imprimir">
        Voltar ao participante
      </Link>
      <div className="titulo">
        <h1>Relatório de dados do titular</h1>
        <button type="button" className="nao-imprimir" onClick={() => window.print()}>
          Imprimir ou salvar em PDF
        </button>
      </div>
      <p className="aviso nao-imprimir">
        Este relatório mostra os dados completos, sem máscara. Confirme a identidade do titular antes de entregá-lo. A
        emissão ficou registrada na auditoria.
      </p>
      <p>Emitido em {formatarMomento(relatorio.emitidoEm)}.</p>
      <dl>
        <dt>Nome</dt>
        <dd>{titular.nome}</dd>
        <dt>CPF</dt>
        <dd>{titular.cpf}</dd>
        <dt>Data de nascimento</dt>
        <dd>{formatarData(titular.dataNascimento)}</dd>
        <dt>E-mail</dt>
        <dd>{titular.email ?? 'Não informado'}</dd>
        <dt>Telefone</dt>
        <dd>{titular.telefone ?? 'Não informado'}</dd>
        <dt>Dados bancários</dt>
        <dd>{conta ? `Banco ${conta.banco}, agência ${conta.agencia}, conta ${conta.conta}` : 'Não informados'}</dd>
      </dl>
      <section>
        <div className="titulo">
          <h2>Inscrições em planos</h2>
        </div>
        <Tabela
          colunas={['Plano', 'Patrocinador', 'Matrícula', 'Inscrição', 'Situação']}
          vazio="Nenhuma inscrição cadastrada."
          linhas={titular.inscricoes.map((inscricao, posicao) => ({
            id: String(posicao),
            celulas: [
              inscricao.plano,
              inscricao.patrocinador,
              inscricao.matricula,
              formatarData(inscricao.dataInscricao),
              SITUACOES_INSCRICAO[inscricao.situacao],
            ],
          }))}
        />
      </section>
      <section>
        <div className="titulo">
          <h2>Como os dados são tratados</h2>
        </div>
        <Tabela
          colunas={['Finalidade', 'Dados', 'Origem', 'Base legal', 'Compartilhado com', 'Prazo de guarda']}
          vazio="O inventário de tratamentos ainda não foi preenchido."
          linhas={tratamentos.map((tratamento) => ({
            id: tratamento.id,
            celulas: [
              tratamento.finalidade,
              tratamento.dados,
              tratamento.origem,
              BASES_LEGAIS[tratamento.baseLegal],
              tratamento.compartilhamento ?? 'Não compartilhado',
              tratamento.prazoGuarda,
            ],
          }))}
        />
      </section>
    </>
  );
}
