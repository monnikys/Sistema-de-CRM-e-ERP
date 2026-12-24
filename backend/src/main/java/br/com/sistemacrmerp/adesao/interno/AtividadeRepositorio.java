package br.com.sistemacrmerp.adesao.interno;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

interface AtividadeRepositorio extends JpaRepository<Atividade, UUID>, JpaSpecificationExecutor<Atividade> {

    /** Traz a oportunidade junto, pois a agenda mostra os dados da pessoa. */
    @Override
    @EntityGraph(attributePaths = "oportunidade")
    Page<Atividade> findAll(Specification<Atividade> filtro, Pageable pagina);
}
