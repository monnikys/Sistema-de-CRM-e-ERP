/** Número em destaque, usado dentro de uma lista com a classe "indicadores". */
export function Indicador({ nome, valor, alerta = false }: { nome: string; valor: number | string; alerta?: boolean }) {
  return (
    <div>
      <dt>{nome}</dt>
      <dd className={alerta ? 'erro' : undefined}>{valor}</dd>
    </div>
  );
}
