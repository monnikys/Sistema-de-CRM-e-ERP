package br.com.sistemacrmerp.estrutura.interno;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface PlanoRepositorio extends JpaRepository<Plano, UUID> {

    List<Plano> findAllByOrderByNome();

    Optional<Plano> findByCnpb(String cnpb);

    /** Avança a versão do plano quando só os regulamentos ou os convênios mudam. */
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select p from Plano p where p.id = :id")
    Optional<Plano> buscarParaAlterarVinculos(UUID id);
}
