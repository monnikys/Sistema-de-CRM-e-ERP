package br.com.sistemacrmerp.adesao.interno;

import java.time.LocalDate;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.acesso.ControleAcesso;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.CancelamentoEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.DecisaoEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.EnvioEntrada;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.OportunidadeSaida;
import br.com.sistemacrmerp.adesao.interno.AdesaoDados.PropostaEntrada;
import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.Cifrador;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.Cpf;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.estrutura.ConsultaEstrutura;
import br.com.sistemacrmerp.pessoas.InscricaoParticipantes;
import br.com.sistemacrmerp.pessoas.InscricaoParticipantes.NovoParticipante;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Proposta de adesão: preenchimento, envio para análise e decisão. A aprovação inscreve a pessoa no
 * plano na mesma transação.
 */
@Service
@Transactional
class PropostaServico {

    private final OportunidadeServico oportunidades;
    private final OportunidadeRepositorio repositorio;
    private final InscricaoParticipantes participantes;
    private final ConsultaEstrutura estrutura;
    private final ControleAcesso acesso;
    private final TrilhaAuditoria trilha;
    private final Cifrador cifrador;

    PropostaServico(OportunidadeServico oportunidades, OportunidadeRepositorio repositorio,
            InscricaoParticipantes participantes, ConsultaEstrutura estrutura, ControleAcesso acesso,
            TrilhaAuditoria trilha, Cifrador cifrador) {
        this.oportunidades = oportunidades;
        this.repositorio = repositorio;
        this.participantes = participantes;
        this.estrutura = estrutura;
        this.acesso = acesso;
        this.trilha = trilha;
        this.cifrador = cifrador;
    }

    public OportunidadeSaida criar(UUID oportunidadeId, PropostaEntrada dados) {
        Oportunidade oportunidade = oportunidades.paraAlterar(oportunidadeId, dados.versao());
        oportunidades.exigirAberta(oportunidade);
        if (oportunidade.propostaEmAndamento().isPresent()) {
            throw new ConflitoExcecao("Já existe uma proposta em andamento para esta pessoa.");
        }
        if (dados.cpf() == null) {
            throw new RegraNegocioExcecao("Informe o CPF.");
        }
        PropostaAdesao proposta = new PropostaAdesao();
        proposta.oportunidade = oportunidade;
        proposta.planoId = oportunidade.planoId;
        proposta.patrocinadorId = oportunidade.patrocinadorId;
        proposta.situacao = SituacaoProposta.EM_PREENCHIMENTO;
        proposta.criadaEm = oportunidades.agora();
        preencher(proposta, dados);
        proposta.numero = repositorio.proximoNumeroDeProposta();
        oportunidade.propostas.add(proposta);
        oportunidade.etapa = Etapa.EM_PROPOSTA;
        return gravar(Acao.INCLUSAO, oportunidade, proposta);
    }

    public OportunidadeSaida alterar(UUID oportunidadeId, UUID id, PropostaEntrada dados) {
        Oportunidade oportunidade = oportunidades.paraAlterar(oportunidadeId, dados.versao());
        PropostaAdesao proposta = na(oportunidade, id, SituacaoProposta.EM_PREENCHIMENTO);
        preencher(proposta, dados);
        return gravar(Acao.ALTERACAO, oportunidade, proposta);
    }

    private void preencher(PropostaAdesao proposta, PropostaEntrada dados) {
        // A Lei 11.053/2004 só prevê a escolha do regime em planos com saldo de conta (CD e CV).
        if (estrutura.beneficioDefinido(proposta.planoId)
                && (dados.percentualContribuicao() != null || dados.regimeTributario() != null)) {
            throw new RegraNegocioExcecao("Em plano de benefício definido, a contribuição segue o regulamento"
                    + " e não há escolha de regime tributário.");
        }
        if (dados.cpf() != null) {
            String cpf = Cpf.normalizar(dados.cpf());
            String indice = cifrador.indice(ColunaCpfProposta.CAMPO, cpf);
            if (repositorio.propostaEmAndamento(indice, proposta.planoId, proposta.patrocinadorId, proposta.id)) {
                throw new ConflitoExcecao(
                        "Já existe uma proposta em andamento com este CPF para este plano e patrocinador.");
            }
            if (participantes.inscrito(cpf, proposta.planoId, proposta.patrocinadorId)) {
                throw new ConflitoExcecao("Já existe inscrição com este CPF neste plano e patrocinador.");
            }
            proposta.cpf = cpf;
            proposta.cpfIndice = indice;
        }
        proposta.dataNascimento = dados.dataNascimento();
        proposta.matricula = dados.matricula().strip();
        proposta.percentualContribuicao = dados.percentualContribuicao();
        proposta.regimeTributario = dados.regimeTributario();
    }

    /** Envia para análise a proposta assinada, depois de confirmada a entrega dos documentos do plano. */
    public OportunidadeSaida enviar(UUID oportunidadeId, UUID id, EnvioEntrada dados) {
        Oportunidade oportunidade = oportunidades.paraAlterar(oportunidadeId, dados.versao());
        PropostaAdesao proposta = na(oportunidade, id, SituacaoProposta.EM_PREENCHIMENTO);
        if (!dados.documentosEntregues()) {
            throw new RegraNegocioExcecao("Confirme que a pessoa recebeu o regulamento e o material explicativo.");
        }
        if (dados.dataAssinatura().isAfter(oportunidades.hoje())) {
            throw new RegraNegocioExcecao("A data de assinatura não pode ser futura.");
        }
        estrutura.verificarInscricaoPermitida(proposta.planoId, proposta.patrocinadorId, dados.dataAssinatura());
        proposta.regulamento = estrutura.regulamentoVigente(proposta.planoId, dados.dataAssinatura())
                .orElseThrow(() -> new RegraNegocioExcecao(
                        "O plano não tem regulamento em vigor cadastrado na data da assinatura."));
        proposta.dataAssinatura = dados.dataAssinatura();
        proposta.enviadaPor = acesso.loginAtual();
        proposta.motivo = null;
        proposta.situacao = SituacaoProposta.EM_ANALISE;
        return gravar(Acao.ALTERACAO, oportunidade, proposta);
    }

    /** Quem enviou a proposta não pode decidi-la. */
    public OportunidadeSaida decidir(UUID oportunidadeId, UUID id, DecisaoEntrada dados) {
        Oportunidade oportunidade = oportunidades.paraAlterar(oportunidadeId, dados.versao());
        PropostaAdesao proposta = na(oportunidade, id, SituacaoProposta.EM_ANALISE);
        if (proposta.enviadaPor.equals(acesso.loginAtual())) {
            throw new RegraNegocioExcecao("A proposta deve ser analisada por outra pessoa, e não por quem a enviou.");
        }
        String motivo = OportunidadeServico.vazioParaNulo(dados.motivo());
        if (dados.decisao() != Decisao.APROVAR && motivo == null) {
            throw new RegraNegocioExcecao("Informe o motivo da devolução ou da recusa.");
        }
        if (dados.decisao() == Decisao.DEVOLVER) {
            proposta.situacao = SituacaoProposta.EM_PREENCHIMENTO;
            proposta.motivo = motivo;
            return gravar(Acao.ALTERACAO, oportunidade, proposta);
        }
        proposta.decididaPor = acesso.loginAtual();
        proposta.decididaEm = oportunidades.agora();
        proposta.motivo = motivo;
        if (dados.decisao() == Decisao.RECUSAR) {
            proposta.situacao = SituacaoProposta.RECUSADA;
            oportunidade.etapa = Etapa.INTERESSADA;
        } else {
            oportunidade.pessoaId = inscrever(oportunidade, proposta, dados.dataInscricao());
            oportunidade.etapa = Etapa.ADERIU;
            proposta.situacao = SituacaoProposta.APROVADA;
        }
        return gravar(Acao.ALTERACAO, oportunidade, proposta);
    }

    private UUID inscrever(Oportunidade oportunidade, PropostaAdesao proposta, LocalDate dataInscricao) {
        if (dataInscricao == null) {
            throw new RegraNegocioExcecao("Informe a data de inscrição.");
        }
        if (dataInscricao.isBefore(proposta.dataAssinatura) || dataInscricao.isAfter(oportunidades.hoje())) {
            throw new RegraNegocioExcecao("A data de inscrição deve ficar entre a assinatura da proposta e hoje.");
        }
        return participantes.inscrever(new NovoParticipante(proposta.cpf, oportunidade.nome,
                proposta.dataNascimento, oportunidade.email, oportunidade.telefone, proposta.planoId,
                proposta.patrocinadorId, proposta.matricula, dataInscricao));
    }

    public OportunidadeSaida cancelar(UUID oportunidadeId, UUID id, CancelamentoEntrada dados) {
        Oportunidade oportunidade = oportunidades.paraAlterar(oportunidadeId, dados.versao());
        PropostaAdesao proposta = localizar(oportunidade, id);
        if (!proposta.situacao.emAndamento()) {
            throw new RegraNegocioExcecao("Só é possível cancelar uma proposta em andamento.");
        }
        proposta.situacao = SituacaoProposta.CANCELADA;
        proposta.motivo = dados.motivo().strip();
        oportunidade.etapa = Etapa.INTERESSADA;
        return gravar(Acao.ALTERACAO, oportunidade, proposta);
    }

    private OportunidadeSaida gravar(Acao acao, Oportunidade oportunidade, PropostaAdesao proposta) {
        oportunidades.gravar(oportunidade);
        trilha.registrar(acao, "proposta-adesao", oportunidade.id, OportunidadeServico.titulares(oportunidade),
                Map.of("numero", proposta.numero, "situacao", proposta.situacao));
        return oportunidades.saida(oportunidade);
    }

    private static PropostaAdesao na(Oportunidade oportunidade, UUID id, SituacaoProposta esperada) {
        PropostaAdesao proposta = localizar(oportunidade, id);
        if (proposta.situacao != esperada) {
            throw new RegraNegocioExcecao(esperada == SituacaoProposta.EM_ANALISE
                    ? "A proposta não está em análise." : "A proposta já foi enviada ou encerrada.");
        }
        return proposta;
    }

    private static PropostaAdesao localizar(Oportunidade oportunidade, UUID id) {
        return oportunidade.propostas.stream().filter(proposta -> proposta.id.equals(id)).findFirst()
                .orElseThrow(() -> new NaoEncontradoExcecao("Proposta não encontrada."));
    }
}
