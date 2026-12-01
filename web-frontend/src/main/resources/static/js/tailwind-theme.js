// Tema global de AgroSavia ("Raíces de Arequipa"): remapea la paleta y escalas de Tailwind (CDN)
// para que todas las plantillas compartan la misma identidad sin reescribir sus clases.
(function () {
  const gray  = { 50:'#FBF8F2',100:'#F2EEE5',200:'#E4DCCD',300:'#D3C9B6',400:'#A9A69E',500:'#85827A',600:'#5E605A',700:'#45473F',800:'#353833',900:'#292D2B' };
  const green = { 50:'#F3F6EA',100:'#E3EBD0',200:'#C9D9A6',300:'#A9C47A',400:'#86A64E',500:'#6B8E23',600:'#5E7C3A',700:'#536B43',800:'#42563A',900:'#33432D' };
  const terra = { 50:'#FBF0EA',100:'#F5DDD0',200:'#EBBCA5',300:'#DB9673',400:'#C8734D',500:'#B45E3A',600:'#A65332',700:'#8A4126',800:'#6E331E',900:'#562818' };
  const amber = { 50:'#FDF6E6',100:'#FBEBC6',200:'#F8DFA6',300:'#F2C977',400:'#EDB955',500:'#E9AD42',600:'#C98E22',700:'#9E6D12',800:'#6E4A06',900:'#4E3505' };
  const red   = { 50:'#FDF3F2',100:'#FBEAE8',200:'#F2C3BE',300:'#E69A93',400:'#D96A61',500:'#CE5249',600:'#C7463D',700:'#A63830',800:'#8A2620',900:'#6A1D18' };
  const soft = '0 1px 3px rgba(0,0,0,.08)';

  tailwind.config = {
    theme: {
      extend: {
        fontFamily: { sans: ['"Source Sans 3"', 'system-ui', 'sans-serif'] },
        colors: {
          gray, green, red, orange: terra,
          yellow: amber, amber,
          emerald: green, teal: green, lime: green,
          blue: green, sky: green, cyan: green, indigo: terra, purple: terra,
        },
        fontWeight: { extrabold: '800', black: '800' },
        borderRadius: { xl: '8px', '2xl': '10px', '3xl': '10px' },
        borderWidth: { 2: '1px', 4: '1px', 8: '3px' },
        boxShadow: { md: soft, lg: soft, xl: soft, '2xl': soft, inner: 'none' },
      },
    },
  };
})();
