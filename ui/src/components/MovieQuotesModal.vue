<script lang="ts" setup>
import {
  IconClose,
  Toast,
  VButton,
  VModal,
  VSpace,
} from "@halo-dev/components";
import { ref, watch } from "vue";
import { handsomeMovieApi } from "@/api";
import type { HandsomeMovie } from "@/api/generated";

const props = defineProps<{
  visible: boolean;
  movie?: HandsomeMovie;
}>();

const emit = defineEmits<{
  (e: "update:visible", visible: boolean): void;
  (e: "close"): void;
}>();

const classicLines = ref<string[]>([]);
const loading = ref(false);

watch(
  () => [props.visible, props.movie] as const,
  ([visible, movie]) => {
    if (visible && movie) {
      classicLines.value = [...(movie.spec.classicLines || [])];
    }
  },
  { immediate: true },
);

const onVisibleChange = (visible: boolean) => {
  emit("update:visible", visible);
  if (!visible) {
    emit("close");
  }
};

const handleAddLine = () => {
  if (classicLines.value.length < 10) {
    classicLines.value.push("");
  }
};

const handleRemoveLine = (index: number) => {
  classicLines.value.splice(index, 1);
};

const handleSave = async () => {
  if (!props.movie) return;

  try {
    loading.value = true;
    const updatedMovie: HandsomeMovie = {
      ...props.movie,
      spec: {
        ...props.movie.spec,
        classicLines: classicLines.value.filter((line) => line.trim() !== ""),
      },
    };
    await handsomeMovieApi.updateHandsomeMovie(
      updatedMovie.metadata.name,
      updatedMovie,
    );
    Toast.success("保存成功");
    onVisibleChange(false);
  } catch (error) {
    console.error("保存经典台词失败:", error);
    Toast.error("保存失败");
  } finally {
    loading.value = false;
  }
};
</script>

<template>
  <VModal
    :visible="visible"
    title="经典台词"
    :width="600"
    @update:visible="onVisibleChange"
  >
    <div class="bw-quotes-body">
      <FormKit type="form" :actions="false" @submit="handleSave">
        <div class="bw-quotes-section">
          <div class="bw-quotes-header">
            <label class="bw-quotes-label">经典台词</label>
            <VButton
              color="neutral"
              variant="solid"
              size="sm"
              :disabled="classicLines.length >= 10"
              @click="handleAddLine"
            >
              添加台词
            </VButton>
          </div>
          <div class="bw-quotes-list">
            <div
              v-for="(_, index) in classicLines"
              :key="index"
              class="bw-quotes-row"
            >
              <div class="bw-quotes-input">
                <FormKit
                  v-model="classicLines[index]"
                  type="text"
                  :name="`classicLines.${index}`"
                  :label="`台词 ${index + 1}`"
                  validation="required"
                  validation-label="台词内容"
                />
              </div>
              <button
                type="button"
                class="bw-quotes-remove"
                aria-label="删除台词"
                @click="handleRemoveLine(index)"
              >
                <IconClose class="bw-quotes-remove-icon" />
              </button>
            </div>
          </div>
          <p class="bw-quotes-hint">最多添加10条经典台词</p>
        </div>
      </FormKit>
    </div>

    <template #footer>
      <VSpace>
        <VButton color="default" @click="onVisibleChange(false)">
          取消
        </VButton>
        <VButton color="primary" :loading="loading" @click="handleSave">
          保存
        </VButton>
      </VSpace>
    </template>
  </VModal>
</template>

<style scoped>
@layer halo-plugins.bingeWatching {
  .bw-quotes-body {
    padding: 0.25rem 0;
  }

  .bw-quotes-section {
    display: flex;
    flex-direction: column;
    gap: 1rem;
  }

  .bw-quotes-header {
    display: flex;
    align-items: center;
    justify-content: space-between;
  }

  .bw-quotes-label {
    font-size: 0.875rem;
    font-weight: 500;
    color: var(--ui-color-foreground);
  }

  .bw-quotes-list {
    display: flex;
    flex-direction: column;
    gap: 0.5rem;
  }

  .bw-quotes-row {
    display: flex;
    align-items: center;
    gap: 0.5rem;
  }

  .bw-quotes-input {
    flex: 1;
    min-width: 0;
  }

  .bw-quotes-remove {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 0.375rem;
    border: none;
    border-radius: var(--ui-radius, 6px);
    background: transparent;
    color: var(--ui-color-foreground-muted);
    cursor: pointer;
    transition:
      background-color 0.15s ease,
      color 0.15s ease;
  }

  .bw-quotes-remove:hover {
    background-color: var(--ui-color-surface-subtle);
    color: var(--ui-color-danger);
  }

  .bw-quotes-remove-icon {
    width: 1rem;
    height: 1rem;
  }

  .bw-quotes-hint {
    margin: 0;
    font-size: 0.8125rem;
    color: var(--ui-color-foreground-muted);
  }
}
</style>
