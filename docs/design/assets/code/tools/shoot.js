/* Takes the pictures: node tools/shoot.js <folder> [set] [part of a name …]. Without a set: Daybreak.
   SMALL=1 keeps 256 colors a picture, which halves the files; needs ffmpeg. */
const fs = require('fs'), { execFile } = require('child_process'), { promisify } = require('util'), { all, run } = require('./browser.js');
const [dir, set = 'daybreak', ...names] = process.argv.slice(2);
fs.mkdirSync(dir, { recursive: true });
const jobs = all.filter((j) => !names.length || names.some((n) => (n.endsWith('$') ? j.name === n.slice(0, -1) : j.name.includes(n)))).map((j) => ({ ...j, set }));
run(jobs, async (page, job) => {
  const to = `${dir}/${job.name}${set === 'daybreak' ? '' : '-' + set}.png`, big = `${to}.big.png`;
  if (!process.env.SMALL) return page.screenshot({ path: to });
  await page.screenshot({ path: big });
  await promisify(execFile)('ffmpeg', ['-v', 'error', '-y', '-i', big, '-vf', 'split[a][b];[a]palettegen=max_colors=256[p];[b][p]paletteuse=dither=sierra2_4a', '-compression_level', '100', to]);
  fs.unlinkSync(big);
}).then(() => console.log(jobs.length, 'pictures,', set));
