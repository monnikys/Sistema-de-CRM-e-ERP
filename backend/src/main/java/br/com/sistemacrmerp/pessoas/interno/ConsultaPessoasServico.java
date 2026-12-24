package br.com.sistemacrmerp.pessoas.interno;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import br.com.sistemacrmerp.comum.Cpf;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.estrutura.ConsultaEstrutura;
import br.com.sistemacrmerp.pessoas.ConsultaPessoas;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
class ConsultaPessoasServico implements ConsultaPessoas {

    private final PessoaRepositorio pessoas;
    private final ConsultaEstrutura estrutura;

    ConsultaPessoasServico(PessoaRepositorio pessoas, ConsultaEstrutura estrutura) {
        this.pessoas = pessoas;
        this.estrutura = estrutura;
    }

    @Override
    public DadosTitular buscarTitular(UUID id) {
        Pessoa pessoa = pessoas.findById(id)
                .orElseThrow(() -> new NaoEncontradoExcecao("Participante não encontrado."));
        ContaBancaria conta = pessoa.banco == null ? null
                : new ContaBancaria(pessoa.banco, pessoa.agencia, pessoa.conta);
        List<InscricaoTitular> inscricoes = pessoa.inscricoes.stream()
                .map(inscricao -> new InscricaoTitular(estrutura.nomePlano(inscricao.planoId),
                        estrutura.nomePatrocinador(inscricao.patrocinadorId), inscricao.matricula,
                        inscricao.situacao.name(), inscricao.dataInscricao))
                .toList();
        return new DadosTitular(pessoa.id, Cpf.formatar(pessoa.cpf), pessoa.nome, pessoa.dataNascimento,
                pessoa.email, pessoa.telefone, conta, inscricoes);
    }

    @Override
    public Map<UUID, String> nomes(Set<UUID> ids) {
        return pessoas.findAllById(ids).stream().collect(Collectors.toMap(pessoa -> pessoa.id, pessoa -> pessoa.nome));
    }

    @Override
    public Optional<PessoaInscrita> inscricoes(UUID id) {
        return pessoas.findById(id).map(pessoa -> new PessoaInscrita(pessoa.id, pessoa.nome,
                pessoa.inscricoes.stream()
                        .map(inscricao -> new PlanoInscrito(inscricao.planoId, inscricao.patrocinadorId,
                                inscricao.situacao == SituacaoInscricao.DESLIGADO)).toList()));
    }

    @Override
    public List<InscritoNoPlano> inscritos(UUID planoId) {
        return pessoas.inscritos(planoId);
    }
}
