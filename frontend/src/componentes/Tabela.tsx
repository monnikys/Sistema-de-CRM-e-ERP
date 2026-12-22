import type { ReactNode } from 'react';

interface Propriedades {
  colunas: string[];
  linhas: { id: string; celulas: ReactNode[] }[];
  vazio: string;
}

export function Tabela({ colunas, linhas, vazio }: Propriedades) {
  if (linhas.length === 0) {
    return <p className="vazio">{vazio}</p>;
  }
  return (
    <div className="rolagem">
      <table>
        <thead>
          <tr>
            {colunas.map((coluna, posicao) => (
              <th key={posicao} scope="col">
                {coluna}
              </th>
            ))}
          </tr>
        </thead>
        <tbody>
          {linhas.map(({ id, celulas }) => (
            <tr key={id}>
              {celulas.map((celula, posicao) => (
                <td key={posicao}>{celula}</td>
              ))}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}
