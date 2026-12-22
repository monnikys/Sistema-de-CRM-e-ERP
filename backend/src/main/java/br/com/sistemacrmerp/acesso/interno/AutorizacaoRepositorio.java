package br.com.sistemacrmerp.acesso.interno;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface AutorizacaoRepositorio extends JpaRepository<AutorizacaoAcesso, UUID> {

    List<AutorizacaoAcesso> findByLogin(String login);

    List<AutorizacaoAcesso> findAllByOrderByLogin();
}
