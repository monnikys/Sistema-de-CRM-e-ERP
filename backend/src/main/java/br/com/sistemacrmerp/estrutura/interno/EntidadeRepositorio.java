package br.com.sistemacrmerp.estrutura.interno;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface EntidadeRepositorio extends JpaRepository<Entidade, UUID> {

    /** O banco garante que existe no máximo uma entidade por ambiente. */
    @Query("select e from Entidade e")
    Optional<Entidade> buscarUnica();
}
