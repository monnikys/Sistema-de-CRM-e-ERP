/** Mostra o erro da consulta ou o aviso de carregamento enquanto os dados não chegam. */
export function Aguarde({ erro }: { erro?: string }) {
  return erro ? (
    <p className="erro" role="alert">
      {erro}
    </p>
  ) : (
    <p>Carregando...</p>
  );
}
