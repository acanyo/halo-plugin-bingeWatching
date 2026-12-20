<script setup lang="ts">
import { computed, ref } from "vue";
import { VDropdown, VDropdownItem } from "@halo-dev/components";
import IconFilterLine from "~icons/ri/filter-line";

interface FilterItem {
  label: string;
  value?: string;
}

const props = defineProps<{
  modelValue?: string;
  label: string;
  items: FilterItem[];
}>();

const emit = defineEmits<{
  (e: "update:modelValue", value?: string): void;
}>();

const shown = ref(false);

const selectedItem = computed(() => {
  return (
    props.items.find((item) => item.value === props.modelValue) ||
    props.items[0]
  );
});

const handleSelect = (item: FilterItem) => {
  emit("update:modelValue", item.value);
  shown.value = false;
};
</script>

<template>
  <VDropdown v-model:shown="shown">
    <button type="button" class="bw-filter-trigger">
      <IconFilterLine class="bw-filter-icon" />
      <span>{{ label }}:</span>
      <span class="bw-filter-value">{{ selectedItem?.label }}</span>
    </button>
    <template #popper>
      <VDropdownItem
        v-for="item in items"
        :key="item.label"
        checkable
        :selected="item.value === modelValue"
        @click="handleSelect(item)"
      >
        {{ item.label }}
      </VDropdownItem>
    </template>
  </VDropdown>
</template>

<style scoped>
@layer halo-plugins.bingeWatching {
  .bw-filter-trigger {
    display: inline-flex;
    align-items: center;
    gap: 0.25rem;
    padding: 0.375rem 0.75rem;
    border: 1px solid var(--ui-color-border);
    border-radius: var(--ui-radius, 6px);
    background-color: var(--ui-color-surface);
    color: var(--ui-color-foreground-secondary);
    font-size: 0.875rem;
    line-height: 1.25rem;
    cursor: pointer;
    transition:
      background-color 0.15s ease,
      border-color 0.15s ease,
      color 0.15s ease;
  }

  .bw-filter-trigger:hover {
    background-color: var(--ui-color-surface-subtle);
    border-color: var(--ui-color-border-strong);
    color: var(--ui-color-foreground);
  }

  .bw-filter-icon {
    width: 1rem;
    height: 1rem;
    flex-shrink: 0;
  }

  .bw-filter-value {
    font-weight: 500;
    color: var(--ui-color-foreground);
  }
}
</style>
