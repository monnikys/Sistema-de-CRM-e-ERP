package br.com.sistemacrmerp.pessoas.interno;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import br.com.sistemacrmerp.auditoria.Acao;
import br.com.sistemacrmerp.auditoria.TrilhaAuditoria;
import br.com.sistemacrmerp.comum.Cifrador;
import br.com.sistemacrmerp.comum.Cpf;
import br.com.sistemacrmerp.comum.RegraNegocioExcecao;
import br.com.sistemacrmerp.pessoas.ImportacaoParticipantes;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.InscricaoEntrada;
import br.com.sistemacrmerp.pessoas.interno.PessoasDados.ParticipanteEntrada;
import jakarta.validation.Validator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
class ImportacaoServico implements ImportacaoParticipantes {

    private final PessoaRepositorio pessoas;
    private final ParticipanteServico participantes;
    private final TrilhaAuditoria trilha;
    private final Cifrador cifrador;
    private final Validator validador;

    ImportacaoServico(PessoaRepositorio pessoas, ParticipanteServico participantes, TrilhaAuditoria trilha,
            Cifrador cifrador, Validator validador) {
        this.pessoas = pessoas;
        this.participantes = participantes;
        this.trilha = trilha;
        this.cifrador = cifrador;
        this.validador = validador;
    }

    @Override
    public Resultado importar(ParticipanteImportado dados, Map<String, ?> origem) {
        ParticipanteEntrada cadastro = validar(new ParticipanteEntrada(completarCpf(dados.cpf()), dados.nome(),
                dados.dataNascimento(), vazioParaNulo(dados.email()), vazioParaNulo(dados.telefone())));
        InscricaoEntrada entrada = validar(new InscricaoEntrada(dados.planoId(), dados.patrocinadorId(),
                dados.matricula(), situacao(dados.situacao()), dados.dataInscricao()));

        String cpf = Cpf.normalizar(cadastro.cpf());
        String indice = cifrador.indice(ColunasCifradas.CPF, cpf);
        Pessoa pessoa = pessoas.findByCpfIndice(indice).orElseGet(Pessoa::new);
        boolean nova = pessoa.id == null;
        List<?> antes = estado(pessoa);
        pessoa.cpf = cpf;
        pessoa.cpfIndice = indice;
        pessoa.nome = cadastro.nome().strip();
        pessoa.dataNascimento = cadastro.dataNascimento();
        pessoa.email = cadastro.email() == null ? pessoa.email : cadastro.email();
        pessoa.telefone = cadastro.telefone() == null ? pessoa.telefone : cadastro.telefone();

        Inscricao inscricao = pessoa.inscricoes.stream()
                .filter(item -> item.planoId.equals(entrada.planoId())
                        && item.patrocinadorId.equals(entrada.patrocinadorId()))
                .findFirst().orElseGet(Inscricao::new);
        participantes.preencher(inscricao, entrada);
        if (inscricao.planoId == null) {
            inscricao.planoId = entrada.planoId();
            inscricao.patrocinadorId = entrada.patrocinadorId();
            pessoa.inscricoes.add(inscricao);
        }
        if (!nova && antes.equals(estado(pessoa))) {
            return Resultado.SEM_ALTERACAO;
        }
        pessoas.saveAndFlush(pessoa);
        Resultado resultado = nova ? Resultado.INCLUIDA : Resultado.ATUALIZADA;
        Map<String, Object> detalhes = new LinkedHashMap<>(origem);
        detalhes.put("resultado", resultado);
        trilha.registrar(Acao.IMPORTACAO, "participante", pessoa.id, List.of(pessoa.id), detalhes);
        return resultado;
    }

    /** Valores comparados para saber se a linha muda alguma coisa. */
    private static List<?> estado(Pessoa pessoa) {
        return Arrays.asList(pessoa.nome, pessoa.dataNascimento, pessoa.email, pessoa.telefone,
                pessoa.inscricoes.stream().map(item -> List.of(item.planoId, item.patrocinadorId, item.matricula,
                        item.situacao, item.dataInscricao)).toList());
    }

    /** Planilhas costumam remover os zeros à esquerda; os dígitos verificadores confirmam o número. */
    private static String completarCpf(String valor) {
        String cpf = valor == null ? "" : Cpf.normalizar(valor);
        return cpf.matches("[0-9]{8,10}") ? "0".repeat(11 - cpf.length()) + cpf : cpf;
    }

    private static SituacaoInscricao situacao(String valor) {
        try {
            return SituacaoInscricao.valueOf(valor);
        } catch (IllegalArgumentException excecao) {
            throw new RegraNegocioExcecao("situacao: use " + Arrays.stream(SituacaoInscricao.values())
                    .map(Enum::name).collect(Collectors.joining(", ")) + ".");
        }
    }

    /** As mensagens trazem o campo e o problema, nunca o valor recebido. */
    private <T> T validar(T dados) {
        String erros = validador.validate(dados).stream()
                .map(erro -> erro.getPropertyPath() + ": " + erro.getMessage())
                .sorted().collect(Collectors.joining("; "));
        if (!erros.isEmpty()) {
            throw new RegraNegocioExcecao(erros + ".");
        }
        return dados;
    }

    private static String vazioParaNulo(String valor) {
        return valor == null || valor.isBlank() ? null : valor.strip();
    }
}
