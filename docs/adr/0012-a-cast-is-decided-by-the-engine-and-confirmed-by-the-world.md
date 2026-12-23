# A cast is decided by the engine and confirmed by the world

The engine decides whether a Crawler may cast (known Spell, Mana, cooldown, no Safe Room), but only the world knows whether the Spell finds anything to act on. So a cast has two steps: the engine takes the Mana, starts the cooldown and emits `CastSpell`; the adapter performs it and answers with `SpellResolved`. When nothing took hold, the engine gives Mana and cooldown back and the cast earns no rank experience. Checking for targets first and casting second would need a third message and could disagree with itself.

- `CastSpell` is always the last effect of its batch. The answer produces newer state while the batch is still being applied, so any update after it would show the client stale Mana.
- Spells that last (curtain, falling rocks, dome, vortex, hounds, moth) are entities that are never saved. They end with their time, with their caster leaving the level, and with the Floor being discarded, and no list of running Spells has to be kept in step.
- A Spell touches only monsters (`SpellTargets.isMonster`): never a Crawler, never anything owned. It needs an open line to what it hits, so nothing works through a wall. It changes no block except the lantern moth, which puts an invisible light into air and takes it away again.
