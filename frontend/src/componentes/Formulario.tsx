import { useId, useState, type FormEvent } from 'react';
import { ErroApi, mensagemDeErro } from '../api/cliente';

export type Valores = Record<string, string>;

export interface Campo {
  nome: string;
  rotulo: string;
  tipo?: 'text' | 'number' | 'date' | 'month' | 'email' | 'tel' | 'textarea';
  /** Quando informado, o campo é uma lista de seleção: código e nome exibido. */
  opcoes?: Record<string, string>;
  /** Texto da opção vazia de uma lista de seleção. */
  textoVazio?: string;
  opcional?: boolean;
  bloqueado?: boolean;
  dica?: string;
  visivel?: (valores: Valores) => boolean;
}

interface Propriedades {
  titulo: string;
  rotuloEnvio?: string;
  campos: Campo[];
  inicial?: Valores;
  /** Recebe os valores preenchidos; campos opcionais vazios ou não exibidos chegam como nulos. */
  aoEnviar: (valores: Record<string, string | null>) => Promise<void>;
  aoCancelar: () => void;
}

export function Formulario({ titulo, rotuloEnvio = 'Salvar', campos, inicial = {}, aoEnviar, aoCancelar }: Propriedades) {
  const prefixo = useId();
  const [valores, setValores] = useState<Valores>(() =>
    Object.fromEntries(campos.map((campo) => [campo.nome, inicial[campo.nome] ?? ''])),
  );
  const [erros, setErros] = useState<Record<string, string>>({});
  const [mensagem, setMensagem] = useState<string | null>(null);
  const [enviando, setEnviando] = useState(false);

  const visiveis = campos.filter((campo) => campo.visivel?.(valores) ?? true);

  async function enviar(evento: FormEvent) {
    evento.preventDefault();
    setEnviando(true);
    setErros({});
    setMensagem(null);
    try {
      const nomesVisiveis = new Set(visiveis.map((campo) => campo.nome));
      await aoEnviar(
        Object.fromEntries(
          campos.map(({ nome }) => [nome, (nomesVisiveis.has(nome) && valores[nome].trim()) || null]),
        ),
      );
    } catch (erro) {
      setErros(erro instanceof ErroApi ? erro.campos : {});
      setMensagem(mensagemDeErro(erro));
      setEnviando(false);
    }
  }

  return (
    <form className="formulario" onSubmit={enviar} aria-label={titulo}>
      <h2>{titulo}</h2>
      {mensagem && (
        <p className="erro" role="alert">
          {mensagem}
        </p>
      )}
      <div className="campos">
        {visiveis.map((campo) => {
          const id = `${prefixo}-${campo.nome}`;
          const auxilio = erros[campo.nome] ?? campo.dica;
          const propriedades = {
            id,
            value: valores[campo.nome],
            required: !campo.opcional,
            disabled: campo.bloqueado,
            'aria-invalid': campo.nome in erros,
            'aria-describedby': auxilio ? `${id}-auxilio` : undefined,
            onChange: (evento: { target: { value: string } }) => {
              const { value } = evento.target;
              setValores((atuais) => ({ ...atuais, [campo.nome]: value }));
            },
          };
          return (
            <div key={campo.nome} className="campo">
              <label htmlFor={id}>
                {campo.rotulo}
                {campo.opcional && ' (opcional)'}
              </label>
              {campo.opcoes ? (
                <select {...propriedades}>
                  <option value="">{campo.textoVazio ?? 'Selecione'}</option>
                  {Object.entries(campo.opcoes).map(([codigo, nome]) => (
                    <option key={codigo} value={codigo}>
                      {nome}
                    </option>
                  ))}
                </select>
              ) : campo.tipo === 'textarea' ? (
                <textarea rows={4} {...propriedades} />
              ) : (
                <input type={campo.tipo ?? 'text'} step={campo.tipo === 'number' ? 'any' : undefined} autoComplete="off" {...propriedades} />
              )}
              {auxilio && (
                <small id={`${id}-auxilio`} className={campo.nome in erros ? 'erro' : undefined}>
                  {auxilio}
                </small>
              )}
            </div>
          );
        })}
      </div>
      <div className="acoes">
        <button type="submit" disabled={enviando}>
          {enviando ? 'Aguarde...' : rotuloEnvio}
        </button>
        <button type="button" className="secundario" onClick={aoCancelar}>
          Cancelar
        </button>
      </div>
    </form>
  );
}
