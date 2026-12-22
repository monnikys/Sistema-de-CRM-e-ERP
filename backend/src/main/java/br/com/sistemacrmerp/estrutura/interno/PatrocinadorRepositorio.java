package br.com.sistemacrmerp.estrutura.interno;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface PatrocinadorRepositorio extends JpaRepository<Patrocinador, UUID> {

    List<Patrocinador> findAllByOrderByRazaoSocial();

    Optional<Patrocinador> findByCnpj(String cnpj);
}
