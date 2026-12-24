# Desenhos em SVG das três direções
Base para `desenhos.ts`. `qual` é a direção.
```js
const R = { a:'ᚨ',b:'ᛒ',c:'ᚲ',d:'ᛞ',e:'ᛖ',f:'ᚠ',g:'ᚷ',h:'ᚺ',i:'ᛁ',j:'ᛃ',k:'ᚲ',l:'ᛚ',m:'ᛗ',n:'ᚾ',o:'ᛟ',p:'ᛈ',q:'ᚲ',r:'ᚱ',s:'ᛊ',t:'ᛏ',u:'ᚢ',v:'ᚢ',w:'ᚹ',x:'ᛉ',y:'ᛇ',z:'ᛉ' };
const runas = (x) => [...x.normalize('NFD').toLowerCase()].map((c) => R[c] ?? '').join('');
const forma = { runa: '<path d="M10 2h44l8 8v44l-8 8H10l-8-8V10z"/>', escama: '<path d="M32 1C44 7 54 9 62 9c0 26-8 44-30 54C10 53 2 35 2 9c8 0 18-2 30-8z"/>', animus: '<circle cx="32" cy="32" r="30"/>' }[qual];
// Regra das runas: a primeira letra do nome que ainda não foi usada no jogo. Vale para qualquer atributo que o Mestre criar.
const usadas = new Map(); const runaDe = (n) => { if (!usadas.has(n)) { const l = [...runas(n)].find((x) => ![...usadas.values()].includes(x)); usadas.set(n, l ?? runas(n[0])); } return usadas.get(n); };

const forma = { runa: '<path d="M10 2h44l8 8v44l-8 8H10l-8-8V10z"/>', escama: '<path d="M32 1C44 7 54 9 62 9c0 26-8 44-30 54C10 53 2 35 2 9c8 0 18-2 30-8z"/>', animus: '<circle cx="32" cy="32" r="30"/>' }[qual];
// Regra das runas: a primeira letra do nome que ainda não foi usada no jogo. Vale para qualquer atributo que o Mestre criar.
const usadas = new Map(); const runaDe = (n) => { if (!usadas.has(n)) { const l = [...runas(n)].find((x) => ![...usadas.values()].includes(x)); usadas.set(n, l ?? runas(n[0])); } return usadas.get(n); };

const emb = (chave, ic, cls = '', cor = 'var(--emb-f)') => `<span class="emb ${cls}" aria-hidden="true"><svg class="forma" viewBox="0 0 64 64" fill="${cor}">${forma}</svg>` + (qual === 'runa' ? `<span class="rn">${ic === 'raca' ? runas(chave[0]) : runaDe(chave)}</span>` : I[ic] ? `<svg class="ic" viewBox="0 0 512 512">${I[ic]}</svg>` : `<span class="ini">${chave[0]}</span>`) + '</span>';

const escamas = (w, h, op) => { let o = ''; const L = 44, A = 26; for (let y = Math.ceil(h / A) + 1; y >= -1; y--) for (let x = -1; x < w / L + 1; x++) o += `<path d="M${x * L + (y % 2 ? L / 2 : 0)} ${y * A}c0 22 10 34 ${L / 2} 42c12-8 ${L / 2}-20 ${L / 2}-42z" fill="var(--faixa)" stroke="currentColor" stroke-opacity="${op}" stroke-width="1.5"/>`; return o; };

// Beira da faixa: a assinatura de cada direção, em 16 px, sem texto por cima.
const beira = { runa: `<svg class="beira" height="22" width="100%" aria-hidden="true"><rect width="100%" height="22" fill="var(--faixa)"/><text x="16" y="17" font-family="Noto Sans Runic" font-size="16" letter-spacing="7" fill="currentColor" fill-opacity=".75">${(runas('dravok') + '᛫' + runas('karzarcryer') + '᛫' + runas('guerreiro') + '᛫').repeat(7)}</text></svg>`,
  escama: `<svg class="beira" height="18" width="100%" aria-hidden="true"><defs><pattern id="bs" width="26" height="18" patternUnits="userSpaceOnUse"><path d="M0-1c0 10 6 15 13 18c7-3 13-8 13-18z" fill="var(--faixa)" stroke="currentColor" stroke-width="1.5"/></pattern></defs><rect width="100%" height="18" fill="url(#bs)"/></svg>`,
  animus: `<svg class="beira" height="16" width="100%" aria-hidden="true"><defs><pattern id="ba" width="48" height="16" patternUnits="userSpaceOnUse"><path d="M0 8h14M34 8h14" stroke="currentColor" stroke-opacity=".7" stroke-width="1.5" stroke-dasharray="1.5 5" stroke-linecap="round"/><circle cx="24" cy="8" r="4.5" fill="none" stroke="currentColor" stroke-width="1.5"/><circle cx="24" cy="8" r="1.5" fill="currentColor"/></pattern></defs><rect width="100%" height="16" fill="var(--faixa)"/><rect width="100%" height="16" fill="url(#ba)"/></svg>` }[qual];
const orn = { runa: `<svg viewBox="0 0 400 14" preserveAspectRatio="xMinYMid slice"><path d="M0 7h400M8 2v10M16 2v10M24 2v10" stroke="currentColor" stroke-width="2"/></svg>`,
  escama: `<svg viewBox="0 0 400 14" preserveAspectRatio="xMinYMid slice">${Array.from({ length: 26 }, (_, i) => `<path d="M${i * 16} 2c0 6 4 9 8 11c4-2 8-5 8-11z" fill="none" stroke="currentColor" stroke-width="1.5"/>`).join('')}</svg>`,
  animus: `<svg viewBox="0 0 400 14" preserveAspectRatio="xMinYMid slice"><circle cx="6" cy="7" r="4.5" fill="none" stroke="currentColor" stroke-width="1.5"/><circle cx="6" cy="7" r="1.5" fill="currentColor"/><path d="M18 7h400" stroke="currentColor" stroke-width="2" stroke-dasharray="1 8" stroke-linecap="round"/></svg>` }[qual];

// Medidor: 10 marcas gravadas, 10 escamas ou um arco. Sempre com o número escrito.
const med = (v, m, cor) => { const n = Math.round(v / m * 10); const f = (i) => `fill="${i < n ? cor : 'var(--trilho)'}"`;
  if (qual === 'runa') return `<svg class="med" viewBox="0 0 200 16">${Array.from({ length: 10 }, (_, i) => `<path d="M${i * 20 + 3} 0h15l-3 16h-15z" ${f(i)}/>`).join('')}</svg>`;
  if (qual === 'escama') return `<svg class="med" viewBox="0 0 200 22">${Array.from({ length: 10 }, (_, i) => `<path d="M${i * 20 + 1} 1h18c0 11-3 16-9 20c-6-4-9-9-9-20z" ${f(i)}/>`).join('')}</svg>`;
  return `<svg class="med" viewBox="0 0 200 16"><path d="M8 8h184" stroke="var(--trilho)" stroke-width="12" stroke-linecap="round"/><path d="M8 8h${184 * v / m}" stroke="${cor}" stroke-width="12" stroke-linecap="round"/></svg>`; };
```
