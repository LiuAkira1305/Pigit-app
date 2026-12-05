/** @type {import('tailwindcss').Config} */
export default {
  content: [
    "./index.html",
    "./src/**/*.{js,ts,jsx,tsx}",
  ],
  theme: {
    extend: {
      fontFamily: {
        baloo: ['"Baloo 2"', '"Plus Jakarta Sans"', 'sans-serif'],
        sans: ['"Plus Jakarta Sans"', 'system-ui', '-apple-system', 'sans-serif'],
      },
      boxShadow: {
        'xs': '0 1px 2px 0 rgba(11, 78, 58, 0.05)',
        '2xs': '0 1px 2px 0 rgba(11, 78, 58, 0.04)',
        'soft': '0 6px 20px -4px rgba(11, 78, 58, 0.07), 0 2px 6px -1px rgba(11, 78, 58, 0.04)',
        'duo-green': '0 4px 0 0 #083B2C',
        'duo-leaf': '0 4px 0 0 #15803D',
        'duo-white': '0 3px 0 0 #D6E6DC',
      },
      borderRadius: {
        'xs': '4px',
      },
    },
  },
  plugins: [],
};
