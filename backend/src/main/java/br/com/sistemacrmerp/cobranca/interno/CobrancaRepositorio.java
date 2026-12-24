package br.com.sistemacrmerp.cobranca.interno;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

interface CobrancaRepositorio extends JpaRepository<Cobranca, UUID>, JpaSpecificationExecutor<Cobranca> {

    List<Cobranca> findAllByPessoaIdOrderByVencimento(UUID pessoaId);

    /** Programações que já geraram cobrança na competência, mesmo que depois cancelada. */
    @Query("""
            select c.programadaId from Cobranca c
            where c.planoId = :planoId and c.competencia = :competencia and c.programadaId is not null
            """)
    Set<UUID> jaGeradas(UUID planoId, LocalDate competencia);

    @Query(value = "SELECT nextval('cobranca_numero') FROM generate_series(1, :quantidade)", nativeQuery = true)
    List<Long> proximosNumeros(int quantidade);
}
