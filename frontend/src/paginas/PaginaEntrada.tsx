import { useAutenticacao } from '../autenticacao/contexto';

export function PaginaEntrada() {
  const { entrar } = useAutenticacao();
  return (
    <main className="cartao">
      <h1>Sistema de CRM e ERP</h1>
      <p>Plataforma de relacionamento e gestão para fundos de pensão.</p>
      <button type="button" onClick={entrar}>
        Entrar
      </button>
    </main>
  );
}
