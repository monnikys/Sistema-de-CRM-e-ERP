package br.com.sistemacrmerp.cobranca.interno;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface ProgramadaRepositorio extends JpaRepository<CobrancaProgramada, UUID> {

    List<CobrancaProgramada> findAllByPessoaIdOrderByInicio(UUID pessoaId);

    boolean existsByPessoaIdAndPlanoIdAndPatrocinadorId(UUID pessoaId, UUID planoId, UUID patrocinadorId);

    @Query("""
            select p from CobrancaProgramada p
            where p.planoId = :planoId and p.inicio <= :competencia and (p.fim is null or p.fim >= :competencia)
            """)
    List<CobrancaProgramada> vigentes(UUID planoId, LocalDate competencia);
}
