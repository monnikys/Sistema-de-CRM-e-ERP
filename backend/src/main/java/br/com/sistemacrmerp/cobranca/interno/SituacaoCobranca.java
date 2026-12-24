package br.com.sistemacrmerp.cobranca.interno;

/**
 * Situação da cobrança. O atraso não é uma situação: depende da data da consulta.
 */
enum SituacaoCobranca {
    ABERTA, PAGA, CANCELADA
}
