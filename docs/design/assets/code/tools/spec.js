/* Fills the parts of ../../../spec.md that come from the code: node tools/spec.js */
const fs = require('fs'), path = require('path'); global.window = {}; require('../pictures.js'); require('../tokens.js');
const file = path.resolve(__dirname, '../../../spec.md'), shots = path.resolve(__dirname, '../../../screens'); let md = fs.readFileSync(file, 'utf8');
const put = (name, text) => { md = md.replace(new RegExp(`<!-- ${name}:start -->[\\s\\S]*<!-- ${name}:end -->`), () => `<!-- ${name}:start -->\n${text}\n<!-- ${name}:end -->`); };
const has = (n) => fs.existsSync(`${shots}/${n}.png`), name = (n) => (has(n) ? `**[${n}](screens/${n}.png)**` : n); let all = 0, done = 0;
const lists = Object.entries(window.PICTURES).map(([g, l]) => `**${g}**\n\n` + l.map(([n, t]) => { all++; if (has(n)) done++; return `- ${name(n)}: ${t}`; }).join('\n')).join('\n\n');
put('list', `${all} screens and states, ${done} drawn.\n\n${lists}\n\n**Once more, for what changes**\n\n` + Object.keys(window.AGAIN).map((n) => `- ${name(n)}`).join('\n'));
const roles = 'ground ink quiet accent soft line edge main mainInk chosen chosenInk on off error errorInk pad padInk hot hotInk lit litInk idle idleInk'.split(' ');
put('colours', Object.entries(window.LOOK).map(([, s]) => `**${s.name}**\n\n| | dark | light | ring | up |\n|---|---|---|---|---|\n` + roles.map((r) => `| ${r} | ${['dark', 'light', 'ring', 'up'].map((m) => (s[m][r] ? '`' + s[m][r] + '`' : '–')).join(' | ')} |`).join('\n')).join('\n\n')
  + '\n\n**Around a camera picture, in every set**\n\n| ' + roles.filter((r) => window.LOOK.daybreak.hunt[r]).join(' | ') + ' |\n|' + roles.filter((r) => window.LOOK.daybreak.hunt[r]).map(() => '---|').join('') + '\n| ' + roles.filter((r) => window.LOOK.daybreak.hunt[r]).map((r) => '`' + window.LOOK.daybreak.hunt[r] + '`').join(' | ') + ' |');
fs.writeFileSync(file, md); console.log(done, 'of', all, 'drawn');
