package br.com.sistemacrmerp;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

/**
 * No perfil {@code migracao}, encerra a aplicação assim que ela inicia, depois de o Flyway aplicar as
 * migrações e de o Hibernate conferir as tabelas.
 *
 * <p>Permite atualizar o banco em uma tarefa separada, a única que recebe a senha do dono das tabelas.
 */
@Component
@Profile("migracao")
class EncerramentoAposMigracao {

    private static final Logger LOG = LoggerFactory.getLogger(EncerramentoAposMigracao.class);

    @EventListener
    void encerrar(ApplicationReadyEvent evento) {
        LOG.info("Migrações do banco concluídas.");
        System.exit(SpringApplication.exit(evento.getApplicationContext(), () -> 0));
    }
}
