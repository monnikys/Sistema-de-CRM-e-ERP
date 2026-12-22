package br.com.sistemacrmerp.acesso.interno;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;

/**
 * Autoriza um usuário a ver um plano, um patrocinador ou a combinação dos dois.
 */
@Entity
class AutorizacaoAcesso {

    @Id
    @GeneratedValue
    UUID id;
    /** Nome de usuário no Keycloak, em minúsculas. */
    String login;
    UUID planoId;
    UUID patrocinadorId;
}
