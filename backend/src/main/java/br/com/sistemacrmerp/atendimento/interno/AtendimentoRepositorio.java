package br.com.sistemacrmerp.atendimento.interno;

import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

interface AtendimentoRepositorio extends JpaRepository<Atendimento, UUID>, JpaSpecificationExecutor<Atendimento> {

    /** Traz o assunto junto, pois as listas mostram o nome dele. */
    @Override
    @EntityGraph(attributePaths = "assunto")
    Page<Atendimento> findAll(Specification<Atendimento> filtro, Pageable pagina);

    List<Atendimento> findAllByPessoaIdOrderByCriadoEm(UUID pessoaId);

    @Query(value = "SELECT nextval('atendimento_numero')", nativeQuery = true)
    long proximoNumero();
}
