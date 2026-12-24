import { Link, useParams } from 'react-router';
import { useConsulta } from '../api/useConsulta';
import type { RelatorioTitular } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Tabela } from '../componentes/Tabela';
import {
  BASES_LEGAIS,
  CANAIS,
  ETAPAS,
  formatarCompetencia,
  formatarData,
  formatarMomento,
  formatarPercentual,
  formatarReais,
  MEIOS_RECEBIMENTO,
  MOTIVOS_PERDA,
  ORIGENS,
  REGIMES_TRIBUTARIOS,
  RESULTADOS_ATENDIMENTO,
  SITUACOES_ATENDIMENTO,
  SITUACOES_COBRANCA,
  SITUACOES_INSCRICAO,
  SITUACOES_PROPOSTA,
  TIPOS_ANDAMENTO,
  TIPOS_ANDAMENTO_COBRANCA,
  TIPOS_ATENDIMENTO,
  TIPOS_ATIVIDADE,
} from '../formatos';

/** Relatório com todos os dados de um titular, para impressão ou gravação em PDF pelo navegador. */
export function PaginaRelatorioTitular() {
  const { id } = useParams();
  const { dados: relatorio, erro } = useConsulta<RelatorioTitular>(`/api/privacidade/titulares/${id}/relatorio`);

  if (!relatorio) {
    return <Aguarde erro={erro} />;
  }

  const { titular, adesoes, atendimentos, cobrancas, tratamentos } = relatorio;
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
      {adesoes.map((adesao, posicao) => (
        <section key={posicao}>
          <div className="titulo">
            <h2>Processo de adesão: {adesao.plano}</h2>
          </div>
          <dl>
            <dt>Patrocinador</dt>
            <dd>{adesao.patrocinador}</dd>
            <dt>Nome e contato informados</dt>
            <dd>{[adesao.nome, adesao.email, adesao.telefone].filter(Boolean).join(', ')}</dd>
            <dt>Origem</dt>
            <dd>{ORIGENS[adesao.origem]}</dd>
            <dt>Etapa</dt>
            <dd>
              {ETAPAS[adesao.etapa]}
              {adesao.motivoPerda && ` (${MOTIVOS_PERDA[adesao.motivoPerda]})`}
            </dd>
          </dl>
          <Tabela
            colunas={['Data', 'Contato', 'Descrição', 'Resultado']}
            vazio="Nenhum contato registrado."
            linhas={adesao.contatos.map((contato, indice) => ({
              id: String(indice),
              celulas: [formatarData(contato.data), TIPOS_ATIVIDADE[contato.tipo], contato.descricao, contato.resultado],
            }))}
          />
          <Tabela
            colunas={['Proposta', 'Situação', 'Nascimento', 'Matrícula', 'Contribuição', 'Tributação', 'Assinatura', 'Motivo']}
            vazio="Nenhuma proposta."
            linhas={adesao.propostas.map((proposta) => ({
              id: String(proposta.numero),
              celulas: [
                proposta.numero,
                SITUACOES_PROPOSTA[proposta.situacao],
                formatarData(proposta.dataNascimento),
                proposta.matricula,
                proposta.percentualContribuicao && formatarPercentual(proposta.percentualContribuicao),
                proposta.regimeTributario && REGIMES_TRIBUTARIOS[proposta.regimeTributario],
                formatarData(proposta.dataAssinatura),
                proposta.motivo,
              ],
            }))}
          />
        </section>
      ))}
      {atendimentos.map((atendimento) => (
        <section key={atendimento.protocolo}>
          <div className="titulo">
            <h2>Atendimento {atendimento.protocolo}</h2>
          </div>
          <dl>
            <dt>Registro</dt>
            <dd>
              {TIPOS_ATENDIMENTO[atendimento.tipo]}, {formatarData(atendimento.recebidoEm)}, canal:{' '}
              {CANAIS[atendimento.canal].toLowerCase()}
            </dd>
            <dt>Assunto</dt>
            <dd>{[atendimento.assunto, atendimento.plano].filter(Boolean).join(', ')}</dd>
            <dt>Contato informado</dt>
            <dd>
              {[atendimento.representante, atendimento.email, atendimento.telefone].filter(Boolean).join(', ') ||
                'Não informado'}
            </dd>
            <dt>Descrição</dt>
            <dd className="texto">{atendimento.descricao}</dd>
            <dt>Situação</dt>
            <dd>
              {SITUACOES_ATENDIMENTO[atendimento.situacao]}
              {atendimento.resultado &&
                ` em ${formatarData(atendimento.dataConclusao)} (${RESULTADOS_ATENDIMENTO[atendimento.resultado].toLowerCase()})`}
            </dd>
            {atendimento.resposta && (
              <>
                <dt>Resposta</dt>
                <dd className="texto">{atendimento.resposta}</dd>
              </>
            )}
          </dl>
          <Tabela
            colunas={['Data', 'Andamento', 'Descrição']}
            vazio="Nenhum andamento."
            linhas={atendimento.andamentos.map((andamento, indice) => ({
              id: String(indice),
              celulas: [formatarMomento(andamento.momento), TIPOS_ANDAMENTO[andamento.tipo], andamento.descricao],
            }))}
          />
        </section>
      ))}
      {cobrancas.programadas.length > 0 && (
        <section>
          <div className="titulo">
            <h2>Cobranças mensais programadas</h2>
          </div>
          <Tabela
            colunas={['Plano', 'Valor mensal', 'Primeira competência', 'Última competência']}
            vazio=""
            linhas={cobrancas.programadas.map((programada, indice) => ({
              id: String(indice),
              celulas: [
                programada.plano,
                formatarReais(programada.valor),
                formatarCompetencia(programada.inicio),
                programada.fim ? formatarCompetencia(programada.fim) : 'Sem término',
              ],
            }))}
          />
        </section>
      )}
      {cobrancas.cobrancas.map((cobranca) => (
        <section key={cobranca.numero}>
          <div className="titulo">
            <h2>Cobrança {cobranca.numero}</h2>
          </div>
          <dl>
            <dt>Plano e competência</dt>
            <dd>
              {cobranca.plano}, {formatarCompetencia(cobranca.competencia)}
            </dd>
            <dt>Valor</dt>
            <dd>
              {formatarReais(cobranca.valor)}, com vencimento em {formatarData(cobranca.vencimento)}
            </dd>
            <dt>Situação</dt>
            <dd>
              {SITUACOES_COBRANCA[cobranca.situacao]}
              {cobranca.situacao === 'ABERTA' && `, com ${formatarReais(cobranca.saldo)} a pagar, sem encargos`}
              {cobranca.notificadaEm && `. Notificada em ${formatarData(cobranca.notificadaEm)}`}
            </dd>
            {cobranca.descricao && (
              <>
                <dt>Descrição</dt>
                <dd className="texto">{cobranca.descricao}</dd>
              </>
            )}
          </dl>
          <Tabela
            colunas={['Pagamento', 'Valor', 'Meio', 'Documento', 'Situação']}
            vazio="Nenhum pagamento."
            linhas={cobranca.recebimentos.map((recebimento, indice) => ({
              id: String(indice),
              celulas: [
                formatarData(recebimento.data),
                formatarReais(recebimento.valor),
                MEIOS_RECEBIMENTO[recebimento.meio],
                recebimento.identificacao,
                recebimento.estornado ? 'Estornado' : 'Recebido',
              ],
            }))}
          />
          <Tabela
            colunas={['Data', 'Andamento', 'Descrição']}
            vazio="Nenhum andamento."
            linhas={cobranca.andamentos.map((andamento, indice) => ({
              id: String(indice),
              celulas: [
                formatarMomento(andamento.momento),
                TIPOS_ANDAMENTO_COBRANCA[andamento.tipo],
                andamento.descricao,
              ],
            }))}
          />
        </section>
      ))}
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
