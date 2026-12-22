/// <reference types="vite/client" />

interface ImportMetaEnv {
  readonly VITE_IDENTIDADE_URL?: string;
  readonly VITE_IDENTIDADE_REALM?: string;
  readonly VITE_IDENTIDADE_CLIENTE?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
