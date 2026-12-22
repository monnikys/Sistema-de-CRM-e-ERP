import { StrictMode } from 'react';
import { createRoot } from 'react-dom/client';
import { BrowserRouter } from 'react-router';
import { Aplicacao } from './Aplicacao';
import { ProvedorAutenticacao } from './autenticacao/ProvedorAutenticacao';
import './estilos.css';

createRoot(document.getElementById('raiz')!).render(
  <StrictMode>
    <BrowserRouter>
      <ProvedorAutenticacao>
        <Aplicacao />
      </ProvedorAutenticacao>
    </BrowserRouter>
  </StrictMode>,
);
