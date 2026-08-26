/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,jsx}'],
  theme: {
    extend: {
      boxShadow: {
        glow: '0 0 70px rgba(124, 58, 237, 0.22)',
        card: '0 18px 55px rgba(0, 0, 0, 0.28)',
      },
      animation: {
        'float-slow': 'float 7s ease-in-out infinite',
        'float-reverse': 'floatReverse 9s ease-in-out infinite',
        'pulse-soft': 'pulseSoft 3s ease-in-out infinite',
        'gradient-x': 'gradientX 8s ease infinite',
      },
      keyframes: {
        float: {
          '0%, 100%': { transform: 'translate3d(0,0,0) rotate(-3deg)' },
          '50%': { transform: 'translate3d(0,-16px,0) rotate(3deg)' },
        },
        floatReverse: {
          '0%, 100%': { transform: 'translate3d(0,0,0) rotate(3deg)' },
          '50%': { transform: 'translate3d(0,14px,0) rotate(-2deg)' },
        },
        pulseSoft: {
          '0%, 100%': { opacity: '.55' },
          '50%': { opacity: '.9' },
        },
        gradientX: {
          '0%,100%': { backgroundPosition: '0% 50%' },
          '50%': { backgroundPosition: '100% 50%' },
        },
      },
    },
  },
  plugins: [],
}
