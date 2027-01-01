/* Takes the pictures: node tools/shoot.js <folder> [set] [part of a name …]. Without a set: Daybreak. */
const fs = require('fs'), { all, run } = require('./browser.js');
const [dir, set = 'daybreak', ...names] = process.argv.slice(2);
fs.mkdirSync(dir, { recursive: true });
const jobs = all.filter((j) => !names.length || names.some((n) => (n.endsWith('$') ? j.name === n.slice(0, -1) : j.name.includes(n)))).map((j) => ({ ...j, set }));
run(jobs, (page, job) => page.screenshot({ path: `${dir}/${job.name}${set === 'daybreak' ? '' : '-' + set}.png` })).then(() => console.log(jobs.length, 'pictures,', set));
