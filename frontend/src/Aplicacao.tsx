import { useAutenticacao } from './autenticacao/contexto';
import { PaginaEntrada } from './paginas/PaginaEntrada';
import { PaginaInicial } from './paginas/PaginaInicial';

export function Aplicacao() {
  const { estado } = useAutenticacao();

  switch (estado.situacao) {
    case 'carregando':
      return <p className="cartao">Carregando...</p>;
    case 'erro':
      return (
        <p className="cartao" role="alert">
          {estado.mensagem}
        </p>
      );
    case 'anonimo':
      return <PaginaEntrada />;
    case 'autenticado':
      return <PaginaInicial />;
  }
}
