# 前端开发与 UI 规范

本文档面向前端开发者，规定了 Glosc Nutri 的组件使用规范、样式准则及 Nuxt 4 下的最佳实践。

## 1. 技术底座
*   **框架:** Nuxt 4 (基于 Vue 3)
*   **样式:** Tailwind CSS 4 (使用 `@tailwindcss/vite`)
*   **组件库:** Shadcn-vue (Radix Vue)
*   **图标:** Lucide Vue Next

## 2. 目录结构
遵循 Nuxt 4 的标准目录：
*   `app/components/ui/`: 存放从 Shadcn 导入的基础原子组件（如 Button, Input, Card）。
*   `app/components/shared/`: 存放项目级的业务通用组件（如 NutritionRing, FoodCard）。
*   `app/assets/css/`: 全局样式，包含 Tailwind 4 的指令。

## 3. Tailwind 4 实践
本项目已迁移至 Tailwind 4，配置文件已集成到 `nuxt.config.ts` 的 Vite 插件中。

### 3.1 颜色变量
颜色直接在 `app/assets/css/tailwind.css` 中通过 CSS 变量配置：
```css
@theme {
  --color-brand: #10B981;
  --color-accent: #F97316;
}
```

### 3.2 响应式设计
采用 **Mobile First** 原则。
*   `sm`: 640px
*   `md`: 768px
*   `lg`: 1024px

## 4. 组件开发规范
1.  **原子化:** 尽量使用 `app/components/ui/` 中的原子组件组合业务。
2.  **属性转换:** 使用 `class-variance-authority` (CVA) 管理组件的状态样式。
3.  **Client-Only:** 图表库（如 ECharts）必须包裹在 `<ClientOnly>` 中以避免 SSR 水合错误。

## 5. UI 交互原则
*   **沉浸式体验:** 在“记录”页面隐藏底部导航栏，突出相机/上传区域。
*   **反馈即时性:** 点击“识别”后，必须展示 `app/components/ui/skeleton` 骨架屏。
*   **暗黑模式适应:** 确保所有组件在 `@dark` 选择器下均有良好的对比度。

## 6. 工具函数
通用的 Class 合并工具位于 `app/lib/utils.ts`:
```typescript
import { type ClassValue, clsx } from 'clsx'
import { twMerge } from 'tailwind-merge'

export function cn(...inputs: ClassValue[]) {
  return twMerge(clsx(inputs))
}
```

## 7. 添加新组件
使用 shadcn-vue CLI 添加新组件：
```bash
npx shadcn-vue@latest add [component-name]
```
添加后，检查 `app/components/ui/` 是否生成正确。
