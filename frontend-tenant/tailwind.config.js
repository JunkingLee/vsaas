/** @type {import('tailwindcss').Config} */
// key 与 docs/design/prototypes/tenant/*.html 内嵌的 config 保持一致，
// 使原型 HTML 的 class（如 bg-light-primary、text-title-lg、p-gutter-lg）
// 可以原样复制到 Vue 模板中，无需重新命名。
// 颜色全部引用 tokens.css 的 CSS 变量，不写死色值。
export default {
  content: ['./index.html', './src/**/*.{vue,js}'],
  darkMode: 'class',
  theme: {
    extend: {
      colors: {
        success: 'var(--success)',
        'on-success': 'var(--on-success)',
        'success-container': 'var(--success-container)',
        'on-success-container': 'var(--on-success-container)',
        warning: 'var(--warning)',
        'on-warning': 'var(--on-warning)',
        'warning-container': 'var(--warning-container)',
        'on-warning-container': 'var(--on-warning-container)',
        'light-primary': 'var(--light-primary)',
        'light-on-primary': 'var(--light-on-primary)',
        'light-primary-container': 'var(--light-primary-container)',
        'light-on-primary-container': 'var(--light-on-primary-container)',
        'light-secondary': 'var(--light-secondary)',
        'light-on-secondary': 'var(--light-on-secondary)',
        'light-secondary-container': 'var(--light-secondary-container)',
        'light-on-secondary-container': 'var(--light-on-secondary-container)',
        'light-tertiary': 'var(--light-tertiary)',
        'light-on-tertiary': 'var(--light-on-tertiary)',
        'light-tertiary-container': 'var(--light-tertiary-container)',
        'light-on-tertiary-container': 'var(--light-on-tertiary-container)',
        'light-error': 'var(--light-error)',
        'light-on-error': 'var(--light-on-error)',
        'light-error-container': 'var(--light-error-container)',
        'light-on-error-container': 'var(--light-on-error-container)',
        'light-background': 'var(--light-background)',
        'light-on-background': 'var(--light-on-background)',
        'light-surface': 'var(--light-surface)',
        'light-surface-dim': 'var(--light-surface-dim)',
        'light-surface-bright': 'var(--light-surface-bright)',
        'light-surface-container-lowest': 'var(--light-surface-container-lowest)',
        'light-surface-container-low': 'var(--light-surface-container-low)',
        'light-surface-container': 'var(--light-surface-container)',
        'light-surface-container-high': 'var(--light-surface-container-high)',
        'light-surface-container-highest': 'var(--light-surface-container-highest)',
        'light-on-surface': 'var(--light-on-surface)',
        'light-surface-variant': 'var(--light-surface-variant)',
        'light-on-surface-variant': 'var(--light-on-surface-variant)',
        'light-outline': 'var(--light-outline)',
        'light-outline-variant': 'var(--light-outline-variant)',
        'light-inverse-surface': 'var(--light-inverse-surface)',
        'light-inverse-on-surface': 'var(--light-inverse-on-surface)',
        'light-inverse-primary': 'var(--light-inverse-primary)'
      },
      borderRadius: {
        sm: '6px',
        DEFAULT: '10px',
        md: '16px',
        lg: '20px',
        full: '9999px'
      },
      spacing: {
        'gutter-xs': '4px',
        'gutter-sm': '8px',
        'gutter-md': '12px',
        'gutter-lg': '16px',
        'gutter-xl': '24px',
        section: '24px',
        'page-margin': '20px'
      },
      fontFamily: {
        display: ['"Plus Jakarta Sans"', 'sans-serif'],
        headline: ['"Plus Jakarta Sans"', 'sans-serif'],
        title: ['Inter', 'sans-serif'],
        body: ['Inter', 'sans-serif'],
        label: ['Inter', 'sans-serif'],
        mono: ['"JetBrains Mono"', 'monospace']
      },
      fontSize: {
        'display-lg': ['36px', { lineHeight: '44px', letterSpacing: '-0.5px', fontWeight: '700' }],
        'display-lg-mobile': ['28px', { lineHeight: '36px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-lg': ['24px', { lineHeight: '32px', letterSpacing: '-0.25px', fontWeight: '700' }],
        'headline-md': ['20px', { lineHeight: '28px', letterSpacing: '-0.15px', fontWeight: '600' }],
        'title-lg': ['16px', { lineHeight: '24px', letterSpacing: '0px', fontWeight: '600' }],
        'title-md': ['14px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '600' }],
        'body-lg': ['15px', { lineHeight: '22px', letterSpacing: '0px', fontWeight: '400' }],
        'body-md': ['13px', { lineHeight: '20px', letterSpacing: '0px', fontWeight: '400' }],
        'label-lg': ['13px', { lineHeight: '18px', letterSpacing: '0.1px', fontWeight: '600' }],
        'label-sm': ['11px', { lineHeight: '16px', letterSpacing: '0.2px', fontWeight: '500' }],
        'mono-md': ['12px', { lineHeight: '18px', letterSpacing: '0px', fontWeight: '500' }]
      },
      transitionDuration: {
        'state-change': '100ms',
        'surface-enter': '220ms',
        'surface-exit': '150ms'
      },
      transitionTimingFunction: {
        'state-change': 'ease-out',
        'surface-enter': 'cubic-bezier(0.2, 0, 0, 1)',
        'surface-exit': 'cubic-bezier(0.3, 0, 1, 1)'
      }
    }
  },
  plugins: []
}
