import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { Aplicacao } from './Aplicacao';
import { ProvedorAutenticacao } from './autenticacao/ProvedorAutenticacao';
import './estilos.css';

createRoot(document.getElementById('raiz')!).render(
  <StrictMode>
    <ProvedorAutenticacao>
      <Aplicacao />
    </ProvedorAutenticacao>
  </StrictMode>,
);
