package br.com.sistemacrmerp.pessoas.interno;

import java.util.Base64;
import java.util.Map;

import br.com.sistemacrmerp.comum.Cifrador;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.configuration.FluentConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Confere a migração de um banco que já tem CPF em texto claro.
 */
@Testcontainers
class MigracaoCpfTest {

    @Container
    static PostgreSQLContainer banco = new PostgreSQLContainer("postgres:18-alpine");

    @Test
    void cifraOsCpfsJaGravados() {
        DriverManagerDataSource dados =
                new DriverManagerDataSource(banco.getJdbcUrl(), banco.getUsername(), banco.getPassword());
        JdbcTemplate jdbc = new JdbcTemplate(dados);
        Cifrador cifrador = new Cifrador(Map.of("k1", chave(1)), "k1", chave(2));
        FluentConfiguration configuracao = Flyway.configure().dataSource(dados).locations("classpath:db/migracao")
                .placeholders(Map.of("usuarioAplicacao", banco.getUsername()))
                .javaMigrations(new V5__Cifra_cpf_e_dados_bancarios(cifrador));
        configuracao.target("4").load().migrate();
        jdbc.update("""
                INSERT INTO pessoa (id, cpf, nome, data_nascimento, versao)
                VALUES (gen_random_uuid(), '52998224725', 'Ana', DATE '1980-01-01', 0)
                """);

        configuracao.target("5").load().migrate();

        Map<String, Object> pessoa = jdbc.queryForMap("SELECT * FROM pessoa");
        assertThat(pessoa).doesNotContainKey("cpf")
                .containsEntry("cpf_indice", cifrador.indice(ColunasCifradas.CPF, "52998224725"));
        assertThat(cifrador.decifrar(ColunasCifradas.CPF, (String) pessoa.get("cpf_cifrado")))
                .isEqualTo("52998224725");
    }

    private static String chave(int valor) {
        byte[] conteudo = new byte[32];
        conteudo[0] = (byte) valor;
        return Base64.getEncoder().encodeToString(conteudo);
    }
}
