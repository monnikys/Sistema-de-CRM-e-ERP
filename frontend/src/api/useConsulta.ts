import { useCallback, useEffect, useState } from 'react';
import { mensagemDeErro, useApi } from './cliente';

interface Resultado<T> {
  caminho: string;
  dados?: T;
  erro?: string;
}

/** Consulta um endereço da API e guarda o resultado, que pode ser substituído após uma gravação. */
export function useConsulta<T>(caminho: string) {
  const { chamar } = useApi();
  const [resultado, setResultado] = useState<Resultado<T> | null>(null);

  useEffect(() => {
    let ativo = true;
    chamar<T>('GET', caminho)
      .then((dados) => ativo && setResultado({ caminho, dados }))
      .catch((erro: unknown) => ativo && setResultado({ caminho, erro: mensagemDeErro(erro) }));
    return () => {
      ativo = false;
    };
  }, [chamar, caminho]);

  const definirDados = useCallback((dados: T) => setResultado({ caminho, dados }), [caminho]);
  // Ignora o resultado de um endereço anterior enquanto o novo é carregado.
  const atual = resultado?.caminho === caminho ? resultado : null;
  return { dados: atual?.dados, erro: atual?.erro, definirDados };
}
