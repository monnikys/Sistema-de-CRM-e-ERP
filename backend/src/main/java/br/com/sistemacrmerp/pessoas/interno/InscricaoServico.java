package br.com.sistemacrmerp.pessoas.interno;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.Cifrador;
import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.Cpf;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.pessoas.InscricaoParticipantes;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.InscricaoEntrada;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class InscricaoServico implements InscricaoParticipantes {

    private final PessoaRepositorio pessoas;
    private final ParticipanteServico participantes;
    private final TrilhaAuditoria trilha;
    private final Cifrador cifrador;

    InscricaoServico(PessoaRepositorio pessoas, ParticipanteServico participantes, TrilhaAuditoria trilha,
            Cifrador cifrador) {
        this.pessoas = pessoas;
        this.participantes = participantes;
        this.trilha = trilha;
        this.cifrador = cifrador;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean inscrito(String cpf, UUID planoId, UUID patrocinadorId) {
        return pessoas.findByCpfIndice(indice(cpf)).filter(pessoa -> inscrita(pessoa, planoId, patrocinadorId))
                .isPresent();
    }

    @Override
    public UUID inscrever(NovoParticipante dados) {
        String indice = indice(dados.cpf());
        Pessoa pessoa = pessoas.findByCpfIndice(indice).orElseGet(Pessoa::new);
        boolean nova = pessoa.id == null;
        if (nova) {
            pessoa.cpf = Cpf.normalizar(dados.cpf());
            pessoa.cpfIndice = indice;
            pessoa.nome = dados.nome();
            pessoa.dataNascimento = dados.dataNascimento();
        } else if (!pessoa.dataNascimento.equals(dados.dataNascimento())) {
            throw new RegraNegocioExcecao("Já existe um cadastro com este CPF e outra data de nascimento."
                    + " Confira o documento e corrija a proposta ou o cadastro do participante.");
        } else if (inscrita(pessoa, dados.planoId(), dados.patrocinadorId())) {
            throw new ConflitoExcecao("A pessoa já está inscrita neste plano por este patrocinador.");
        }
        pessoa.email = pessoa.email == null ? dados.email() : pessoa.email;
        pessoa.telefone = pessoa.telefone == null ? dados.telefone() : pessoa.telefone;

        Inscricao inscricao = new Inscricao();
        inscricao.planoId = dados.planoId();
        inscricao.patrocinadorId = dados.patrocinadorId();
        participantes.preencher(inscricao, new InscricaoEntrada(dados.planoId(), dados.patrocinadorId(),
                dados.matricula(), SituacaoInscricao.ATIVO, dados.dataInscricao()));
        pessoa.inscricoes.add(inscricao);
        pessoas.saveAndFlush(pessoa);

        List<UUID> titulares = List.of(pessoa.id);
        trilha.registrar(nova ? Acao.INCLUSAO : Acao.ALTERACAO, "participante", pessoa.id, titulares,
                Map.of("origem", "proposta de adesão"));
        trilha.registrar(Acao.INCLUSAO, "inscricao", inscricao.id, titulares,
                Map.of("planoId", inscricao.planoId, "patrocinadorId", inscricao.patrocinadorId));
        return pessoa.id;
    }

    private static boolean inscrita(Pessoa pessoa, UUID planoId, UUID patrocinadorId) {
        return pessoa.inscricoes.stream().anyMatch(inscricao -> inscricao.planoId.equals(planoId)
                && inscricao.patrocinadorId.equals(patrocinadorId));
    }

    private String indice(String cpf) {
        return cifrador.indice(ColunasCifradas.CPF, Cpf.normalizar(cpf));
    }
}
