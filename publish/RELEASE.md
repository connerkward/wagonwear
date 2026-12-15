# Manual release checklist: wagonwear 0.5.0 (NeoForge 1.21.1)

Jar: `tradewind_wagons-1.21.1-neoforge-0.5.0.jar`, built from `build.gradle` (`version = '0.5.0'`) with JDK 21. Record its sha512 at build time: `shasum -a 512 build/libs/*.jar`.

## Before upload
1. Live-test sign-off from the owner (spec: publish only after it). Not recorded in the repo as of 2026-12-15.
2. Publish.json dry run: `python3 tools/publish/publish.py wagonwear-mod --dry-run` and `python3 tools/publish/export.py wagonwear-mod` (monorepo tools).
3. Build with host jars in `libs/` (`tools/fetch_hosts.sh` plus a hoofwear API jar), then `unzip -l <jar> | grep -E 'neoforge.mods.toml|logo.png'` and `unzip -p <jar> META-INF/MANIFEST.MF | grep Implementation-Version` must print 0.5.0 (the `${file.jarVersion}` in mods.toml is filled from it at load time).
4. Boot a lean server and client with only wagonwear, Icy's Better Horses and GeckoLib (+ Trotting Wagons); log clean.
5. Public repo `connerkward/wagonwear` exists (sanitized export, history squashed) and the listing links resolve.
6. Gallery shots in place (see the gallery shot list in the audit report).
7. Recheck slug: `GET https://api.modrinth.com/v2/project/wagonwear` must be 404.

## Modrinth (fields in `MODRINTH.md`)
1. Create the project: name, slug `wagonwear`, summary, categories, environment (required both), licence MIT, links, icon, description.
2. Create the version: jar, 0.5.0, beta, NeoForge, 1.21.1, dependencies, changelog.
3. Submit for review.

## CurseForge (fields in `CURSEFORGE.md`)
1. Create the project: name, slug, summary, category, licence, links, logo `icon-400.png`, description.
2. Upload the jar: 1.21.1, NeoForge, beta, relations, changelog. Wait for approval.

## After publish
1. Put the live page URLs in the README and these files.
2. Pin in the pack (pack-spec `mods` entry `{ "slug": "tradewind_wagons", "name": "Wagons and Carts for Icy's Better Horses", "version": "0.5.0" }`).

## Risks
- Required on both sides: it adds an entity and an item; a client without it cannot join.
- Icy's Better Horses is under its Bare Minimum License; Trotting Wagons is All Rights Reserved. Both are compile-only here and nothing of theirs is shipped; the default wheel is referenced by item id only. Keep the "not affiliated" line.
- The adapters reach into host internals (Trotting Wagons private speed fields; Icy's bound-horse rooting). Host updates can break them. Tested with Icy's 2.1.8, Trotting Wagons 21.0.2, GeckoLib 4.9.6.
- The title contains a third-party author's name ("Icy").
- Review queues can take days.
