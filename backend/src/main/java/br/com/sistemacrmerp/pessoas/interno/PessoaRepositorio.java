package br.com.sistemacrmerp.pessoas.interno;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface PessoaRepositorio extends JpaRepository<Pessoa, UUID>, JpaSpecificationExecutor<Pessoa> {

    boolean existsByCpfIndice(String cpfIndice);

    Optional<Pessoa> findByCpfIndice(String cpfIndice);

    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select p from Pessoa p where p.id = :id")
    Optional<Pessoa> buscarParaAlterarInscricoes(UUID id);

    @Query("""
            select count(i) > 0 from Inscricao i
            where i.planoId = :planoId and i.patrocinadorId = :patrocinadorId and i.matricula = :matricula
              and (:ignorada is null or i.id <> :ignorada)
            """)
    boolean matriculaEmUso(UUID planoId, UUID patrocinadorId, String matricula, UUID ignorada);
}
