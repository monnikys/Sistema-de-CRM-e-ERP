package br.com.sistemacrmerp.atendimento.interno;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface AssuntoRepositorio extends JpaRepository<AssuntoAtendimento, UUID> {

    List<AssuntoAtendimento> findAllByOrderByNome();

    Optional<AssuntoAtendimento> findByNomeIgnoreCase(String nome);
}
