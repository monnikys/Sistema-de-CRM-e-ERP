import { Navigate, Route, Routes } from 'react-router';
import { useAutenticacao } from './autenticacao/contexto';
import { Estrutura } from './componentes/Estrutura';
import { PaginaAcessos } from './paginas/PaginaAcessos';
import { PaginaAdesao } from './paginas/PaginaAdesao';
import { PaginaAgenda } from './paginas/PaginaAgenda';
import { PaginaAssuntos } from './paginas/PaginaAssuntos';
import { PaginaAtendimento } from './paginas/PaginaAtendimento';
import { PaginaAtendimentos } from './paginas/PaginaAtendimentos';
import { PaginaAuditoria } from './paginas/PaginaAuditoria';
import { PaginaCarga } from './paginas/PaginaCarga';
import { PaginaCargas } from './paginas/PaginaCargas';
import { PaginaCobranca } from './paginas/PaginaCobranca';
import { PaginaCobrancas } from './paginas/PaginaCobrancas';
import { PaginaEntrada } from './paginas/PaginaEntrada';
import { PaginaEntidade } from './paginas/PaginaEntidade';
import { PaginaGeracaoCobrancas } from './paginas/PaginaGeracaoCobrancas';
import { PaginaInadimplencia } from './paginas/PaginaInadimplencia';
import { PaginaNovaCobranca } from './paginas/PaginaNovaCobranca';
import { PaginaNovoAtendimento } from './paginas/PaginaNovoAtendimento';
import { PaginaOportunidade } from './paginas/PaginaOportunidade';
import { PaginaParticipante } from './paginas/PaginaParticipante';
import { PaginaParticipantes } from './paginas/PaginaParticipantes';
import { PaginaPatrocinadores } from './paginas/PaginaPatrocinadores';
import { PaginaPlano } from './paginas/PaginaPlano';
import { PaginaPlanos } from './paginas/PaginaPlanos';
import { PaginaPrivacidade } from './paginas/PaginaPrivacidade';
import { PaginaRegrasCobranca } from './paginas/PaginaRegrasCobranca';
import { PaginaRelatorioTitular } from './paginas/PaginaRelatorioTitular';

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
            <Route path="adesao" element={<PaginaAdesao />} />
            <Route path="adesao/agenda" element={<PaginaAgenda />} />
            <Route path="adesao/:id" element={<PaginaOportunidade />} />
            <Route path="atendimento" element={<PaginaAtendimentos />} />
            <Route path="atendimento/novo" element={<PaginaNovoAtendimento />} />
            <Route path="atendimento/assuntos" element={<PaginaAssuntos />} />
            <Route path="atendimento/:id" element={<PaginaAtendimento />} />
            <Route path="cobranca" element={<PaginaCobrancas />} />
            <Route path="cobranca/nova" element={<PaginaNovaCobranca />} />
            <Route path="cobranca/geracao" element={<PaginaGeracaoCobrancas />} />
            <Route path="cobranca/inadimplencia" element={<PaginaInadimplencia />} />
            <Route path="cobranca/regras" element={<PaginaRegrasCobranca />} />
            <Route path="cobranca/:id" element={<PaginaCobranca />} />
            <Route path="participantes" element={<PaginaParticipantes />} />
            <Route path="participantes/:id" element={<PaginaParticipante />} />
            <Route path="participantes/:id/relatorio" element={<PaginaRelatorioTitular />} />
            <Route path="cargas" element={<PaginaCargas />} />
            <Route path="cargas/:id" element={<PaginaCarga />} />
            <Route path="privacidade" element={<PaginaPrivacidade />} />
            <Route path="auditoria" element={<PaginaAuditoria />} />
            <Route path="acessos" element={<PaginaAcessos />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Route>
        </Routes>
      );
  }
}
