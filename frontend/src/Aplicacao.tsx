import { Navigate, Route, Routes } from 'react-router';
import { useAutenticacao } from './autenticacao/contexto';
import { Estrutura } from './componentes/Estrutura';
import { PaginaEntrada } from './paginas/PaginaEntrada';
import { PaginaEntidade } from './paginas/PaginaEntidade';
import { PaginaParticipante } from './paginas/PaginaParticipante';
import { PaginaParticipantes } from './paginas/PaginaParticipantes';
import { PaginaPatrocinadores } from './paginas/PaginaPatrocinadores';
import { PaginaPlano } from './paginas/PaginaPlano';
import { PaginaPlanos } from './paginas/PaginaPlanos';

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
      return (
        <Routes>
          <Route element={<Estrutura />}>
            <Route index element={<PaginaEntidade />} />
            <Route path="planos" element={<PaginaPlanos />} />
            <Route path="planos/:id" element={<PaginaPlano />} />
            <Route path="patrocinadores" element={<PaginaPatrocinadores />} />
            <Route path="participantes" element={<PaginaParticipantes />} />
            <Route path="participantes/:id" element={<PaginaParticipante />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Route>
        </Routes>
      );
  }
}
