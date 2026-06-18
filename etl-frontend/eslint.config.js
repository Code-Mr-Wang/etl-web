// @ts-check
import js from '@eslint/js';
import tseslint from 'typescript-eslint';
import reactHooks from 'eslint-plugin-react-hooks';
import reactRefresh from 'eslint-plugin-react-refresh';
import globals from 'globals';
import prettierConfig from 'eslint-config-prettier';

export default tseslint.config(
  // 全局忽略
  { ignores: ['dist/', '.vite/', 'node_modules/'] },

  // 基础推荐规则
  js.configs.recommended,

  // TypeScript 推荐（启用类型检查需要 tsconfig 配合，此处仅用语法检查）
  ...tseslint.configs.recommended,

  // React 相关
  {
    plugins: {
      'react-hooks': reactHooks,
      'react-refresh': reactRefresh,
    },
    rules: {
      // React Hooks 规则
      ...reactHooks.configs.recommended.rules,

      // React Refresh: 只导出组件，确保 HMR 正常工作
      'react-refresh/only-export-components': [
        'warn',
        { allowConstantExport: true },
      ],

      // 允许显式 any（迁移阶段）
      '@typescript-eslint/no-explicit-any': 'warn',
      // 未使用变量报告为警告
      '@typescript-eslint/no-unused-vars': [
        'warn',
        { argsIgnorePattern: '^_' },
      ],
    },
  },

  // 环境定义
  {
    languageOptions: {
      globals: {
        ...globals.browser,
        ...globals.es2020,
      },
    },
  },

  // 与 Prettier 配合：关闭 ESLint 中与 Prettier 冲突的规则
  prettierConfig,
);
