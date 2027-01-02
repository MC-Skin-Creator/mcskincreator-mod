#!/usr/bin/env node
/*
 * Announces a released version of the mod on Discord, from the changelog
 * (changelog/en.md, fr.md and es.md). No dependency and no AI: the text is what the pull
 * requests wrote.
 *
 *   node .github/scripts/announce-discord.js --version 0.5.0   post it
 *   node .github/scripts/announce-discord.js --version 0.5.0 --dry   print, post nothing
 *
 * Webhooks are repository secrets, all optional: DISCORD_WEBHOOK_EN, _FR, _ES (one
 * channel per language), or DISCORD_WEBHOOK alone, which serves English. With none,
 * the script says so and exits cleanly.
 *
 * The role to ping is a repository variable, also optional: its ID in DISCORD_ROLE_EN, _FR,
 * _ES, or DISCORD_ROLE for every language. Without one, no ping.
 *
 * The version must have its own dated section in the file: a release that carries
 * nothing for the players announces nothing, and an older version is never
 * announced again by mistake.
 */
'use strict';

const { PUBLISHED, HEADINGS, IMAGE_BASE, read, entries } = require('./changelog');

const PROJECT = 'Mod';
const SITE_URL = process.env.MCSC_SITE_URL || 'https://mcskincreator.app/changelog';
const LINK = { en: 'Full changelog', fr: 'Journal complet', es: 'Registro completo' };

const markdownOf = (release, lang) => release.sections.filter(s => s.kind)
  .map(s => '**' + HEADINGS[lang][s.kind] + '**\n' + s.items.map(i => '• ' + i.text).join('\n'))
  .join('\n\n');

function payload(release, lang, role) {
  const link = '\n\n[' + LINK[lang] + '](' + SITE_URL + ')';
  let text = markdownOf(release, lang);
  const room = 4096 - link.length - 2;
  if (text.length > room) {
    text = text.slice(0, room);
    text = text.slice(0, text.lastIndexOf('\n')) + '\n…';
  }
  const embed = {
    title: 'MC Skin Creator ' + PROJECT + ' ' + release.version,
    url: SITE_URL,
    description: text + link,
    color: 0x3a8f2a,
    timestamp: release.date + 'T12:00:00.000Z',
    footer: { text: 'mcskincreator.app' }
  };
  // The first screenshot of the version illustrates the embed.
  const picture = entries(release).find(e => e.image);
  if (picture) embed.image = { url: IMAGE_BASE + picture.image.replace(/^images\//, '') };
  const body = { username: 'MC Skin Creator', allowed_mentions: { parse: [] }, embeds: [embed] };
  if (role) {
    body.content = '<@&' + role + '>';
    body.allowed_mentions.roles = [role];
  }
  return body;
}

const webhook = lang => process.env['DISCORD_WEBHOOK_' + lang.toUpperCase()]
  || (lang === 'en' ? process.env.DISCORD_WEBHOOK : '') || '';

/** The role to ping in a language's channel, or nothing. */
function roleOf(lang) {
  const role = (process.env['DISCORD_ROLE_' + lang.toUpperCase()] || process.env.DISCORD_ROLE || '').trim();
  if (role && !/^\d+$/.test(role)) {
    console.log('::warning::The Discord role for ' + lang + ' is not an ID: announced without a ping.');
    return '';
  }
  return role;
}

async function main(argv) {
  const dry = argv.includes('--dry');
  const v = argv.indexOf('--version');
  const version = v >= 0 ? argv[v + 1] : '';
  if (!version) {
    console.error('usage: announce-discord.js --version X.Y.Z [--dry]');
    return 2;
  }
  let failed = 0;
  for (const lang of PUBLISHED) {
    const release = read(lang).find(r => r.version === version);
    if (!release) {
      console.log('::notice::changelog/' + lang + '.md has no section for ' + version + ': nothing to announce in ' + lang + '.');
      continue;
    }
    const body = payload(release, lang, roleOf(lang));
    if (dry) { console.log('--- ' + lang + ' ---\n' + JSON.stringify(body, null, 2)); continue; }
    const url = webhook(lang);
    if (!url) { console.log(lang + ': no webhook, skipped.'); continue; }
    const res = await fetch(url, { method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(body) });
    if (res.ok) console.log(lang + ': ' + PROJECT + ' ' + version + ' announced.');
    else { failed = 1; console.log('::error::' + lang + ': Discord answered ' + res.status + ' ' + (await res.text()).slice(0, 200)); }
  }
  return failed;
}

module.exports = { payload, roleOf };

if (require.main === module) {
  main(process.argv.slice(2)).then(code => process.exit(code), e => { console.error(e); process.exit(1); });
}
