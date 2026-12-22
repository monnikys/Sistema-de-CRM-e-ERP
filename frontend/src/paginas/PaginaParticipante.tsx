import { useState } from 'react';
import { Link, useParams } from 'react-router';
import { mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Inscricao, Participante, Patrocinador, Plano, PlanoResumo } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Formulario } from '../componentes/Formulario';
import { Tabela } from '../componentes/Tabela';
import { formatarData, SITUACOES_INSCRICAO } from '../formatos';
import { usePermissoes } from '../sessao/contexto';
import { CAMPOS_PARTICIPANTE } from './camposParticipante';

type Edicao = { tipo: 'cadastro' } | { tipo: 'plano' } | { tipo: 'inscricao'; plano: Plano; atual?: Inscricao };

export function PaginaParticipante() {
  const caminho = `/api/participantes/${useParams().id}`;
  const { chamar } = useApi();
  const { editarCadastros } = usePermissoes();
  const { dados: participante, erro, definirDados } = useConsulta<Participante>(caminho);
  const { dados: planos, erro: erroPlanos } = useConsulta<PlanoResumo[]>('/api/planos');
  const { dados: patrocinadores, erro: erroPatrocinadores } = useConsulta<Patrocinador[]>('/api/patrocinadores');
  const [edicao, setEdicao] = useState<Edicao | null>(null);
  const [aviso, setAviso] = useState<string | null>(null);

  if (!participante || !planos || !patrocinadores) {
    return <Aguarde erro={erro ?? erroPlanos ?? erroPatrocinadores} />;
  }

  const nomesPlanos = Object.fromEntries(planos.map(({ id, nome }) => [id, nome]));
  const nomesPatrocinadores = Object.fromEntries(patrocinadores.map(({ id, razaoSocial }) => [id, razaoSocial]));
  const fechar = () => setEdicao(null);

  async function gravar(metodo: 'POST' | 'PUT', endereco: string, corpo: unknown) {
    definirDados(await chamar<Participante>(metodo, endereco, corpo));
    fechar();
  }

  if (edicao?.tipo === 'cadastro') {
    return (
      <Formulario
        key="cadastro"
        titulo="Editar participante"
        campos={CAMPOS_PARTICIPANTE}
        inicial={{
          nome: participante.nome,
          dataNascimento: participante.dataNascimento,
          email: participante.email ?? '',
          telefone: participante.telefone ?? '',
        }}
        aoEnviar={(valores) => gravar('PUT', caminho, { ...valores, versao: participante.versao })}
        aoCancelar={fechar}
      />
    );
  }

  // A inscrição é feita em dois passos, pois os patrocinadores dependem do plano escolhido.
  if (edicao?.tipo === 'plano') {
    return (
      <Formulario
        key="plano"
        titulo="Nova inscrição: escolha o plano"
        rotuloEnvio="Continuar"
        campos={[{ nome: 'planoId', rotulo: 'Plano', opcoes: nomesPlanos }]}
        aoEnviar={async ({ planoId }) => {
          setEdicao({ tipo: 'inscricao', plano: await chamar<Plano>('GET', `/api/planos/${planoId}`) });
        }}
        aoCancelar={fechar}
      />
    );
  }

  if (edicao?.tipo === 'inscricao') {
    const { plano, atual } = edicao;
    return (
      <Formulario
        key="inscricao"
        titulo={`${atual ? 'Editar inscrição' : 'Nova inscrição'}: ${plano.nome}`}
        campos={[
          {
            nome: 'patrocinadorId',
            rotulo: 'Patrocinador ou instituidor',
            opcoes: Object.fromEntries(
              plano.convenios.map(({ patrocinadorId, razaoSocial }) => [patrocinadorId, razaoSocial]),
            ),
            bloqueado: atual !== undefined,
          },
          { nome: 'matricula', rotulo: 'Matrícula' },
          { nome: 'dataInscricao', rotulo: 'Data de inscrição', tipo: 'date' },
          { nome: 'situacao', rotulo: 'Situação', opcoes: SITUACOES_INSCRICAO },
        ]}
        inicial={
          atual && {
            patrocinadorId: atual.patrocinadorId,
            matricula: atual.matricula,
            dataInscricao: atual.dataInscricao,
            situacao: atual.situacao,
          }
        }
        aoEnviar={(valores) => {
          const corpo = { ...valores, planoId: plano.id };
          return atual
            ? gravar('PUT', `${caminho}/inscricoes/${atual.id}`, corpo)
            : gravar('POST', `${caminho}/inscricoes`, corpo);
        }}
        aoCancelar={fechar}
      />
    );
  }

  async function editarInscricao(inscricao: Inscricao) {
    setAviso(null);
    try {
      const plano = await chamar<Plano>('GET', `/api/planos/${inscricao.planoId}`);
      setEdicao({ tipo: 'inscricao', plano, atual: inscricao });
    } catch (falha) {
      setAviso(mensagemDeErro(falha));
    }
  }

  return (
    <>
      <Link to="/participantes">Voltar aos participantes</Link>
      <div className="titulo">
        <h1>{participante.nome}</h1>
        {editarCadastros && (
          <button type="button" onClick={() => setEdicao({ tipo: 'cadastro' })}>
            Editar participante
          </button>
        )}
      </div>
      <dl>
        <dt>CPF</dt>
        <dd>{participante.cpf}</dd>
        <dt>Data de nascimento</dt>
        <dd>{formatarData(participante.dataNascimento)}</dd>
        <dt>E-mail</dt>
        <dd>{participante.email ?? 'Não informado'}</dd>
        <dt>Telefone</dt>
        <dd>{participante.telefone ?? 'Não informado'}</dd>
      </dl>
      <section>
        <div className="titulo">
          <h2>Inscrições em planos</h2>
          {editarCadastros && (
            <button type="button" className="secundario" onClick={() => setEdicao({ tipo: 'plano' })}>
              Nova inscrição
            </button>
          )}
        </div>
        {aviso && (
          <p className="erro" role="alert">
            {aviso}
          </p>
        )}
        <Tabela
          colunas={[
            'Plano',
            'Patrocinador',
            'Matrícula',
            'Inscrição',
            'Situação',
            ...(editarCadastros ? ['Ações'] : []),
          ]}
          vazio="Nenhuma inscrição cadastrada."
          linhas={participante.inscricoes.map((inscricao) => ({
            id: inscricao.id,
            celulas: [
              nomesPlanos[inscricao.planoId],
              nomesPatrocinadores[inscricao.patrocinadorId],
              inscricao.matricula,
              formatarData(inscricao.dataInscricao),
              SITUACOES_INSCRICAO[inscricao.situacao],
              ...(editarCadastros
                ? [
                    <button
                      key="editar"
                      type="button"
                      className="discreto"
                      onClick={() => void editarInscricao(inscricao)}
                    >
                      Editar
                    </button>,
                  ]
                : []),
            ],
          }))}
        />
      </section>
    </>
  );
}
