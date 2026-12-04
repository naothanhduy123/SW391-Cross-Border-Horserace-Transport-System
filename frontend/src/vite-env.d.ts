/// <reference types="vite/client" />
interface ImportMetaEnv {
  readonly VITE_API_BASE_URL?: string;
  readonly VITE_MAP_TILE_URL?: string;
  readonly VITE_MAP_SAT_URL?: string;
  readonly VITE_OSRM_URL?: string;
}
interface ImportMeta {
  readonly env: ImportMetaEnv;
}
