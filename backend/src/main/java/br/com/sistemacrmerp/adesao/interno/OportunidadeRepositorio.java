package br.com.sistemacrmerp.adesao.interno;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

interface OportunidadeRepositorio extends JpaRepository<Oportunidade, UUID>, JpaSpecificationExecutor<Oportunidade> {

    @Query("""
            select o from Oportunidade o
            where exists (select p.id from PropostaAdesao p where p.oportunidade = o and p.cpfIndice = :cpfIndice)
            order by o.criadaEm
            """)
    List<Oportunidade> porCpf(String cpfIndice);

    @Query("""
            select count(p) > 0 from PropostaAdesao p
            where p.cpfIndice = :cpfIndice and p.planoId = :planoId and p.patrocinadorId = :patrocinadorId
              and p.situacao in (EM_PREENCHIMENTO, EM_ANALISE) and (:ignorada is null or p.id <> :ignorada)
            """)
    boolean propostaEmAndamento(String cpfIndice, UUID planoId, UUID patrocinadorId, UUID ignorada);

    @Query(value = "SELECT nextval('proposta_adesao_numero')", nativeQuery = true)
    long proximoNumeroDeProposta();
}
