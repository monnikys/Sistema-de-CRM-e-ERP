package br.com.sistemacrmerp.adesao.interno;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Version;
import org.hibernate.annotations.BatchSize;

/**
 * Pessoa que pode aderir a um plano, com os contatos feitos e as propostas de adesão.
 */
@Entity
class Oportunidade {

    @Id
    @GeneratedValue
    UUID id;
    String nome;
    String email;
    String telefone;
    UUID planoId;
    UUID patrocinadorId;
    @Enumerated(EnumType.STRING)
    Origem origem;
    @Enumerated(EnumType.STRING)
    Etapa etapa;
    @Enumerated(EnumType.STRING)
    MotivoPerda motivoPerda;
    /** Login de quem acompanha a pessoa. */
    String responsavel;
    /** Cadastro do participante, criado ou localizado na aprovação da proposta. */
    UUID pessoaId;
    Instant criadaEm;
    /** Muda a cada gravação, inclusive de atividades e propostas; por isso, também avança a versão. */
    Instant atualizadaEm;
    @Version
    long versao;

    @OneToMany(mappedBy = "oportunidade", cascade = CascadeType.ALL)
    @OrderBy("data desc, id")
    @BatchSize(size = 50)
    List<Atividade> atividades = new ArrayList<>();

    @OneToMany(mappedBy = "oportunidade", cascade = CascadeType.ALL)
    @OrderBy("numero desc")
    List<PropostaAdesao> propostas = new ArrayList<>();

    Optional<PropostaAdesao> propostaEmAndamento() {
        return propostas.stream().filter(proposta -> proposta.situacao.emAndamento()).findFirst();
    }
}
