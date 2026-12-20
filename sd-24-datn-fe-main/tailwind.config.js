// tailwind.config.js
module.exports = {
  darkMode: 'class',
  content: ['./index.html', './src/**/*.{vue,js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: {
        'primary-red': '#a8372a',
        'secondary-gray': '#57534e',
        'background-light': '#f7f5f2',
        'text-dark': '#1c1917',
      },
    },
  },
  plugins: [],
};
