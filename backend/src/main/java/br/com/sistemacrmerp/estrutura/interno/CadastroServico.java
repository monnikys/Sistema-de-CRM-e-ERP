package br.com.sistemacrmerp.estrutura.interno;

import java.util.List;
import java.util.UUID;

import br.com.sistemacrmerp.comum.ConflitoExcecao;
import br.com.sistemacrmerp.comum.NaoEncontradoExcecao;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.EntidadeEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.EntidadeSaida;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PatrocinadorEntrada;
import br.com.sistemacrmerp.estrutura.interno.EstruturaDados.PatrocinadorSaida;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Cadastros da entidade e dos patrocinadores.
 */
@Service
@Transactional
class CadastroServico {

    private final EntidadeRepositorio entidades;
    private final PatrocinadorRepositorio patrocinadores;

    CadastroServico(EntidadeRepositorio entidades, PatrocinadorRepositorio patrocinadores) {
        this.entidades = entidades;
        this.patrocinadores = patrocinadores;
    }

    @Transactional(readOnly = true)
    public EntidadeSaida buscarEntidade() {
        return entidades.buscarUnica().map(CadastroServico::saida)
                .orElseThrow(() -> new NaoEncontradoExcecao("A entidade ainda não foi cadastrada."));
    }

    /** Cadastra a entidade no primeiro uso do ambiente e a altera nos seguintes. */
    public EntidadeSaida salvarEntidade(EntidadeEntrada dados) {
        Entidade entidade = entidades.buscarUnica().orElseGet(Entidade::new);
        if (entidade.id != null) {
            ConflitoExcecao.verificarVersao(entidade.versao, dados.versao());
        }
        entidade.cnpj = Cnpj.normalizar(dados.cnpj());
        entidade.razaoSocial = dados.razaoSocial().strip();
        entidade.sigla = dados.sigla().strip();
        entidade.codigoPrevic = dados.codigoPrevic() == null || dados.codigoPrevic().isBlank()
                ? null : dados.codigoPrevic().strip();
        return saida(entidades.saveAndFlush(entidade));
    }

    @Transactional(readOnly = true)
    public List<PatrocinadorSaida> listarPatrocinadores() {
        return patrocinadores.findAllByOrderByRazaoSocial().stream().map(CadastroServico::saida).toList();
    }

    public PatrocinadorSaida criarPatrocinador(PatrocinadorEntrada dados) {
        return gravar(new Patrocinador(), dados);
    }

    public PatrocinadorSaida alterarPatrocinador(UUID id, PatrocinadorEntrada dados) {
        Patrocinador patrocinador = patrocinadores.findById(id)
                .orElseThrow(() -> new NaoEncontradoExcecao("Patrocinador não encontrado."));
        ConflitoExcecao.verificarVersao(patrocinador.versao, dados.versao());
        return gravar(patrocinador, dados);
    }

    private PatrocinadorSaida gravar(Patrocinador patrocinador, PatrocinadorEntrada dados) {
        String cnpj = Cnpj.normalizar(dados.cnpj());
        patrocinadores.findByCnpj(cnpj).filter(outro -> outro != patrocinador).ifPresent(outro -> {
            throw new ConflitoExcecao("Já existe um patrocinador com este CNPJ.");
        });
        patrocinador.cnpj = cnpj;
        patrocinador.razaoSocial = dados.razaoSocial().strip();
        patrocinador.tipo = dados.tipo();
        return saida(patrocinadores.saveAndFlush(patrocinador));
    }

    private static EntidadeSaida saida(Entidade entidade) {
        return new EntidadeSaida(entidade.cnpj, entidade.razaoSocial, entidade.sigla, entidade.codigoPrevic,
                entidade.versao);
    }

    private static PatrocinadorSaida saida(Patrocinador patrocinador) {
        return new PatrocinadorSaida(patrocinador.id, patrocinador.cnpj, patrocinador.razaoSocial,
                patrocinador.tipo, patrocinador.versao);
    }
}
