import type { DefineComponent } from "vue";

declare module "vue" {
  export interface GlobalComponents {
    FormKit: DefineComponent<Record<string, unknown>>;
  }
}

export {};
