package br.com.sistemacrmerp.pessoas.interno;

import java.util.Optional;
import java.util.UUID;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

interface PessoaRepositorio extends JpaRepository<Pessoa, UUID> {

    boolean existsByCpf(String cpf);

    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select p from Pessoa p where p.id = :id")
    Optional<Pessoa> buscarParaAlterarInscricoes(UUID id);

    /** Pesquisa por CPF exato ou por parte do nome, com filtro opcional de plano. */
    @Query("""
            select p from Pessoa p
            where (:cpf is null or p.cpf = :cpf)
              and lower(p.nome) like :nome escape '\\'
              and (:planoId is null or exists (
                  select i.id from Pessoa q join q.inscricoes i where q = p and i.planoId = :planoId))
            order by p.nome, p.id
            """)
    Page<Pessoa> pesquisar(String cpf, String nome, UUID planoId, Pageable pagina);

    @Query("""
            select count(i) > 0 from Inscricao i
            where i.planoId = :planoId and i.patrocinadorId = :patrocinadorId and i.matricula = :matricula
              and (:ignorada is null or i.id <> :ignorada)
            """)
    boolean matriculaEmUso(UUID planoId, UUID patrocinadorId, String matricula, UUID ignorada);
}
