<script lang="ts" setup>
import {
  Dialog,
  IconAddCircle,
  IconCloseCircle,
  IconRefreshLine,
  Toast,
  VButton,
  VCard,
  VEmpty,
  VFilterDropdown,
  VLoading,
  VPageHeader,
  VPagination,
  VSpace,
} from "@halo-dev/components";
import type { FilterDropdownOption } from "@halo-dev/components";
import { computed, ref, watch } from "vue";
import { useRoute, useRouter } from "vue-router";
import MovieEditingModal from "@/components/MovieEditingModal.vue";
import MovieSyncModal from "@/components/MovieSyncModal.vue";
import MovieQuotesModal from "@/components/MovieQuotesModal.vue";
import { handsomeMovieApi } from "@/api";
import type { HandsomeMovie, HandsomeMovieList } from "@/api/generated";
import IconParkMovie from "~icons/icon-park-outline/movie";
import IconParkEdit from "~icons/icon-park-outline/edit";
import IconParkMessage from "~icons/icon-park-outline/message";
import IconParkHelp from "~icons/icon-park-outline/help";
import IconParkPlus from "~icons/icon-park-outline/plus";
import IconParkMinus from "~icons/icon-park-outline/minus";

defineOptions({
  name: "MovieView",
});

const route = useRoute();
const router = useRouter();

function parsePositiveInt(value: unknown, fallback: number): number {
  const raw = Array.isArray(value) ? value[0] : value;
  const parsed = Number(raw);
  return Number.isInteger(parsed) && parsed > 0 ? parsed : fallback;
}

function parseQueryString(value: unknown): string | undefined {
  const raw = Array.isArray(value) ? value[0] : value;
  return typeof raw === "string" && raw.length > 0 ? raw : undefined;
}

function updateQuery(patch: Record<string, string | undefined>) {
  const nextQuery: Record<string, string | (string | null)[] | null> = {
    ...route.query,
  };
  for (const [key, value] of Object.entries(patch)) {
    if (value === undefined || value === "") {
      delete nextQuery[key];
    } else {
      nextQuery[key] = value;
    }
  }
  router.replace({ query: nextQuery });
}

const page = computed<number>({
  get: () => parsePositiveInt(route.query.page, 1),
  set: (value) => updateQuery({ page: String(value) }),
});

const size = computed<number>({
  get: () => parsePositiveInt(route.query.size, 20),
  set: (value) => updateQuery({ size: String(value) }),
});

const selectedSort = computed<string | undefined>({
  get: () => parseQueryString(route.query.sort),
  set: (value) => updateQuery({ sort: value, page: "1" }),
});

const selectedType = computed<string | undefined>({
  get: () => parseQueryString(route.query.status),
  set: (value) => updateQuery({ status: value, page: "1" }),
});

const keyword = computed<string>({
  get: () => parseQueryString(route.query.keyword) ?? "",
  set: (value) => updateQuery({ keyword: value || undefined, page: "1" }),
});

const selectedMovie = ref<HandsomeMovie | undefined>();
const selectedMovies = ref<string[]>([]);
const checkedAll = ref(false);

const movieStatusOptions: FilterDropdownOption[] = [
  { label: "观看中", value: "观看中" },
  { label: "完结", value: "完结" },
  { label: "弃坑", value: "弃坑" },
];

const sortOptions: FilterDropdownOption[] = [
  { label: "更新集数从大到小", value: "spec.newSeen,desc" },
  { label: "较近创建", value: "metadata.creationTimestamp,desc" },
  { label: "较早创建", value: "metadata.creationTimestamp,asc" },
];

const searchText = ref(keyword.value);
const movies = ref<HandsomeMovieList>();
const total = ref(0);
const isLoading = ref(true);
const isFetching = ref(false);
const editingModal = ref(false);
const syncModal = ref(false);
const quotesModal = ref(false);
let requestSequence = 0;

watch(keyword, (val) => {
  searchText.value = val;
});

function handleClearFilters() {
  updateQuery({
    sort: undefined,
    status: undefined,
    page: "1",
  });
}

const hasFilters = computed(() => {
  return Boolean(selectedSort.value || selectedType.value);
});

async function refetch() {
  const seq = ++requestSequence;
  isFetching.value = true;
  if (!movies.value) {
    isLoading.value = true;
  }
  try {
    const response = await handsomeMovieApi.listHandsomeMovies({
      page: page.value,
      size: size.value,
      sort: selectedSort.value ? [selectedSort.value] : undefined,
      type: selectedType.value,
      keyword: keyword.value || undefined,
    });
    if (seq !== requestSequence) return;
    movies.value = response;
    total.value = response.total ?? 0;
  } catch (error) {
    if (seq !== requestSequence) return;
    console.error("Failed to fetch Movies:", error);
    Toast.error("获取海报墙信息列表失败");
    movies.value = {
      items: [],
      total: 0,
      page: page.value,
      size: size.value,
    };
    total.value = 0;
  } finally {
    if (seq === requestSequence) {
      isLoading.value = false;
      isFetching.value = false;
    }
  }
}

watch(
  [page, size, selectedSort, selectedType, keyword],
  () => {
    selectedMovies.value = [];
    checkedAll.value = false;
    refetch();
  },
  { immediate: true },
);

const handleCheckAllChange = (e: Event) => {
  const { checked } = e.target as HTMLInputElement;
  checkedAll.value = checked;
  if (checkedAll.value) {
    selectedMovies.value =
      movies.value?.items.map((movie) => movie.metadata.name) || [];
  } else {
    selectedMovies.value = [];
  }
};

const handleDeleteInBatch = () => {
  Dialog.warning({
    title: "是否确认删除所选的影视记录？",
    description: "删除之后将无法恢复。",
    confirmType: "danger",
    onConfirm: async () => {
      try {
        const promises = selectedMovies.value.map((movie) =>
          handsomeMovieApi.deleteHandsomeMovie(movie),
        );
        await Promise.all(promises);
        selectedMovies.value = [];
        checkedAll.value = false;
        Toast.success("删除成功");
      } catch (e) {
        console.error(e);
        Toast.error("删除失败");
      } finally {
        refetch();
      }
    },
  });
};

function handleReset() {
  keyword.value = "";
  searchText.value = "";
}

function onKeywordChange() {
  keyword.value = searchText.value.trim();
}

const handleOpenCreateModal = () => {
  selectedMovie.value = undefined;
  editingModal.value = true;
};

const handleEditMovie = (movie: HandsomeMovie) => {
  selectedMovie.value = movie;
  editingModal.value = true;
};

const onEditingModalClose = async () => {
  selectedMovie.value = undefined;
  refetch();
};

const handleOpenSyncModal = () => {
  syncModal.value = true;
};

const onSyncModalClose = async () => {
  refetch();
};

const handleOpenQuotesModal = (movie: HandsomeMovie) => {
  selectedMovie.value = movie;
  quotesModal.value = true;
};

const onQuotesModalClose = async () => {
  selectedMovie.value = undefined;
  refetch();
};

const handleIncreaseSeen = async (movie: HandsomeMovie) => {
  try {
    const currentSeen = Number(movie.spec.seen) || 0;
    const currentNewSeen = Number(movie.spec.newSeen) || 0;
    const newSeen = currentSeen + 1;
    const newNewSeen = currentNewSeen > 0 ? currentNewSeen - 1 : 0;
    await handsomeMovieApi.updateHandsomeMovie(movie.metadata.name, {
      ...movie,
      spec: {
        ...movie.spec,
        seen: newSeen.toString(),
        newSeen: newNewSeen.toString(),
      },
    });
    Toast.success("更新成功");
    refetch();
  } catch (error) {
    console.error("Failed to update movie:", error);
    Toast.error("更新失败");
  }
};

const handleDecreaseSeen = async (movie: HandsomeMovie) => {
  try {
    const currentSeen = Number(movie.spec.seen) || 0;
    const currentNewSeen = Number(movie.spec.newSeen) || 0;
    if (currentSeen <= 0) {
      Toast.warning("已看集数不能小于0");
      return;
    }
    const newSeen = currentSeen - 1;
    const newNewSeen = currentNewSeen + 1;
    await handsomeMovieApi.updateHandsomeMovie(movie.metadata.name, {
      ...movie,
      spec: {
        ...movie.spec,
        seen: newSeen.toString(),
        newSeen: newNewSeen.toString(),
      },
    });
    Toast.success("更新成功");
    refetch();
  } catch (error) {
    console.error("Failed to update movie:", error);
    Toast.error("更新失败");
  }
};
</script>

<template>
  <MovieEditingModal
    v-model:visible="editingModal"
    :movie="selectedMovie"
    @close="onEditingModalClose"
  />
  <MovieSyncModal v-model:visible="syncModal" @close="onSyncModalClose" />
  <MovieQuotesModal
    v-model:visible="quotesModal"
    :movie="selectedMovie"
    @close="onQuotesModalClose"
  />

  <VPageHeader title="影视管理">
    <template #icon>
      <IconParkMovie class="bw-header-icon" />
    </template>
    <template #actions>
      <VSpace v-permission="['plugin:bingewatching:manage']">
        <VButton color="neutral" variant="solid" @click="handleOpenSyncModal">
          <template #icon>
            <IconRefreshLine class="bw-btn-icon" />
          </template>
          同步影视
        </VButton>
        <VButton color="neutral" variant="solid" @click="handleOpenCreateModal">
          <template #icon>
            <IconAddCircle class="bw-btn-icon" />
          </template>
          新建
        </VButton>
      </VSpace>
    </template>
  </VPageHeader>

  <div class="bw-page">
    <VCard flush>
      <template #header>
        <div class="bw-toolbar">
          <div class="bw-toolbar-inner">
            <div
              v-permission="['plugin:bingewatching:manage']"
              class="bw-checkbox-wrap"
            >
              <input
                v-model="checkedAll"
                class="bw-checkbox"
                type="checkbox"
                @change="handleCheckAllChange"
              />
            </div>

            <div class="bw-toolbar-search">
              <div v-if="!selectedMovies.length" class="bw-search-box">
                <FormKit
                  v-model="searchText"
                  placeholder="输入关键词搜索"
                  type="text"
                  @keyup.enter="onKeywordChange"
                >
                  <template v-if="keyword" #suffix>
                    <button
                      type="button"
                      class="bw-search-clear"
                      aria-label="清空搜索"
                      @click="handleReset"
                    >
                      <IconCloseCircle class="bw-icon-sm" />
                    </button>
                  </template>
                </FormKit>
              </div>
              <VSpace v-else v-permission="['plugin:bingewatching:manage']">
                <VButton color="danger" @click="handleDeleteInBatch">
                  删除
                </VButton>
              </VSpace>
            </div>

            <VSpace spacing="md" wrap>
              <VButton
                v-if="hasFilters"
                color="default"
                variant="ghost"
                size="sm"
                @click="handleClearFilters"
              >
                清除筛选
              </VButton>
              <VFilterDropdown
                v-model="selectedType"
                label="状态"
                show-clear-option
                clear-label="全部"
                :options="movieStatusOptions"
              />
              <VFilterDropdown
                v-model="selectedSort"
                label="排序"
                show-clear-option
                clear-label="默认"
                :options="sortOptions"
              />
              <button
                type="button"
                class="bw-refresh-btn"
                aria-label="刷新"
                @click="refetch()"
              >
                <IconRefreshLine
                  v-tooltip="'刷新'"
                  :class="['bw-icon-sm', { 'bw-spin': isFetching }]"
                />
              </button>
            </VSpace>
          </div>
        </div>
      </template>

      <VLoading v-if="isLoading" />

      <Transition v-else-if="!movies?.items.length" appear name="fade">
        <VEmpty title="暂无影视记录" message="暂无影视记录">
          <template #actions>
            <VSpace>
              <VButton @click="refetch()">刷新</VButton>
            </VSpace>
          </template>
        </VEmpty>
      </Transition>

      <Transition v-else appear name="fade">
        <div class="bw-table-wrap">
          <table class="bw-table">
            <thead>
              <tr>
                <th
                  v-permission="['plugin:bingewatching:manage']"
                  scope="col"
                  class="bw-th"
                >
                  <div class="bw-th-content" />
                </th>
                <th scope="col" class="bw-th">
                  <div class="bw-th-content">名称</div>
                </th>
                <th scope="col" class="bw-th">
                  <div class="bw-th-content">海报</div>
                </th>
                <th scope="col" class="bw-th">
                  <div class="bw-th-content">类型</div>
                </th>
                <th scope="col" class="bw-th">
                  <div class="bw-th-content">演员</div>
                </th>
                <th scope="col" class="bw-th">
                  <div class="bw-th-content">评分</div>
                </th>
                <th scope="col" class="bw-th">
                  <div class="bw-th-content">已看集数</div>
                </th>
                <th scope="col" class="bw-th">
                  <div class="bw-th-content bw-th-help">
                    更新集数
                    <IconParkHelp
                      v-tooltip="
                        '基于更新周期自动计算影视已更新但未看的集数,当你手动更新集数时,会自动清零'
                      "
                      class="bw-help-icon"
                    />
                  </div>
                </th>
                <th scope="col" class="bw-th">
                  <div class="bw-th-content">更新周期</div>
                </th>
                <th scope="col" class="bw-th">
                  <div class="bw-th-content">状态</div>
                </th>
                <th
                  v-permission="['plugin:bingewatching:manage']"
                  scope="col"
                  class="bw-th"
                >
                  <div class="bw-th-content" />
                </th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="movie in movies.items"
                :key="movie.metadata.name"
                class="bw-row"
              >
                <td
                  v-permission="['plugin:bingewatching:manage']"
                  class="bw-td"
                >
                  <input
                    v-model="selectedMovies"
                    :value="movie.metadata.name"
                    class="bw-checkbox"
                    name="movie-checkbox"
                    type="checkbox"
                  />
                </td>
                <td class="bw-td bw-td-name">{{ movie.spec.vodName }}</td>
                <td class="bw-td bw-poster-cell">
                  <img
                    v-if="movie.spec.vodPic"
                    :src="movie.spec.vodPic"
                    :alt="movie.spec.vodName"
                    class="bw-poster-img"
                    referrerpolicy="no-referrer"
                  />
                  <span v-else>-</span>
                </td>
                <td class="bw-td bw-td-nowrap">
                  {{ movie.spec.typeName || "暂无类型" }}
                </td>
                <td class="bw-td bw-td-nowrap">
                  {{
                    movie.spec.vodActor && movie.spec.vodActor.length > 10
                      ? movie.spec.vodActor.slice(0, 10) + "..."
                      : movie.spec.vodActor || "暂无演员"
                  }}
                </td>
                <td class="bw-td bw-td-nowrap">
                  {{ movie.spec.vodScore || "暂无评分" }}
                </td>
                <td class="bw-td bw-td-nowrap">
                  {{ movie.spec.seen }}
                </td>
                <td class="bw-td bw-td-nowrap">
                  <span class="bw-new-seen">{{
                    movie.spec.newSeen || "-"
                  }}</span>
                </td>
                <td class="bw-td bw-td-nowrap">
                  {{ movie.spec.updateCycle }}
                </td>
                <td class="bw-td bw-td-nowrap">
                  {{ movie.spec.status || "暂无状态" }}
                </td>
                <td
                  v-permission="['plugin:bingewatching:manage']"
                  class="bw-td bw-td-nowrap"
                >
                  <div class="bw-row-actions">
                    <button
                      v-tooltip="'减少已看集数'"
                      type="button"
                      class="bw-action-btn"
                      aria-label="减少已看集数"
                      @click="handleDecreaseSeen(movie)"
                    >
                      <IconParkMinus class="bw-icon-sm" />
                    </button>
                    <button
                      v-tooltip="'增加已看集数'"
                      type="button"
                      class="bw-action-btn"
                      aria-label="增加已看集数"
                      @click="handleIncreaseSeen(movie)"
                    >
                      <IconParkPlus class="bw-icon-sm" />
                    </button>
                    <button
                      v-tooltip="'经典台词'"
                      type="button"
                      class="bw-action-btn"
                      aria-label="经典台词"
                      @click="handleOpenQuotesModal(movie)"
                    >
                      <IconParkMessage class="bw-icon-sm" />
                    </button>
                    <button
                      v-tooltip="'编辑'"
                      type="button"
                      class="bw-action-btn"
                      aria-label="编辑"
                      @click="handleEditMovie(movie)"
                    >
                      <IconParkEdit class="bw-icon-sm" />
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </Transition>

      <template #footer>
        <div class="bw-footer">
          <VPagination
            v-model:page="page"
            v-model:size="size"
            :total="total"
            :size-options="[20, 30, 50, 100]"
          />
        </div>
      </template>
    </VCard>
  </div>
</template>

<style scoped>
@layer halo-plugins.bingeWatching {
  @keyframes bingeWatching-spin {
    from {
      transform: rotate(0deg);
    }
    to {
      transform: rotate(360deg);
    }
  }

  .bw-header-icon {
    margin-right: 0.5rem;
    align-self: center;
  }

  .bw-btn-icon {
    width: 100%;
    height: 100%;
  }

  .bw-icon-sm {
    width: 1rem;
    height: 1rem;
    display: block;
  }

  .bw-spin {
    animation: bingeWatching-spin 1s linear infinite;
    color: var(--ui-color-foreground);
  }

  .bw-page {
    padding: var(--ui-page-padding-block, 1rem)
      var(--ui-page-padding-inline, 1rem);
  }

  .bw-toolbar {
    width: 100%;
    background-color: var(--ui-color-surface-subtle);
    padding: 0.75rem 1rem;
  }

  .bw-toolbar-inner {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    gap: 0.75rem 1rem;
  }

  .bw-checkbox-wrap {
    display: flex;
    align-items: center;
  }

  .bw-checkbox {
    width: 1rem;
    height: 1rem;
    border-radius: calc(var(--ui-radius, 6px) * 0.5);
    border: 1px solid var(--ui-color-input);
    accent-color: var(--ui-color-primary);
    cursor: pointer;
  }

  .bw-toolbar-search {
    display: flex;
    flex: 1 1 200px;
    align-items: center;
    min-width: 0;
  }

  .bw-search-box {
    width: 100%;
    max-width: 20rem;
  }

  .bw-search-box :deep(.formkit-outer) {
    margin-bottom: 0;
  }

  .bw-search-clear {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    height: 100%;
    padding: 0 0.5rem;
    border: none;
    background: transparent;
    color: var(--ui-color-foreground-muted);
    cursor: pointer;
    transition: color 0.15s ease;
  }

  .bw-search-clear:hover {
    color: var(--ui-color-foreground);
  }

  .bw-refresh-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 0.375rem;
    border: none;
    border-radius: var(--ui-radius, 6px);
    background: transparent;
    color: var(--ui-color-foreground-secondary);
    cursor: pointer;
    transition:
      background-color 0.15s ease,
      color 0.15s ease;
  }

  .bw-refresh-btn:hover {
    background-color: var(--ui-color-surface-muted);
    color: var(--ui-color-foreground);
  }

  .bw-table-wrap {
    position: relative;
    width: 100%;
    overflow-x: auto;
  }

  .bw-table {
    width: 100%;
    border-collapse: collapse;
    font-size: 0.875rem;
    text-align: left;
    color: var(--ui-color-foreground-secondary);
  }

  .bw-table thead {
    font-size: 0.75rem;
    text-transform: uppercase;
    color: var(--ui-color-foreground-secondary);
    background-color: var(--ui-color-surface-subtle);
    border-bottom: 1px solid var(--ui-color-border);
  }

  .bw-th {
    padding: 0.75rem 1rem;
    font-weight: 500;
    word-wrap: break-word;
  }

  .bw-th-content {
    display: inline-flex;
    align-items: center;
    white-space: nowrap;
  }

  .bw-th-help {
    gap: 0.25rem;
  }

  .bw-help-icon {
    width: 1rem;
    height: 1rem;
    flex-shrink: 0;
    color: var(--ui-color-foreground-muted);
    cursor: help;
  }

  .bw-row {
    border-bottom: 1px solid var(--ui-color-border);
    transition: background-color 0.15s ease;
  }

  .bw-row:last-child {
    border-bottom: none;
  }

  .bw-row:hover {
    background-color: var(--ui-color-surface-hover);
  }

  .bw-td {
    padding: 1rem;
    vertical-align: top;
    word-wrap: break-word;
  }

  .bw-td-name {
    color: var(--ui-color-foreground);
    font-weight: 500;
  }

  .bw-td-nowrap {
    text-align: left;
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
  }

  .bw-poster-cell {
    width: 180px;
  }

  .bw-poster-img {
    max-width: 100px;
    max-height: 60px;
    object-fit: cover;
    border-radius: calc(var(--ui-radius, 6px) * 0.67);
    display: block;
  }

  .bw-new-seen {
    color: var(--ui-color-info);
    font-weight: 700;
  }

  .bw-row-actions {
    display: flex;
    align-items: center;
    justify-content: flex-end;
    gap: 0.25rem;
  }

  .bw-action-btn {
    display: inline-flex;
    align-items: center;
    justify-content: center;
    padding: 0.5rem;
    border: none;
    border-radius: 9999px;
    background: transparent;
    color: var(--ui-color-foreground-secondary);
    cursor: pointer;
    transition:
      background-color 0.15s ease,
      color 0.15s ease;
  }

  .bw-action-btn:hover {
    background-color: var(--ui-color-surface-muted);
    color: var(--ui-color-foreground);
  }

  .bw-footer {
    display: flex;
    flex-wrap: wrap;
    align-items: center;
    justify-content: space-between;
    gap: 1rem;
  }
}
</style>
