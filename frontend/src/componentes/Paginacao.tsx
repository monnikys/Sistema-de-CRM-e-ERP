import type { Pagina } from '../api/tipos';

interface Propriedades {
  pagina: Pagina<unknown>;
  aoMudar: (numero: number) => void;
}

/** Botões de navegação entre páginas; não aparece quando tudo cabe em uma só. */
export function Paginacao({ pagina, aoMudar }: Propriedades) {
  const ultima = Math.max(0, Math.ceil(pagina.total / pagina.tamanho) - 1);
  if (ultima === 0) {
    return null;
  }
  return (
    <div className="acoes">
      <button
        type="button"
        className="secundario"
        disabled={pagina.numero === 0}
        onClick={() => aoMudar(pagina.numero - 1)}
      >
        Anterior
      </button>
      <span>
        Página {pagina.numero + 1} de {ultima + 1}
      </span>
      <button
        type="button"
        className="secundario"
        disabled={pagina.numero >= ultima}
        onClick={() => aoMudar(pagina.numero + 1)}
      >
        Próxima
      </button>
    </div>
  );
}
