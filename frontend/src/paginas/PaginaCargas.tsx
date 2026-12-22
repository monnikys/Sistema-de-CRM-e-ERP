import { useState, type FormEvent } from 'react';
import { Link, useNavigate } from 'react-router';
import { mensagemDeErro, useApi } from '../api/cliente';
import { useConsulta } from '../api/useConsulta';
import type { Carga, DetalheCarga, Pagina } from '../api/tipos';
import { Aguarde } from '../componentes/Aguarde';
import { Paginacao } from '../componentes/Paginacao';
import { Tabela } from '../componentes/Tabela';
import { formatarMomento, SITUACOES_CARGA } from '../formatos';

export function PaginaCargas() {
  const { chamar } = useApi();
  const navegar = useNavigate();
  const [numero, setNumero] = useState(0);
  const { dados: pagina, erro } = useConsulta<Pagina<Carga>>(`/api/cargas?pagina=${numero}`);
  const [enviando, setEnviando] = useState(false);
  const [aviso, setAviso] = useState<string | null>(null);

  async function enviar(evento: FormEvent<HTMLFormElement>) {
    evento.preventDefault();
    const corpo = new FormData(evento.currentTarget);
    setEnviando(true);
    setAviso(null);
    try {
      const { carga } = await chamar<DetalheCarga>('POST', '/api/cargas', corpo);
      await navegar(`/cargas/${carga.id}`);
    } catch (falha) {
      setAviso(mensagemDeErro(falha));
      setEnviando(false);
    }
  }

  return (
    <>
      <div className="titulo">
        <h1>Cargas de participantes</h1>
      </div>
      <form className="pesquisa" onSubmit={(evento) => void enviar(evento)}>
        <label>
          Arquivo CSV
          <input type="file" name="arquivo" accept=".csv,text/csv" required />
        </label>
        <button type="submit" disabled={enviando}>
          {enviando ? 'Enviando...' : 'Importar'}
        </button>
      </form>
      <p className="vazio">
        Separado por ponto e vírgula, com as colunas cpf, nome, data_nascimento, cnpb, cnpj_patrocinador, matricula,
        situacao e data_inscricao. As colunas email e telefone são opcionais.
      </p>
      {aviso && (
        <p className="erro" role="alert">
          {aviso}
        </p>
      )}
      {!pagina && <Aguarde erro={erro} />}
      {pagina && (
        <>
          <Tabela
            colunas={['Arquivo', 'Recebida em', 'Usuário', 'Situação', 'Linhas', 'Rejeitadas']}
            vazio="Nenhuma carga recebida."
            linhas={pagina.itens.map((carga) => ({
              id: carga.id,
              celulas: [
                <Link key="arquivo" to={`/cargas/${carga.id}`}>
                  {carga.arquivo}
                </Link>,
                formatarMomento(carga.recebidaEm),
                carga.usuario,
                SITUACOES_CARGA[carga.situacao],
                carga.total,
                carga.rejeitadas,
              ],
            }))}
          />
          <Paginacao pagina={pagina} aoMudar={setNumero} />
        </>
      )}
    </>
  );
}
