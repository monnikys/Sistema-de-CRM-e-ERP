package br.com.sistemacrmerp.privacidade.interno;

import java.util.UUID;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/**
 * Item do inventário: para que os dados são usados, com qual base legal, por quanto tempo e com
 * quem são compartilhados.
 */
@Entity
class TratamentoDados {

    @Id
    @GeneratedValue
    UUID id;
    String finalidade;
    String dados;
    String origem;
    @Enumerated(EnumType.STRING)
    BaseLegal baseLegal;
    String compartilhamento;
    String prazoGuarda;
    @Version
    long versao;
}
