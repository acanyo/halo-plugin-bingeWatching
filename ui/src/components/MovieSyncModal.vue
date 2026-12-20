<script lang="ts" setup>
import { Toast, VButton, VModal, VSpace } from "@halo-dev/components";
import { computed, ref, watch } from "vue";
import { handsomeMovieApi, type ProvideMovieInfo } from "@/api";

interface FormState {
  vodName: string;
  updateCycle: string;
  seen: string;
  selectedMovie: ProvideMovieInfo | null;
}

const props = withDefaults(
  defineProps<{
    visible: boolean;
  }>(),
  {
    visible: false,
  },
);

const emit = defineEmits<{
  (event: "update:visible", value: boolean): void;
  (event: "close"): void;
}>();

const initialFormState: FormState = {
  vodName: "",
  updateCycle: "",
  seen: "",
  selectedMovie: null,
};

const updateCycleOptions = [
  { label: "周一", value: "1" },
  { label: "周二", value: "2" },
  { label: "周三", value: "3" },
  { label: "周四", value: "4" },
  { label: "周五", value: "5" },
  { label: "周六", value: "6" },
  { label: "周日", value: "7" },
];

const formState = ref<FormState>({ ...initialFormState });
const saving = ref<boolean>(false);
const formVisible = ref(false);
const showMovieSelection = ref(false);
const movieList = ref<ProvideMovieInfo[]>([]);
const selectedMovies = ref<Set<string>>(new Set());

const validationMessages = {
  required: (ctx: { name: string }) => `${ctx.name}不能为空`,
  number: () => "请输入正确的数字",
  matches: () => "请输入正确的数字",
} as const;

const onVisibleChange = (visible: boolean) => {
  emit("update:visible", visible);
  if (!visible) {
    emit("close");
  }
};

const handleResetForm = () => {
  formState.value = { ...initialFormState };
  showMovieSelection.value = false;
  movieList.value = [];
  selectedMovies.value.clear();
};

watch(
  () => props.visible,
  (visible) => {
    if (visible) {
      formVisible.value = true;
    } else {
      setTimeout(() => {
        formVisible.value = false;
        handleResetForm();
      }, 200);
    }
  },
);

const isFormValid = computed(() => {
  return !!formState.value.vodName?.trim();
});

const handleSelectMovie = (movie: ProvideMovieInfo) => {
  const movieId = movie.id;
  if (selectedMovies.value.has(movieId)) {
    selectedMovies.value.delete(movieId);
  } else {
    selectedMovies.value.add(movieId);
  }
};

const handleConfirmSelection = async () => {
  if (selectedMovies.value.size === 0) {
    Toast.warning("请至少选择一部影视");
    return;
  }

  saving.value = true;
  try {
    const selectedMovieList = movieList.value
      .filter((movie) => selectedMovies.value.has(movie.id))
      .map((movie) => ({
        metadata: {
          name: "",
          generateName: "handsomemovie-",
        },
        spec: {
          vodName: movie.vodName,
          updateCycle: formState.value.updateCycle,
          seen: formState.value.seen,
          vodPic: movie.vodPic || "",
          vodActor: movie.vodActor || "",
          vodLang: movie.vodLang || "",
          vodYear: movie.vodYear || "",
          vodScore: movie.vodScore || "",
          vodContent: movie.vodContent || "",
          typeName: movie.typeName || "",
          status: "观看中",
        },
        kind: "HandsomeMovie",
        apiVersion: "bingewatching.lik.cc/v1alpha1",
      }));

    await handsomeMovieApi.insertMovie(selectedMovieList);
    Toast.success(`成功同步 ${selectedMovies.value.size} 部影视`);
    showMovieSelection.value = false;
    onVisibleChange(false);
  } catch (error) {
    console.error("批量创建影视记录失败:", error);
    Toast.error("同步失败,请检查网络连接是否正常！");
  } finally {
    saving.value = false;
  }
};

const handleSyncMovie = async () => {
  if (!isFormValid.value) {
    if (!formState.value.vodName?.trim()) {
      Toast.error("影视名称不能为空");
      return;
    }
    Toast.error("请检查表单填写是否正确");
    return;
  }

  try {
    saving.value = true;
    const result = await handsomeMovieApi.searchProvideMovies(
      formState.value.vodName,
    );

    if (result.error) {
      Toast.error(`获取影视信息失败: ${result.message || "未知错误"}`);
      return;
    }

    if (result.total < 1) {
      Toast.warning("未找到匹配的影视信息，请检查名称是否正确");
      return;
    }

    if (result.total === 1) {
      const movieData = [
        {
          metadata: {
            name: "",
            generateName: "handsomemovie-",
          },
          spec: {
            vodName: result.data[0].vodName,
            updateCycle: formState.value.updateCycle,
            seen: formState.value.seen,
            vodPic: result.data[0].vodPic || "",
            vodActor: result.data[0].vodActor || "",
            vodLang: result.data[0].vodLang || "",
            vodYear: result.data[0].vodYear || "",
            vodScore: result.data[0].vodScore || "",
            vodContent: result.data[0].vodContent || "",
            typeName: result.data[0].typeName || "",
            status: "观看中",
          },
          kind: "HandsomeMovie",
          apiVersion: "bingewatching.lik.cc/v1alpha1",
        },
      ];

      try {
        await handsomeMovieApi.insertMovie(movieData);
        Toast.success("同步成功");
        onVisibleChange(false);
      } catch (error) {
        console.error("创建影视记录失败:", error);
        Toast.error("同步失败");
      }
    } else {
      movieList.value = result.data;
      showMovieSelection.value = true;
    }
  } catch (error) {
    console.error("获取影视信息失败:", error);
    Toast.error("同步失败");
  } finally {
    saving.value = false;
  }
};
</script>

<template>
  <VModal
    title="获取影视信息"
    :visible="visible"
    :width="500"
    @update:visible="onVisibleChange"
  >
    <FormKit
      v-if="formVisible"
      id="movie-sync-form"
      name="movie-sync-form"
      type="form"
      :actions="false"
      :config="{ validationVisibility: 'submit' }"
    >
      <div class="bw-sync-form-container">
        <div class="bw-sync-form-content">
          <FormKit
            v-model="formState.vodName"
            type="text"
            name="vodName"
            validation="required"
            :validation-messages="validationMessages"
            label="影视名称"
            placeholder="请输入要同步的影视剧名称，系统将自动搜索并同步相关信息"
            help="输入准确的影视剧名称可以提高搜索成功率 如《不良人7》"
          />

          <FormKit
            v-model="formState.updateCycle"
            type="select"
            name="updateCycle"
            label="更新周期"
            :options="updateCycleOptions"
            placeholder="请选择更新周期"
            help="选择正确的更新周期有助于追踪最新剧集"
          />

          <FormKit
            v-model="formState.seen"
            type="number"
            name="seen"
            label="已看集数"
            validation="number|matches:/^[0-9]+$/"
            :validation-messages="validationMessages"
            placeholder="请输入已观看集数 比如 12"
            help="可以输入具体集数，如'12' 必须是纯数字"
            min="0"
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
          @click="handleSyncMovie"
        >
          确定
        </VButton>
      </VSpace>
    </template>
  </VModal>

  <VModal
    title="请选择影视"
    :visible="showMovieSelection"
    :width="1000"
    @update:visible="(v: boolean) => (showMovieSelection = v)"
  >
    <div class="bw-movie-grid">
      <div
        v-for="movie in movieList"
        :key="movie.id"
        :class="[
          'bw-movie-item',
          { 'bw-movie-item-selected': selectedMovies.has(movie.id) },
        ]"
        @click="handleSelectMovie(movie)"
      >
        <div class="bw-movie-poster">
          <img
            :src="movie.vodPic"
            :alt="movie.vodName"
            loading="lazy"
            referrerpolicy="no-referrer"
          />
        </div>
        <div class="bw-movie-title">{{ movie.vodName }}</div>
      </div>
    </div>

    <template #footer>
      <div class="bw-selection-footer">
        <span v-if="selectedMovies.size > 0" class="bw-selection-count">
          已选择 {{ selectedMovies.size }} 部影视
        </span>
        <span v-else />
        <VSpace>
          <VButton color="default" @click="showMovieSelection = false">
            取消
          </VButton>
          <VButton
            color="primary"
            :loading="saving"
            :disabled="selectedMovies.size === 0"
            @click="handleConfirmSelection"
          >
            确定
          </VButton>
        </VSpace>
      </div>
    </template>
  </VModal>
</template>

<style scoped>
@layer halo-plugins.bingeWatching {
  .bw-sync-form-container {
    padding: 0 0.25rem;
  }

  .bw-sync-form-content {
    display: flex;
    flex-direction: column;
    gap: 1rem;
  }

  .bw-sync-form-content :deep(.formkit-outer) {
    background-color: var(--ui-color-surface-subtle);
    border: 1px solid var(--ui-color-border);
    border-radius: var(--ui-radius, 6px);
    padding: 0.75rem;
  }

  .bw-movie-grid {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(150px, 1fr));
    gap: 1rem;
    padding: 1rem;
    background-color: var(--ui-color-surface-subtle);
    border-radius: var(--ui-radius, 6px);
    max-height: 70vh;
    overflow-y: auto;
  }

  .bw-movie-item {
    display: flex;
    flex-direction: column;
    align-items: center;
    cursor: pointer;
    padding: 0.25rem;
    border-radius: var(--ui-radius, 6px);
    transition: transform 0.2s ease;
  }

  .bw-movie-item:hover {
    transform: translateY(-2px);
  }

  .bw-movie-poster {
    width: 100%;
    max-width: 160px;
    aspect-ratio: 8 / 11;
    border: 2px solid var(--ui-color-border-strong);
    border-radius: var(--ui-radius, 6px);
    overflow: hidden;
    background-color: var(--ui-color-surface);
    transition:
      border-color 0.2s ease,
      box-shadow 0.2s ease;
  }

  .bw-movie-item-selected .bw-movie-poster {
    border-color: var(--ui-color-primary);
    box-shadow: 0 0 0 2px var(--ui-color-primary-soft);
  }

  .bw-movie-poster img {
    width: 100%;
    height: 100%;
    object-fit: cover;
    display: block;
  }

  .bw-movie-title {
    margin-top: 0.5rem;
    font-size: 0.875rem;
    font-weight: 500;
    color: var(--ui-color-foreground);
    text-align: center;
    width: 100%;
    max-width: 160px;
    overflow: hidden;
    text-overflow: ellipsis;
    white-space: nowrap;
  }

  .bw-selection-footer {
    display: flex;
    justify-content: space-between;
    align-items: center;
    width: 100%;
    gap: 1rem;
  }

  .bw-selection-count {
    font-size: 0.875rem;
    color: var(--ui-color-foreground-muted);
  }
}
</style>
