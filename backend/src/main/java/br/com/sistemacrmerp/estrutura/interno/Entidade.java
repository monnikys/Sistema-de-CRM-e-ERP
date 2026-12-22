package br.com.sistemacrmerp.estrutura.interno;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/**
 * O fundo de pensão (EFPC) dono do ambiente.
 */
@Entity
class Entidade {

    @Id
    @GeneratedValue
    UUID id;
    String cnpj;
    String razaoSocial;
    String sigla;
    String codigoPrevic;
    @Version
    long versao;
}
