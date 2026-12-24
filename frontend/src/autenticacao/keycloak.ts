import Keycloak from 'keycloak-js';
import { lerConfiguracaoIdentidade } from './configuracao';

/** Cliente do Keycloak do fundo. */
export const keycloak = new Keycloak(lerConfiguracaoIdentidade());
