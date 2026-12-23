# Sponsor Crates are entities and Audience lines are asides

A **Sponsor Crate** is an entity, not a block. The blocks of a **Floor** are protected and belong to its plan; a crate must fall, glow in the colour of its **Sponsor** and vanish when opened, without ever changing the **Floor**. The engine knows it by the id of the entity and remembers whom it is for.

- Where it lands is decided by `CrateLanding` in the engine: ground the **Crawler** can walk to in a few steps, in a cell of the plan that is neither a **Boss** room nor a **Stairwell** room, in view if there is such a place. Walking there, not distance, is what keeps it out of the next room behind a wall.
- With no such place (in a **Safe Room**, a Boss room, a low corridor) the engine asks again every second until the crate has fallen. A **Milestone** is never lost.
- Only the server moves the crate. The game refuses to move such an entity on the client, which follows by interpolation.

The Host comments on the **Audience** often, and some of the other lines warn of a collapse. So a line whose topic starts with `audience.` is an aside: the engine holds it back for a while after any other line, and the **Host Banner** shows it only when nothing else waits, keeps only the newest and cuts it short for any other line.
