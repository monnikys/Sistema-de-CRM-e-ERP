package br.com.sistemacrmerp.privacidade.interno;

import java.util.UUID;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

interface PedidoRepositorio extends JpaRepository<PedidoTitular, UUID> {

    /** Pendentes primeiro, do prazo mais próximo ao mais distante; depois, os concluídos mais recentes. */
    @Query("""
            select p from PedidoTitular p
            order by case when p.dataConclusao is null then 0 else 1 end,
                     case when p.dataConclusao is null then p.prazo end, p.dataConclusao desc, p.numero desc
            """)
    Page<PedidoTitular> listar(Pageable pagina);

    @Query(value = "SELECT nextval('pedido_titular_numero')", nativeQuery = true)
    long proximoNumero();
}
