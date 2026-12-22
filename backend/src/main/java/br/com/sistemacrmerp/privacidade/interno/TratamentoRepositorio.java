package br.com.sistemacrmerp.privacidade.interno;

import java.util.List;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

interface TratamentoRepositorio extends JpaRepository<TratamentoDados, UUID> {

    List<TratamentoDados> findAllByOrderByFinalidade();
}
