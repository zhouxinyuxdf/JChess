<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { useLibraryStore } from '@/stores/library'
import { useGameStore } from '@/stores/game'
import { gameApi } from '@/api/game'
import { ElMessage, ElMessageBox } from 'element-plus'
import type { Game } from '@/types'
import { parseDhtmlXQ } from '@/utils/dhtmlxqParser'

const router = useRouter()
const route = useRoute()
const libraryStore = useLibraryStore()
const gameStore = useGameStore()

/** When true, user came from 记谱 empty state; selecting a game should open in study mode */
const openInStudyMode = computed(() => route.query.openIn === 'study')

const searchKeyword = ref('')

const importDialogVisible = ref(false)
const importPasteText = ref('')
const importError = ref('')
const importLoading = ref(false)
const importSuccessGame = ref<Game | null>(null)
const importFileInputRef = ref<HTMLInputElement | null>(null)

function openImportDialog() {
  importDialogVisible.value = true
  importPasteText.value = ''
  importError.value = ''
  importSuccessGame.value = null
}

function onImportFileChange(e: Event) {
  const input = e.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = () => {
    importPasteText.value = String(reader.result ?? '')
    importError.value = ''
  }
  reader.readAsText(file, 'UTF-8')
  input.value = ''
}

async function submitImport() {
  const raw = importPasteText.value.trim()
  if (!raw) {
    importError.value = '请粘贴东萍棋谱内容或选择文件'
    return
  }
  const result = parseDhtmlXQ(raw)
  if (!result.success) {
    importError.value = result.error
    return
  }
  importError.value = ''
  importLoading.value = true
  try {
    const game = await gameApi.createGame({
      title: result.data.info.title,
      redPlayer: result.data.info.redPlayer,
      blackPlayer: result.data.info.blackPlayer,
      event: result.data.info.event,
      gameDate: result.data.info.date || undefined,
      result: result.data.info.result,
      gameData: JSON.stringify(result.data)
    })
    await libraryStore.loadGames()
    ElMessage.success('棋谱已导入')
    importSuccessGame.value = game
  } catch (err: any) {
    importError.value = err?.message || '导入失败'
  } finally {
    importLoading.value = false
  }
}

function closeImportDialog() {
  importDialogVisible.value = false
  importPasteText.value = ''
  importError.value = ''
  importSuccessGame.value = null
}

function importThenOpen() {
  const game = importSuccessGame.value
  if (game) handleOpenGame(game)
  closeImportDialog()
}

function importThenStudy() {
  const game = importSuccessGame.value
  if (game) handleStudyGame(game)
  closeImportDialog()
}

async function handleSearch() {
  libraryStore.setFilters(searchKeyword.value)
}

function clearSearch() {
  searchKeyword.value = ''
  libraryStore.clearFilters()
}

async function handleOpenGame(game: Game) {
  try {
    const fullGame = await gameApi.getGame(game.id)
    const gameData = JSON.parse(fullGame.gameData ?? '{}') as import('@/types').GameData
    gameStore.loadGame(gameData, game.id)
    router.push('/')
  } catch (error: any) {
    ElMessage.error(error.message || '打开棋谱失败')
  }
}

async function handleStudyGame(game: Game) {
  try {
    const fullGame = await gameApi.getGame(game.id)
    const gameData = JSON.parse(fullGame.gameData ?? '{}') as import('@/types').GameData
    gameStore.loadGame(gameData, game.id)
    router.push({ name: 'study', query: { gameId: String(game.id) } })
  } catch (error: any) {
    ElMessage.error(error.message || '打开棋谱失败')
  }
}

/** Card click / primary action: open in 记谱 when user came from study empty state, else 打谱 */
async function handleSelectGame(game: Game) {
  if (openInStudyMode.value) {
    await handleStudyGame(game)
  } else {
    await handleOpenGame(game)
  }
}

function handleDeleteGame(game: Game) {
  ElMessageBox.confirm(`确定要删除棋谱"${game.title}"吗？`, '删除确认', {
    type: 'warning',
    confirmButtonText: '删除',
    cancelButtonText: '取消'
  }).then(async () => {
    await libraryStore.deleteGame(game.id)
    ElMessage.success('棋谱已删除')
  }).catch(() => {})
}

function getResultText(result?: string): string {
  switch (result) {
    case 'red_win': return '红胜'
    case 'black_win': return '黑胜'
    case 'draw': return '和棋'
    default: return ''
  }
}

function getResultClass(result?: string): string {
  switch (result) {
    case 'red_win': return 'result-red'
    case 'black_win': return 'result-black'
    case 'draw': return 'result-draw'
    default: return ''
  }
}

function formatDate(dateStr: string): string {
  if (!dateStr) return ''
  return new Date(dateStr).toLocaleDateString('zh-CN')
}

onMounted(() => {
  libraryStore.loadGames()
})
</script>

<template>
  <div class="library-page">
    <div class="page-header">
      <div class="page-title-row">
        <h1 class="page-title">我的棋谱</h1>
        <p v-if="openInStudyMode" class="page-hint">选择棋谱后将进入记谱模式</p>
      </div>
      <div class="search-bar">
        <el-input
          v-model="searchKeyword"
          placeholder="搜索棋谱..."
          clearable
          @keyup.enter="handleSearch"
          @clear="clearSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" @click="handleSearch">搜索</el-button>
        <el-button @click="openImportDialog">
          <el-icon><Upload /></el-icon>
          导入
        </el-button>
      </div>
    </div>

    <el-dialog
      v-model="importDialogVisible"
      title="导入东萍棋谱"
      width="520px"
      :close-on-click-modal="false"
      @closed="closeImportDialog"
    >
      <div v-if="!importSuccessGame" class="import-form">
        <p class="import-hint">粘贴 DhtmlXQ 格式棋谱内容，或选择本地文件后导入到谱库。</p>
        <el-input
          v-model="importPasteText"
          type="textarea"
          :rows="10"
          placeholder="将 [DhtmlXQ]...[/DhtmlXQ] 格式内容粘贴于此"
          @input="importError = ''"
        />
        <div class="import-file-row">
          <input
            ref="importFileInputRef"
            type="file"
            accept=".txt,text/plain"
            style="display: none"
            @change="onImportFileChange"
          >
          <el-button @click="importFileInputRef?.click()">选择文件</el-button>
        </div>
        <p v-if="importError" class="import-error">{{ importError }}</p>
      </div>
      <div v-else class="import-success">
        <p>导入成功，是否打开该棋谱？</p>
        <div class="import-success-actions">
          <el-button type="primary" @click="importThenOpen">打开</el-button>
          <el-button type="primary" @click="importThenStudy">记谱</el-button>
          <el-button @click="closeImportDialog">留在谱库</el-button>
        </div>
      </div>
      <template #footer>
        <span v-if="!importSuccessGame">
          <el-button @click="closeImportDialog">取消</el-button>
          <el-button type="primary" :loading="importLoading" @click="submitImport">导入</el-button>
        </span>
      </template>
    </el-dialog>
    
    <div class="library-content">
      <div v-loading="libraryStore.loading" class="games-grid">
      <div 
        v-for="game in libraryStore.games"
        :key="game.id"
        class="game-card"
      >
        <div class="card-header">
          <h3 class="game-title">{{ game.title }}</h3>
          <el-dropdown trigger="click">
            <el-button text circle>
              <el-icon><MoreFilled /></el-icon>
            </el-button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item @click="handleOpenGame(game)">
                  <el-icon><View /></el-icon>
                  打开
                </el-dropdown-item>
                <el-dropdown-item @click="handleStudyGame(game)">
                  <el-icon><Reading /></el-icon>
                  记谱
                </el-dropdown-item>
                <el-dropdown-item divided @click="handleDeleteGame(game)">
                  <el-icon><Delete /></el-icon>
                  删除
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
        
        <div class="card-body" @click="handleSelectGame(game)">
          <div class="players">
            <span class="red-player">{{ game.redPlayer || '红方' }}</span>
            <span class="vs">VS</span>
            <span class="black-player">{{ game.blackPlayer || '黑方' }}</span>
          </div>
          
          <div v-if="game.result" class="result" :class="getResultClass(game.result)">
            {{ getResultText(game.result) }}
          </div>
          
          <div v-if="game.event" class="event">
            <el-icon><Trophy /></el-icon>
            {{ game.event }}
          </div>
        </div>
        
        <div class="card-footer">
          <span class="date">{{ formatDate(game.createdAt) }}</span>
        </div>
      </div>
      
      <div v-if="libraryStore.games.length === 0 && !libraryStore.loading" class="empty-state">
        <el-empty description="暂无棋谱">
          <el-button type="primary" @click="router.push('/')">
            <el-icon><Plus /></el-icon>
            新建棋谱
          </el-button>
        </el-empty>
      </div>
      </div>
      
      <div v-if="libraryStore.pagination.totalPages > 1" class="pagination">
      <el-pagination
        v-model:current-page="libraryStore.pagination.page"
        :page-size="libraryStore.pagination.limit"
        :total="libraryStore.pagination.total"
        layout="prev, pager, next"
        @current-change="libraryStore.loadGames"
      />
      </div>
    </div>
  </div>
</template>

<style lang="scss" scoped>
.library-page {
  max-width: 1200px;
  margin: 0 auto;
  width: 100%;
  flex: 1;
  min-height: 0;
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.library-content {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding-bottom: 16px;
}

.page-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 24px;
}

.page-title-row {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.page-title {
  font-size: 24px;
  font-weight: 600;
  color: var(--text-color);
  margin: 0;
}

.page-hint {
  margin: 0;
  font-size: 14px;
  color: var(--text-secondary);
}

.search-bar {
  display: flex;
  gap: 8px;
  
  .el-input {
    width: 300px;
  }
}

.games-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 16px;
  min-height: 200px;
}

.game-card {
  background-color: var(--panel-bg);
  border-radius: 12px;
  overflow: hidden;
  border: 1px solid var(--border-color);
  transition: transform 0.2s, box-shadow 0.2s;
  
  &:hover {
    transform: translateY(-2px);
    box-shadow: 0 8px 24px rgba(0, 0, 0, 0.15);
  }
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 16px;
  border-bottom: 1px solid var(--border-color);
}

.game-title {
  font-size: 16px;
  font-weight: 600;
  color: var(--text-color);
  margin: 0;
}

.card-body {
  padding: 16px;
  cursor: pointer;
}

.players {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  margin-bottom: 12px;
  
  .red-player {
    color: #c62828;
    font-weight: 500;
  }
  
  .black-player {
    color: var(--text-color);
    font-weight: 500;
  }
  
  .vs {
    color: var(--text-secondary);
    font-size: 12px;
  }
}

.result {
  text-align: center;
  padding: 4px 12px;
  border-radius: 4px;
  font-size: 14px;
  margin-bottom: 12px;
  
  &.result-red {
    background-color: rgba(198, 40, 40, 0.1);
    color: #c62828;
  }
  
  &.result-black {
    background-color: rgba(66, 66, 66, 0.1);
    color: var(--text-color);
  }
  
  &.result-draw {
    background-color: rgba(255, 152, 0, 0.1);
    color: #ff9800;
  }
}

.event {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
  color: var(--text-secondary);
  font-size: 14px;
}

.card-footer {
  display: flex;
  justify-content: flex-end;
  align-items: center;
  padding: 12px 16px;
  background-color: var(--header-bg);
  border-top: 1px solid var(--border-color);
}

.date {
  font-size: 12px;
  color: var(--text-secondary);
}

.empty-state {
  grid-column: 1 / -1;
  padding: 60px 0;
}

.pagination {
  display: flex;
  justify-content: center;
  margin-top: 24px;
  flex-shrink: 0;
}

.import-form {
  .import-hint {
    margin: 0 0 12px;
    font-size: 14px;
    color: var(--text-secondary);
  }
  .el-textarea {
    margin-bottom: 12px;
  }
  .import-file-row {
    margin-bottom: 8px;
  }
  .import-error {
    margin: 8px 0 0;
    font-size: 13px;
    color: var(--el-color-danger);
  }
}

.import-success {
  p {
    margin: 0 0 16px;
    color: var(--text-color);
  }
  .import-success-actions {
    display: flex;
    gap: 8px;
    flex-wrap: wrap;
  }
}

@media (max-width: 768px) {
  .page-header {
    flex-direction: column;
    gap: 16px;
    align-items: stretch;
  }
  
  .search-bar {
    .el-input {
      flex: 1;
    }
  }
}
</style>
