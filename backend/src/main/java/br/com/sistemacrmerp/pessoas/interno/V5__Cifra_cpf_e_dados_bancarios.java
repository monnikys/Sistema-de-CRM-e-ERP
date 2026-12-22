package br.com.sistemacrmerp.pessoas.interno;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

import br.com.sistemacrmerp.comum.Cifrador;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;
import org.springframework.stereotype.Component;

/**
 * Migração 5: cifra os CPFs já gravados, remove a coluna em texto claro e cria as colunas de
 * dados bancários. É feita em Java porque as chaves não ficam no banco.
 */
@Component
class V5__Cifra_cpf_e_dados_bancarios extends BaseJavaMigration {

    private static final int TAMANHO_LOTE = 1000;

    private final Cifrador cifrador;

    V5__Cifra_cpf_e_dados_bancarios(Cifrador cifrador) {
        this.cifrador = cifrador;
    }

    @Override
    public void migrate(Context contexto) throws Exception {
        Connection conexao = contexto.getConnection();
        try (Statement comando = conexao.createStatement()) {
            comando.execute("""
                    ALTER TABLE pessoa
                        ADD COLUMN cpf_cifrado varchar(200),
                        ADD COLUMN cpf_indice varchar(64) UNIQUE,
                        ADD COLUMN banco varchar(3) CHECK (banco ~ '^[0-9]{3}$'),
                        ADD COLUMN agencia_cifrada varchar(200),
                        ADD COLUMN conta_cifrada varchar(200),
                        ADD CHECK ((banco IS NULL) = (agencia_cifrada IS NULL)
                            AND (banco IS NULL) = (conta_cifrada IS NULL))
                    """);
            cifrar(conexao);
            comando.execute("""
                    ALTER TABLE pessoa
                        ALTER COLUMN cpf_cifrado SET NOT NULL,
                        ALTER COLUMN cpf_indice SET NOT NULL,
                        DROP COLUMN cpf
                    """);
            // Remover a coluna não apaga os valores do disco; reescrever a tabela, sim.
            comando.execute("CLUSTER pessoa USING pessoa_pkey");
        }
    }

    private void cifrar(Connection conexao) throws Exception {
        try (Statement leitura = conexao.createStatement();
                PreparedStatement gravacao = conexao.prepareStatement(
                        "UPDATE pessoa SET cpf_cifrado = ?, cpf_indice = ? WHERE id = ?")) {
            leitura.setFetchSize(TAMANHO_LOTE);
            try (ResultSet pessoas = leitura.executeQuery("SELECT id, cpf FROM pessoa")) {
                int pendentes = 0;
                while (pessoas.next()) {
                    String cpf = pessoas.getString("cpf");
                    gravacao.setString(1, cifrador.cifrar(ColunasCifradas.CPF, cpf));
                    gravacao.setString(2, cifrador.indice(ColunasCifradas.CPF, cpf));
                    gravacao.setObject(3, pessoas.getObject("id"));
                    gravacao.addBatch();
                    if (++pendentes % TAMANHO_LOTE == 0) {
                        gravacao.executeBatch();
                    }
                }
                gravacao.executeBatch();
            }
        }
    }
}
