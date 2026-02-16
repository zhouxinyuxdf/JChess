---
name: Beautify GUI Layout
overview: Restructure the app layout by removing the top header, making the left drawer persistent with logo/user info, reorganizing the notation page into a clean 4-column layout, and implementing full responsive design for all screen sizes.
todos:
  - id: remove-header
    content: Remove AppHeader component from App.vue and delete AppHeader.vue file
    status: completed
  - id: convert-drawer
    content: Convert AppDrawer to responsive sidebar (static on desktop, toggleable on mobile)
    status: completed
  - id: adjust-app-layout
    content: Update App.vue with responsive layout and mobile menu toggle
    status: completed
  - id: move-toolbar
    content: Move page-toolbar inside board-section in NotationPage.vue
    status: completed
  - id: move-engine-panel
    content: Move EnginePanel from info-section to move-section in NotationPage.vue
    status: completed
  - id: responsive-notation
    content: Implement responsive grid layout for NotationPage with mobile-first approach
    status: completed
  - id: mobile-bottom-bar
    content: Create MobileBottomBar.vue component for mobile navigation
    status: completed
  - id: theme-system
    content: Implement light/dark theme toggle with system preference detection
    status: completed
  - id: skin-selector
    content: Create skin selector for board and piece styles with multiple presets
    status: completed
isProject: false
---

# Beautify GUI Layout Plan

## Current Layout Structure

```mermaid
graph TB
    subgraph current [Current Layout]
        Header[AppHeader - fixed top bar]
        Drawer[AppDrawer - toggleable overlay]
        Main[Main Content]
    end
    Header --> |toggle| Drawer
    Header --> |contains| Logo[Logo + Nav buttons + User info]
```



## Target Layout Structure

```mermaid
graph LR
    subgraph target [New 4-Column Layout]
        MenuArea[Menu Area - persistent sidebar with logo + user + nav]
        BoardArea[Board Area - board + toolbar + control bar]
        MoveArea[Move Area - move list + engine panel]
        InfoArea[Info Area - comments + branches + score chart]
    end
```



---

## Files to Modify


| File                                                                           | Change                                                         |
| ------------------------------------------------------------------------------ | -------------------------------------------------------------- |
| [App.vue](frontend/src/App.vue)                                                | Remove AppHeader, add responsive layout, init theme + skins    |
| [AppHeader.vue](frontend/src/components/layout/AppHeader.vue)                  | Delete file (no longer needed)                                 |
| [AppDrawer.vue](frontend/src/components/layout/AppDrawer.vue)                  | Sidebar with logo, skin selector, theme toggle, user at bottom |
| [NotationPage.vue](frontend/src/views/NotationPage.vue)                        | Responsive grid, move toolbar and EnginePanel                  |
| [ChessBoard.vue](frontend/src/components/ChessBoard.vue)                       | Use skin store for board/piece colors                          |
| NEW: [MobileBottomBar.vue](frontend/src/components/layout/MobileBottomBar.vue) | Bottom nav bar for mobile                                      |
| NEW: [themeStore.ts](frontend/src/stores/themeStore.ts)                        | Pinia store for theme management                               |
| NEW: [skinStore.ts](frontend/src/stores/skinStore.ts)                          | Pinia store for board/piece skins                              |
| [variables.scss](frontend/src/styles/variables.scss)                           | Add light theme colors                                         |
| [main.scss](frontend/src/styles/main.scss)                                     | Add theme switching CSS                                        |


---

## Detailed Changes

### 1. Remove AppHeader (Top Menu Bar)

**File:** [App.vue](frontend/src/App.vue)

- Remove `<AppHeader>` component import and usage
- Remove the `@toggle-drawer` event handling
- Remove `margin-top: 60px` from `.main-content`
- Set `drawerOpen` to `true` by default (always visible)

### 2. Convert AppDrawer to Persistent Sidebar

**File:** [AppDrawer.vue](frontend/src/components/layout/AppDrawer.vue)

Current: Uses `<el-drawer>` component with overlay behavior

New structure:

- Replace `<el-drawer>` with a static `<aside>` element
- Add logo section at the top (moved from AppHeader)
- Add user info section with avatar and logout (moved from AppHeader)
- Keep navigation items (打谱, 棋谱库)
- Remove auto-close on menu item selection (`visible.value = false` line)
- Style as a fixed-width sidebar (240px)

```
New Sidebar Structure (Chess.com style):
+------------------+
| Logo             |
+------------------+
| Navigation       |
| - 打谱           |
| - 棋谱库         |
+------------------+
| Quick Actions    |
+------------------+
| Recent Files     |
+------------------+
|                  |
| (spacer/flex)    |
|                  |
+------------------+
| Skin Selector    | <-- Board & piece skins dropdown
+------------------+
| Theme Toggle     | <-- [☀️] [🖥️] [🌙]
+------------------+
| User Avatar/Info | <-- Bottom positioned
| Logout Button    |
+------------------+
```

### 3. Adjust Main Content Area

**File:** [App.vue](frontend/src/App.vue)

- Always apply `margin-left: 240px` to `.main-content` (no toggle needed)
- Remove `.drawer-open` conditional class logic
- Remove overlay/cover effect from drawer

### 4. Reorganize NotationPage Layout

**File:** [NotationPage.vue](frontend/src/views/NotationPage.vue)

**Move page-toolbar into board-section:**

- Currently: `page-toolbar` is above `notation-layout`
- New: Place `page-toolbar` inside `board-section`, above `board-wrapper`

**Move EnginePanel to move-section:**

- Currently: `EnginePanel` is in `info-section`
- New: Move `EnginePanel` to `move-section`, below `MoveList`

**Update grid layout:**

- Change from 3-column to 3-column (sidebar handled separately)
- Grid: `board-section | move-section | info-section`

```
New info-section contents:
- CommentArea
- BranchList  
- ScoreChart (trending diagram)

New move-section contents:
- MoveList
- EnginePanel
```

### 5. Delete Unused AppHeader

**File:** [AppHeader.vue](frontend/src/components/layout/AppHeader.vue)

- Delete this file entirely as it's no longer needed

---

## CSS Adjustments Summary

- Remove header height calculations (`100vh - 92px` becomes `100vh`)
- Sidebar: `position: fixed`, `width: 240px`, `height: 100vh`
- Main content: `margin-left: 240px` always applied
- No overlay/backdrop on drawer

---

## Responsive Design Strategy

### Breakpoints


| Breakpoint     | Screen Type              | Layout                                                      |
| -------------- | ------------------------ | ----------------------------------------------------------- |
| >= 1200px      | Large Desktop            | 4 columns: Sidebar + Board + Moves + Info                   |
| 992px - 1199px | Desktop                  | 3 columns: Sidebar + Board + Moves (Info in tabs/collapsed) |
| 768px - 991px  | Tablet Landscape         | 2 columns: Sidebar overlay + Board + Moves                  |
| < 768px        | Mobile / Tablet Portrait | 1 column: Hamburger menu + stacked content                  |


### Desktop Layout (>= 1200px)

```
+----------+------------------+-------------+-------------+
| Sidebar  |   Board Area     |  Move Area  |  Info Area  |
| (240px)  |   (flexible)     |  (280px)    |  (280px)    |
|          |  +toolbar        | +MoveList   | +Comments   |
|          |  +board          | +EnginePanel| +Branches   |
|          |  +controls       |             | +ScoreChart |
+----------+------------------+-------------+-------------+
```

### Medium Desktop (992px - 1199px)

```
+----------+------------------+-------------+
| Sidebar  |   Board Area     |  Move Area  |
| (200px)  |   (flexible)     |  (260px)    |
|          |                  | +MoveList   |
|          |                  | +EnginePanel|
|          |                  | +Tabs for   |
|          |                  |  Info items |
+----------+------------------+-------------+
```

Info section items (Comments, Branches, ScoreChart) become tabs within the move-section.

### Tablet Landscape (768px - 991px)

```
+------------------+-------------+
|   Board Area     |  Move Area  |
|   (flexible)     |  (240px)    |
+------------------+-------------+
| Hamburger icon in corner       |
| Sidebar as overlay when open   |
+--------------------------------+
```

- Sidebar becomes a toggleable overlay (like current el-drawer behavior)
- Add hamburger menu button fixed to top-left corner
- Board and moves side by side

### Mobile Portrait (< 768px)

```
+------------------------+
|      Board Area        |  <- Full focus on board
| (full width, 9:10 ratio)|  <- Portrait rectangle (taller than wide)
+------------------------+
|    Control Bar         |
+------------------------+
|    Move List (tabs)    |
| [Moves][Engine][Info]  |
+------------------------+
| [Menu]   Logo   [User] |  <- Bottom navigation bar
| [🌙] [Skin]            |  <- Theme toggle as 4th icon, Skin selector as 5th icon
+------------------------+
```

- All content stacks vertically
- Board takes full width, maintains **9:10 aspect ratio** (Xiangqi board is 9 columns x 10 rows)
- Tabbed interface for MoveList / EnginePanel / Info sections
- **Bottom navigation bar** (iOS-style) with 4 items:
  - Menu button (opens sidebar overlay)
  - Logo/app name in center
  - User avatar/login
  - Theme toggle icon (cycles: dark → light → system)
- No top header to maximize board visibility

**Board aspect ratio CSS:**

```scss
.board-wrapper {
  width: 100%;
  // Maintain 9:10 aspect ratio (width:height)
  aspect-ratio: 9 / 10;
  max-height: calc(100vh - 200px); // Leave room for controls, tabs, bottom bar
}
```

### Mobile Landscape (< 768px height, wide)

```
+------------------------+------------------+
| Board Area (9:10)      | Move Area        |
| fitted to height       | (scrollable)     |
+------------------------+------------------+
| [Menu]     Logo              [User]       |  <- Bottom bar
+-------------------------------------------+
```

- Board maintains **9:10 aspect ratio**, sized to fit viewport height
- Moves panel on the right fills remaining width
- Bottom navigation bar (same as portrait)
- Sidebar as overlay when menu tapped

---

## New Component: MobileBottomBar.vue

Create a new component for the mobile bottom navigation bar:

```vue
<template>
  <nav class="mobile-bottom-bar">
    <button class="bottom-bar-item" @click="toggleMenu">
      <el-icon><Menu /></el-icon>
      <span>菜单</span>
    </button>
    
    <div class="bottom-bar-logo">
      <span class="logo-icon">🏛️</span>
      <span class="logo-text">象棋助手</span>
    </div>
    
    <button class="bottom-bar-item" @click="handleUserAction">
      <el-avatar v-if="isAuthenticated" :size="24">
        {{ username[0] }}
      </el-avatar>
      <el-icon v-else><User /></el-icon>
      <span>{{ isAuthenticated ? '我的' : '登录' }}</span>
    </button>
  </nav>
</template>
```

```scss
.mobile-bottom-bar {
  position: fixed;
  bottom: 0;
  left: 0;
  right: 0;
  height: 56px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 16px;
  background: var(--panel-bg);
  border-top: 1px solid var(--border-color);
  z-index: 100;
  
  // Safe area for notched devices (iPhone X+)
  padding-bottom: env(safe-area-inset-bottom);
}
```

---

## Implementation Details

### App.vue Changes

- Add a `isMobile` computed property using `window.innerWidth`
- Use `ResizeObserver` or `matchMedia` for reactive breakpoint detection
- Conditionally render sidebar as fixed or overlay based on screen size
- Add hamburger menu button for mobile

```typescript
// Reactive breakpoint detection
const screenWidth = ref(window.innerWidth)
const isMobile = computed(() => screenWidth.value < 768)
const isTablet = computed(() => screenWidth.value >= 768 && screenWidth.value < 992)
const sidebarVisible = ref(!isMobile.value) // Hidden by default on mobile
```

### AppDrawer.vue Changes

- Accept `mode` prop: `'fixed'` | `'overlay'`
- In fixed mode: static `<aside>` element
- In overlay mode: use el-drawer or custom overlay with backdrop
- Add close button for overlay mode
- User info section at bottom with `margin-top: auto`

### NotationPage.vue Changes

- Use CSS Grid with `auto-fit` / `minmax()` for flexible columns
- Add a tabbed interface component for mobile view
- Use `@media` queries and CSS custom properties for breakpoints

```scss
.notation-layout {
  display: grid;
  gap: 16px;
  
  // Mobile first
  grid-template-columns: 1fr;
  grid-template-rows: auto 1fr auto;
  
  @media (min-width: 768px) {
    grid-template-columns: 1fr 240px;
  }
  
  @media (min-width: 992px) {
    grid-template-columns: 1fr 260px;
  }
  
  @media (min-width: 1200px) {
    grid-template-columns: 1fr 280px 280px;
  }
}
```

### Mobile Tab Component

Create a new component `MobileTabs.vue` for the tabbed interface on small screens:

```vue
<template>
  <div class="mobile-tabs" v-if="isMobile">
    <el-tabs v-model="activeTab">
      <el-tab-pane label="招法" name="moves">
        <MoveList ... />
      </el-tab-pane>
      <el-tab-pane label="引擎" name="engine">
        <EnginePanel ... />
      </el-tab-pane>
      <el-tab-pane label="信息" name="info">
        <CommentArea ... />
        <BranchList ... />
        <ScoreChart ... />
      </el-tab-pane>
    </el-tabs>
  </div>
</template>
```

---

## CSS Variables for Responsive Design

Add to global styles:

```scss
:root {
  --sidebar-width: 240px;
  --content-gap: 16px;
  --panel-min-width: 260px;
  
  @media (max-width: 991px) {
    --sidebar-width: 200px;
    --content-gap: 12px;
    --panel-min-width: 240px;
  }
  
  @media (max-width: 767px) {
    --sidebar-width: 280px; // Full overlay width on mobile
    --content-gap: 8px;
  }
}
```

---

## Light/Dark Theme System

### Current State

The app currently has only a dark theme hardcoded in:

- [variables.scss](frontend/src/styles/variables.scss) - SCSS variables for dark colors only
- [main.scss](frontend/src/styles/main.scss) - CSS custom properties set to dark values

### Theme Implementation Plan

#### 1. Update variables.scss with both themes

```scss
// Light theme colors
$light: (
  bg-color: #ffffff,
  bg-secondary: #f5f5f5,
  panel-bg: #ffffff,
  header-bg: #fafafa,
  item-bg: #f0f0f0,
  hover-bg: #e8e8e8,
  input-bg: #ffffff,
  button-bg: #f5f5f5,
  text-color: #1a1a1a,
  text-secondary: #666666,
  text-muted: #999999,
  border-color: #e0e0e0,
  border-light: #d0d0d0,
  shadow-color: rgba(0, 0, 0, 0.1),
);

// Dark theme colors (existing)
$dark: (
  bg-color: #1a1a1a,
  bg-secondary: #242424,
  panel-bg: #2a2a2a,
  header-bg: #1f1f1f,
  item-bg: #333333,
  hover-bg: #3a3a3a,
  input-bg: #333333,
  button-bg: #3a3a3a,
  text-color: #e0e0e0,
  text-secondary: #9e9e9e,
  text-muted: #757575,
  border-color: #404040,
  border-light: #4a4a4a,
  shadow-color: rgba(0, 0, 0, 0.4),
);
```

#### 2. Update main.scss with theme classes

```scss
// Default: respect system preference
:root {
  // Light theme as default
  --bg-color: #{map-get($light, bg-color)};
  --text-color: #{map-get($light, text-color)};
  // ... all other variables
}

// Explicit dark theme
[data-theme="dark"] {
  --bg-color: #{map-get($dark, bg-color)};
  --text-color: #{map-get($dark, text-color)};
  // ... all other variables
  color-scheme: dark;
}

// System preference detection (when theme is 'system')
@media (prefers-color-scheme: dark) {
  [data-theme="system"] {
    --bg-color: #{map-get($dark, bg-color)};
    // ... dark theme variables
    color-scheme: dark;
  }
}
```

#### 3. Create Theme Store

**File:** NEW [themeStore.ts](frontend/src/stores/themeStore.ts)

```typescript
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

type Theme = 'light' | 'dark' | 'system'

export const useThemeStore = defineStore('theme', () => {
  const theme = ref<Theme>('system')
  
  const resolvedTheme = computed(() => {
    if (theme.value === 'system') {
      return window.matchMedia('(prefers-color-scheme: dark)').matches 
        ? 'dark' : 'light'
    }
    return theme.value
  })
  
  function applyTheme() {
    document.documentElement.setAttribute('data-theme', theme.value)
    // For Element Plus dark mode
    if (resolvedTheme.value === 'dark') {
      document.documentElement.classList.add('dark')
    } else {
      document.documentElement.classList.remove('dark')
    }
  }
  
  function setTheme(newTheme: Theme) {
    theme.value = newTheme
    localStorage.setItem('theme', newTheme)
    applyTheme()
  }
  
  function initTheme() {
    const saved = localStorage.getItem('theme') as Theme | null
    theme.value = saved || 'system'
    applyTheme()
    
    // Listen for system preference changes
    window.matchMedia('(prefers-color-scheme: dark)')
      .addEventListener('change', applyTheme)
  }
  
  return { theme, resolvedTheme, setTheme, initTheme }
})
```

#### 4. Add Theme Toggle to Sidebar

Add a theme toggle in the AppDrawer sidebar (near the bottom, above user info):

```vue
<div class="theme-toggle">
  <button 
    v-for="t in ['light', 'system', 'dark']" 
    :key="t"
    :class="{ active: theme === t }"
    @click="setTheme(t)"
  >
    <el-icon>
      <Sunny v-if="t === 'light'" />
      <Monitor v-if="t === 'system'" />
      <Moon v-if="t === 'dark'" />
    </el-icon>
  </button>
</div>
```

#### 5. Files to Modify for Theming


| File                                                                      | Change                                            |
| ------------------------------------------------------------------------- | ------------------------------------------------- |
| [variables.scss](frontend/src/styles/variables.scss)                      | Add light theme color map alongside dark          |
| [main.scss](frontend/src/styles/main.scss)                                | Add theme switching CSS with data-theme attribute |
| NEW: [themeStore.ts](frontend/src/stores/themeStore.ts)                   | Pinia store for theme state and persistence       |
| [AppDrawer.vue](frontend/src/components/layout/AppDrawer.vue)             | Add theme toggle buttons                          |
| [App.vue](frontend/src/App.vue)                                           | Call `themeStore.initTheme()` on mount            |
| [MobileBottomBar.vue](frontend/src/components/layout/MobileBottomBar.vue) | Add theme toggle icon                             |


#### 6. Theme Toggle UI

**Desktop Sidebar:** Three-way segmented control

```
[☀️] [🖥️] [🌙]
 Light System Dark
```

**Mobile Bottom Bar:** Simple icon toggle (cycles through themes on tap)

```
🌙 (tap to cycle: dark → light → system → dark...)
```

---

## Board & Piece Skin System

### Current State

The ChessBoard.vue component has hardcoded colors:

- Board background: `#D4A574` (wood color)
- Grid lines: `#3E2723` (dark brown)
- River: `rgba(139, 69, 19, 0.15)`
- Red pieces: `#B71C1C` border with white background
- Black pieces: `#0D7377` border with white background

### Skin Presets

#### Board Skins


| Skin Name    | Board BG  | Grid Lines | River BG                | Description                |
| ------------ | --------- | ---------- | ----------------------- | -------------------------- |
| Classic Wood | `#D4A574` | `#3E2723`  | `rgba(139,69,19,0.15)`  | Current default, warm wood |
| Dark Wood    | `#8B4513` | `#2C1810`  | `rgba(0,0,0,0.2)`       | Rich dark walnut           |
| Green Felt   | `#228B22` | `#1A5A1A`  | `rgba(0,100,0,0.2)`     | Casino-style green         |
| Blue Ocean   | `#4A90A4` | `#2C5F6E`  | `rgba(0,100,150,0.2)`   | Cool blue tones            |
| Paper White  | `#F5F5DC` | `#666666`  | `rgba(200,200,200,0.3)` | Clean paper look           |
| Night Mode   | `#2C2C2C` | `#555555`  | `rgba(100,100,100,0.3)` | Dark board for OLED        |


#### Piece Styles


| Style Name        | Red Color | Black Color | Background | Description        |
| ----------------- | --------- | ----------- | ---------- | ------------------ |
| Traditional       | `#B71C1C` | `#0D7377`   | White      | Current default    |
| Classic Red/Black | `#C62828` | `#212121`   | `#FFF8E1`  | Traditional colors |
| Jade              | `#8B0000` | `#006400`   | `#F0FFF0`  | Jade-inspired      |
| Gold/Silver       | `#B8860B` | `#708090`   | `#FFFAF0`  | Metallic look      |
| High Contrast     | `#FF0000` | `#000000`   | `#FFFFFF`  | Maximum visibility |


### Implementation

#### 1. Create Skin Store

**File:** NEW [skinStore.ts](frontend/src/stores/skinStore.ts)

```typescript
import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

export interface BoardSkin {
  id: string
  name: string
  boardBg: string
  gridColor: string
  riverBg: string
  borderColor: string
}

export interface PieceSkin {
  id: string
  name: string
  redColor: string
  blackColor: string
  pieceBg: string
  textStyle: 'fill' | 'stroke'
}

const BOARD_SKINS: BoardSkin[] = [
  { id: 'classic', name: '经典木纹', boardBg: '#D4A574', gridColor: '#3E2723', riverBg: 'rgba(139,69,19,0.15)', borderColor: '#4a4a4a' },
  { id: 'dark-wood', name: '深色胡桃', boardBg: '#8B4513', gridColor: '#2C1810', riverBg: 'rgba(0,0,0,0.2)', borderColor: '#1a1a1a' },
  { id: 'green', name: '绿色棋盘', boardBg: '#228B22', gridColor: '#1A5A1A', riverBg: 'rgba(0,100,0,0.2)', borderColor: '#0d3d0d' },
  { id: 'blue', name: '蓝色海洋', boardBg: '#4A90A4', gridColor: '#2C5F6E', riverBg: 'rgba(0,100,150,0.2)', borderColor: '#1e4a5a' },
  { id: 'paper', name: '纸质简约', boardBg: '#F5F5DC', gridColor: '#666666', riverBg: 'rgba(200,200,200,0.3)', borderColor: '#999999' },
  { id: 'night', name: '夜间模式', boardBg: '#2C2C2C', gridColor: '#555555', riverBg: 'rgba(100,100,100,0.3)', borderColor: '#444444' },
]

const PIECE_SKINS: PieceSkin[] = [
  { id: 'traditional', name: '传统红黑', redColor: '#B71C1C', blackColor: '#0D7377', pieceBg: '#FFFFFF', textStyle: 'fill' },
  { id: 'classic', name: '经典配色', redColor: '#C62828', blackColor: '#212121', pieceBg: '#FFF8E1', textStyle: 'fill' },
  { id: 'jade', name: '玉石风格', redColor: '#8B0000', blackColor: '#006400', pieceBg: '#F0FFF0', textStyle: 'fill' },
  { id: 'gold', name: '金银棋子', redColor: '#B8860B', blackColor: '#708090', pieceBg: '#FFFAF0', textStyle: 'fill' },
  { id: 'contrast', name: '高对比度', redColor: '#FF0000', blackColor: '#000000', pieceBg: '#FFFFFF', textStyle: 'fill' },
]

export const useSkinStore = defineStore('skin', () => {
  const boardSkinId = ref('classic')
  const pieceSkinId = ref('traditional')
  
  const boardSkin = computed(() => 
    BOARD_SKINS.find(s => s.id === boardSkinId.value) || BOARD_SKINS[0]
  )
  
  const pieceSkin = computed(() => 
    PIECE_SKINS.find(s => s.id === pieceSkinId.value) || PIECE_SKINS[0]
  )
  
  function setBoardSkin(id: string) {
    boardSkinId.value = id
    localStorage.setItem('boardSkin', id)
  }
  
  function setPieceSkin(id: string) {
    pieceSkinId.value = id
    localStorage.setItem('pieceSkin', id)
  }
  
  function initSkins() {
    boardSkinId.value = localStorage.getItem('boardSkin') || 'classic'
    pieceSkinId.value = localStorage.getItem('pieceSkin') || 'traditional'
  }
  
  return {
    boardSkinId, pieceSkinId,
    boardSkin, pieceSkin,
    boardSkins: BOARD_SKINS,
    pieceSkins: PIECE_SKINS,
    setBoardSkin, setPieceSkin, initSkins
  }
})
```

#### 2. Update ChessBoard.vue

Modify the drawing functions to use skin colors from the store:

```typescript
const skinStore = useSkinStore()

function drawBoard(...) {
  // Use skin colors instead of hardcoded values
  ctx.fillStyle = skinStore.boardSkin.boardBg
  ctx.strokeStyle = skinStore.boardSkin.gridColor
  // ...
}

function drawPiece(...) {
  const borderColor = isRed 
    ? skinStore.pieceSkin.redColor 
    : skinStore.pieceSkin.blackColor
  ctx.fillStyle = skinStore.pieceSkin.pieceBg
  // ...
}
```

#### 3. Skin Selector UI in Sidebar

```vue
<div class="skin-selector">
  <div class="skin-label">棋盘皮肤</div>
  <el-select v-model="skinStore.boardSkinId" @change="skinStore.setBoardSkin">
    <el-option 
      v-for="skin in skinStore.boardSkins" 
      :key="skin.id"
      :label="skin.name"
      :value="skin.id"
    >
      <div class="skin-option">
        <span class="skin-preview" :style="{ background: skin.boardBg }"></span>
        <span>{{ skin.name }}</span>
      </div>
    </el-option>
  </el-select>
  
  <div class="skin-label">棋子样式</div>
  <el-select v-model="skinStore.pieceSkinId" @change="skinStore.setPieceSkin">
    <el-option 
      v-for="skin in skinStore.pieceSkins" 
      :key="skin.id"
      :label="skin.name"
      :value="skin.id"
    >
      <div class="skin-option">
        <span class="piece-preview red" :style="{ color: skin.redColor }">帅</span>
        <span class="piece-preview black" :style="{ color: skin.blackColor }">将</span>
        <span>{{ skin.name }}</span>
      </div>
    </el-option>
  </el-select>
</div>
```

#### 4. Files to Modify for Skins


| File                                                          | Change                                |
| ------------------------------------------------------------- | ------------------------------------- |
| NEW: [skinStore.ts](frontend/src/stores/skinStore.ts)         | Pinia store for board/piece skins     |
| [ChessBoard.vue](frontend/src/components/ChessBoard.vue)      | Use skin store colors for drawing     |
| [AppDrawer.vue](frontend/src/components/layout/AppDrawer.vue) | Add skin selector dropdowns           |
| [App.vue](frontend/src/App.vue)                               | Call `skinStore.initSkins()` on mount |
| [settingsStore.ts](frontend/src/stores/settingsStore.ts)      | Optional: merge skin settings here    |


