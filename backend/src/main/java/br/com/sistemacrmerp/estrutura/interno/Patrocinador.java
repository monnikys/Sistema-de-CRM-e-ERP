package br.com.sistemacrmerp.estrutura.interno;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/**
 * Patrocinador ou instituidor de um ou mais planos.
 */
@Entity
class Patrocinador {

    @Id
    @GeneratedValue
    UUID id;
    String cnpj;
    String razaoSocial;
    @Enumerated(EnumType.STRING)
    TipoPatrocinador tipo;
    @Version
    long versao;
}
