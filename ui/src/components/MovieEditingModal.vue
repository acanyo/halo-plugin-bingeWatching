<script lang="ts" setup>
import { Toast, VButton, VModal, VSpace } from "@halo-dev/components";
import { computed, ref, watch } from "vue";
import { handsomeMovieApi } from "@/api";
import type { HandsomeMovie } from "@/api/generated";

interface StatusOption {
  label: string;
  value: string;
}

const props = withDefaults(
  defineProps<{
    visible: boolean;
    movie?: HandsomeMovie;
  }>(),
  {
    visible: false,
    movie: undefined,
  },
);

const emit = defineEmits<{
  (event: "update:visible", value: boolean): void;
  (event: "close"): void;
}>();

const createInitialFormState = (): HandsomeMovie => ({
  metadata: {
    name: "",
    generateName: "handsomemovie-",
  },
  spec: {
    vodName: "",
    vodEn: "",
    vodPic: "",
    vodActor: "",
    vodLang: "",
    vodYear: "",
    vodScore: "",
    vodContent: "",
    typeName: "",
    seen: "",
    updateCycle: "",
    status: "",
  },
  kind: "HandsomeMovie",
  apiVersion: "bingewatching.lik.cc/v1alpha1",
});

const cloneMovie = (movie: HandsomeMovie): HandsomeMovie =>
  JSON.parse(JSON.stringify(movie)) as HandsomeMovie;

const formState = ref<HandsomeMovie>(createInitialFormState());
const saving = ref<boolean>(false);
const formVisible = ref(false);
const movieStatus = ref<StatusOption[]>([
  { label: "观看中", value: "观看中" },
  { label: "完结", value: "完结" },
  { label: "弃坑", value: "弃坑" },
]);

const validationMessages = {
  required: (ctx: { name: string }) => `${ctx.name}不能为空`,
} as const;

const isUpdateMode = computed(() => {
  return !!formState.value.metadata.creationTimestamp;
});

const modalTitle = computed(() => {
  return isUpdateMode.value ? "编辑影视" : "新建影视";
});

const onVisibleChange = (visible: boolean) => {
  emit("update:visible", visible);
  if (!visible) {
    emit("close");
  }
};

const handleResetForm = () => {
  formState.value = createInitialFormState();
};

watch(
  () => props.visible,
  (visible) => {
    if (visible) {
      formState.value = props.movie
        ? cloneMovie(props.movie)
        : createInitialFormState();
      formVisible.value = true;
    } else {
      setTimeout(() => {
        formVisible.value = false;
        handleResetForm();
      }, 200);
    }
  },
);

watch(
  () => props.movie,
  (movie) => {
    if (movie) {
      formState.value = cloneMovie(movie);
    }
  },
  {
    immediate: true,
  },
);

const isFormValid = computed(() => {
  if (!formState.value.spec.vodName?.trim()) return false;
  if (!formState.value.spec.vodPic?.trim()) return false;
  return true;
});

const handleSaveMovie = async () => {
  try {
    if (!isFormValid.value) {
      if (!formState.value.spec.vodName?.trim()) {
        Toast.error("影视名称不能为空");
        return;
      }
      if (!formState.value.spec.vodPic?.trim()) {
        Toast.error("影视图片不能为空");
        return;
      }
      Toast.error("请检查表单填写是否正确");
      return;
    }

    saving.value = true;

    // 检查已看集数是否变更
    if (props.movie && formState.value.spec.seen !== props.movie.spec.seen) {
      formState.value.spec.newSeen = "0";
    }

    if (isUpdateMode.value) {
      await handsomeMovieApi.updateHandsomeMovie(
        formState.value.metadata.name,
        formState.value,
      );
    } else {
      await handsomeMovieApi.createHandsomeMovie(formState.value);
    }

    Toast.success("保存成功");
    onVisibleChange(false);
  } catch (e) {
    console.error(e);
    Toast.error("保存失败");
  } finally {
    saving.value = false;
  }
};
</script>

<template>
  <VModal
    :title="modalTitle"
    :visible="visible"
    :width="650"
    @update:visible="onVisibleChange"
  >
    <template #actions>
      <slot name="append-actions" />
    </template>

    <FormKit
      v-if="formVisible"
      id="movie-form"
      name="movie-form"
      type="form"
      :actions="false"
      :config="{ validationVisibility: 'submit' }"
      @submit="handleSaveMovie"
    >
      <div class="bw-edit-grid">
        <div class="bw-edit-sidebar">
          <div class="bw-edit-section-sticky">
            <span class="bw-edit-section-title">基本信息</span>
          </div>
        </div>
        <div class="bw-edit-fields">
          <FormKit
            v-model="formState.spec.vodName"
            type="text"
            name="vodName"
            validation="required"
            :validation-messages="validationMessages"
            label="影视名称"
          />
          <FormKit
            v-model="formState.spec.vodEn"
            type="text"
            name="vodEn"
            label="英文名称"
          />
          <FormKit
            v-model="formState.spec.vodPic"
            type="attachment"
            name="vodPic"
            label="影视图片"
            validation="required"
            :validation-messages="validationMessages"
          />
          <FormKit
            v-model="formState.spec.vodActor"
            type="text"
            name="vodActor"
            label="影视演员"
          />
          <FormKit
            v-model="formState.spec.vodLang"
            type="text"
            name="vodLang"
            label="地区语言"
          />
          <FormKit
            v-model="formState.spec.vodYear"
            type="text"
            name="vodYear"
            label="影视年份"
          />
          <FormKit
            v-model="formState.spec.vodScore"
            type="text"
            name="vodScore"
            label="影视评分"
          />
          <FormKit
            v-model="formState.spec.vodContent"
            type="textarea"
            name="vodContent"
            label="影视描述"
            :rows="3"
          />
          <FormKit
            v-model="formState.spec.typeName"
            type="text"
            name="typeName"
            label="影视类型"
          />
          <FormKit
            v-model="formState.spec.seen"
            type="text"
            name="seen"
            label="已看集数"
          />
          <FormKit
            v-model="formState.spec.updateCycle"
            type="text"
            name="updateCycle"
            label="更新周期/周"
          />
          <FormKit
            v-model="formState.spec.status"
            :options="movieStatus"
            label="追剧状态"
            name="status"
            type="select"
          />
        </div>
      </div>
    </FormKit>

    <template #footer>
      <VSpace>
        <VButton color="default" @click="onVisibleChange(false)">
          取消
        </VButton>
        <VButton
          :loading="saving"
          color="primary"
          :disabled="!isFormValid"
          @click="handleSaveMovie"
        >
          确定
        </VButton>
      </VSpace>
    </template>
  </VModal>
</template>

<style scoped>
@layer halo-plugins.bingeWatching {
  .bw-edit-grid {
    display: grid;
    grid-template-columns: 1fr;
    gap: 1.5rem;
  }

  @media (min-width: 768px) {
    .bw-edit-grid {
      grid-template-columns: repeat(4, minmax(0, 1fr));
    }

    .bw-edit-sidebar {
      grid-column: span 1 / span 1;
    }

    .bw-edit-fields {
      grid-column: span 3 / span 3;
    }
  }

  .bw-edit-section-sticky {
    position: sticky;
    top: 0;
  }

  .bw-edit-section-title {
    font-size: 1rem;
    font-weight: 500;
    color: var(--ui-color-foreground);
  }

  .bw-edit-fields {
    display: flex;
    flex-direction: column;
    gap: 0.75rem;
    padding-bottom: 1rem;
    line-height: 1.3;
  }
}
</style>
