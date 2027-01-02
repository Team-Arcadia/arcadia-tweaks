# Changelog

All notable changes to ArcadiaTweaks are documented here.

---

## [Unreleased]

### Performance

- **Botania: mana spreaders stop re-checking their aim for nothing** — every drop of mana received made a spreader fly a whole test burst again. It now keeps its answer while the lens, the aim, the path and the receiver are the same. 80 spreaders fed by 160 Endoflames: from 4.9 to 1.4 ms per tick, with the same mana at the same moment. Pinned to Botania Revived 3.0.11, server side only. Switch `[botania] reuse_burst_simulation`.
- **Botania: looking for a Flügel Tiara costs next to nothing** — each player's Curios were searched every tick, and most of the time went into naming the item to look for. 100 players, 25 of them with a tiara: from 0.64-0.98 to about 0.25 ms per tick. Flight comes and goes on the same tick. Switch `[botania] reuse_curio_keys`.
- **Botania: a big Corporea network no longer freezes the server when it loads** — every spark walked the whole network again. 400 sparks loading together: from 1.8 seconds to 9 ms, with the same network and the same requests. Switch `[botania] skip_repeated_corporea_walks`.
- **Botania: Bubbell, Exoflame and Munchdew skip the empty space around them** — about 4 to 5 times less work per flower, same blocks in the same order, same mana. Switch `[botania] skip_useless_flower_scans`.

### Fixed

- **Iron's Spells: a scroll without a spell no longer crashes the server** — melting one in an alchemist cauldron crashed the server, then again at each start. It now gives common ink; every other scroll gives the same ink as before. Server side only, players have nothing to update. Switch `[safety] ironsSpellsBlankScrollGuard`.
- **No patch can stop a server or a client from starting** — the two guards on the game itself (entity moves, client chunks) were mandatory: a change in NeoForge or in another mod could refuse the start. They are checked like the others and left out when the code is different.
- **A mod whose code changed is left alone as a whole** — part of a patch could still be applied. All of its Mixins are skipped together, with one warning instead of one per Mixin. A mod that is not installed is skipped without a word.

### Added

- **A patch that fails turns itself off** — the original code takes over, the log says it once with the error, and the patch stays off until the next start. Errors of the patched mod are never hidden.
- **The state of each patch** — one `Optimizations:` line in the log at start, and a line in the admin menu: active, off in the config, mod not installed, version not recognized, turned off after an error.

### Other changes

- The caches are emptied when the server stops, and keep nothing of its worlds or players.
- The Mixin that only logged a hello at start is gone.

### Performances

- **Botania : les répartiteurs de mana ne revérifient plus leur cible pour rien** — chaque goutte de mana reçue relançait une rafale d'essai complète. Le répartiteur garde maintenant sa réponse tant que la lentille, la visée, le trajet et le receveur sont les mêmes. 80 répartiteurs nourris par 160 Endoflammes : de 4,9 à 1,4 ms par tick, avec le même mana au même moment. Lié à Botania Revived 3.0.11, côté serveur seulement. Interrupteur `[botania] reuse_burst_simulation`.
- **Botania : chercher une tiare de Flügel ne coûte presque plus rien** — les Curios de chaque joueur étaient fouillés à chaque tick, et presque tout le temps passait à nommer l'objet cherché. 100 joueurs, dont 25 avec une tiare : de 0,64-0,98 à environ 0,25 ms par tick. Le vol arrive et s'en va au même tick. Interrupteur `[botania] reuse_curio_keys`.
- **Botania : un gros réseau Corporea ne fige plus le serveur quand il se charge** — chaque étincelle reparcourait tout le réseau. 400 étincelles chargées ensemble : de 1,8 seconde à 9 ms, avec le même réseau et les mêmes requêtes. Interrupteur `[botania] skip_repeated_corporea_walks`.
- **Botania : Bubbell, Exoflamme et Munchdew sautent le vide autour d'elles** — environ 4 à 5 fois moins de travail par fleur, mêmes blocs dans le même ordre, même mana. Interrupteur `[botania] skip_useless_flower_scans`.

### Correctifs

- **Iron's Spells : un parchemin sans sort ne fait plus planter le serveur** — en fondre un dans un chaudron d'alchimie faisait planter le serveur, puis encore à chaque démarrage. Il donne maintenant une encre commune ; tous les autres parchemins donnent la même encre qu'avant. Côté serveur seulement, les joueurs n'ont rien à mettre à jour. Interrupteur `[safety] ironsSpellsBlankScrollGuard`.
- **Aucun patch ne peut empêcher un serveur ou un client de démarrer** — les deux gardes posées sur le jeu lui-même (déplacements d'entités, chunks côté client) étaient obligatoires : un changement dans NeoForge ou dans un autre mod pouvait refuser le démarrage. Elles sont vérifiées comme les autres et laissées de côté quand le code est différent.
- **Un mod dont le code a changé est laissé tranquille en entier** — une partie d'un patch pouvait encore s'appliquer. Tous ses Mixins sont écartés ensemble, avec un seul avertissement au lieu d'un par Mixin. Un mod absent est ignoré sans un mot.

### Ajouts

- **Un patch qui échoue s'éteint tout seul** — le code d'origine prend le relais, le journal le dit une fois avec l'erreur, et le patch reste éteint jusqu'au prochain démarrage. Les erreurs du mod corrigé ne sont jamais cachées.
- **L'état de chaque patch** — une ligne `Optimizations:` dans le journal au démarrage, et une ligne dans le menu admin : actif, éteint par réglage, mod absent, version non reconnue, coupé après une erreur.

### Autres changements

- Les caches sont vidés à l'arrêt du serveur, et ne gardent rien de ses mondes ni de ses joueurs.
- Le Mixin qui ne faisait que dire bonjour dans le journal au démarrage a disparu.

## [0.3.3] - 2026-12-30

### Performance

- **Immersive Engineering: the world save no longer freezes a server with many mineral veins** — every autosave encoded all the veins of the world on the server thread, then copied the result. On a world with 2.4 million veins that took 2.2 to 2.8 seconds. The server thread now only copies the state (50 to 100 ms), and the encoding joins the compression and the write on NeoForge's IO worker. The file is the same byte for byte. Pinned to Immersive Engineering 12.4.2. Switch `[sparework] immersiveengineering_background_vein_save`.
- **Immersive Engineering: vein searches read the veins around the position** — each new chunk and each prospected column read every vein of the dimension (25 ms with 2.1 million veins, now 0.03 ms). Same veins, same order, same weights and same world generation. Switch `immersiveengineering_vein_index`.
- **FTB Quests: progress files are written away from the server thread** — turning the progress of a team into text and writing it to the disk stalled the tick. Same files, written in order; a quest reload and a stopping server wait for them. Pinned to FTB Quests 2101.1.42 and FTB Library 2101.1.41. Switch `ftbquests_background_progress_save`.

### Other changes

- These patches run on a dedicated server only. Players do not need to update, or to have the mod.
- If a background save fails, the previous file is untouched, the data is saved again, and the original code runs until the restart.
- When the server stops, the log says how many saves and searches used the new code, the longest time on the server thread, and whether one failed.

### Performances

- **Immersive Engineering : la sauvegarde du monde ne fige plus un serveur qui a beaucoup de gisements** — chaque sauvegarde automatique encodait tous les gisements du monde sur le thread du serveur, puis copiait le résultat. Sur un monde de 2,4 millions de gisements, cela prenait 2,2 à 2,8 secondes. Le thread du serveur ne fait plus que copier l'état (50 à 100 ms), et l'encodage rejoint la compression et l'écriture sur le thread d'écriture de NeoForge. Le fichier est le même octet pour octet. Lié à Immersive Engineering 12.4.2. Réglage `[sparework] immersiveengineering_background_vein_save`.
- **Immersive Engineering : les recherches lisent les gisements autour de la position** — chaque nouveau chunk et chaque colonne prospectée lisaient tous les gisements de la dimension (25 ms avec 2,1 millions de gisements, maintenant 0,03 ms). Mêmes gisements, même ordre, mêmes poids et même génération du monde. Réglage `immersiveengineering_vein_index`.
- **FTB Quests : les fichiers de progression sont écrits hors du thread du serveur** — mettre la progression d'une équipe en texte et l'écrire sur le disque bloquait le tick. Mêmes fichiers, écrits dans l'ordre ; un rechargement des quêtes et l'arrêt du serveur les attendent. Lié à FTB Quests 2101.1.42 et FTB Library 2101.1.41. Réglage `ftbquests_background_progress_save`.

### Autres changements

- Ces correctifs ne tournent que sur un serveur dédié. Les joueurs n'ont pas besoin de mettre à jour, ni d'avoir le mod.
- Si une sauvegarde en arrière-plan échoue, l'ancien fichier reste intact, les données sont sauvegardées à nouveau, et le code d'origine sert jusqu'au redémarrage.
- À l'arrêt du serveur, le log dit combien de sauvegardes et de recherches ont utilisé le nouveau code, le temps le plus long sur le thread du serveur, et si l'une a échoué.

---

## [0.3.2] - 2026-12-30

### Fixed

- **Refined Storage 2.0.10 to 2.0.15: the disk save cache works again** — since Refined Storage 2.0.10 the cache had switched itself off without a word, so every autosave encoded every storage disk of the world again on the server thread. Refined Storage added one method to its disk class, which only reads the "changed by" records, and the safety check refuses a class it does not know. It now accepts that method, only when its body is the plain read it is today; any other change still leaves Refined Storage alone. The saved data and the file format are the same.
- **The startup log says what is really applied** — the line of the Refined Storage module showed the config, so it said the cache was on while it was off. It now also lists the patches found in the running game, and a warning starts with `ENABLED BUT NOT APPLIED` when one is missing on a dedicated server.
- **Disk save cache: only used by the save of the world** — another mod that encodes disks with the same codec, as PlayerSync does when a player changes server, now always gets its own fresh copy, never the one kept for the next save.

### Performance

- **No more save that checks every disk at once** — the safety check used to encode all the cached disks again every 20th save, which made that save as long as without the cache. Each save now checks one disk out of 20, so every disk is still checked once every 20 saves. `storage_save_cache_verify_interval` keeps its meaning and its default.

### Other changes

- When the server stops, the log says how many disks were reused, encoded and checked, and whether a difference was found.
- A server on 0.3.2 accepts players on an older ArcadiaTweaks, or without it: the mod has no packet, no registry entry and no synchronized config. A test now fails if one is ever added.
- Built and tested against Refined Storage 2.0.15; the checks also pass with 2.0.9.
- GameTests: an item Refined Storage refuses to save, a disk replaced under the same identifier (as PlayerSync does), an encoding outside a save, and the list of applied patches.

### Correctifs

- **Refined Storage 2.0.10 à 2.0.15 : le cache de sauvegarde des disques fonctionne à nouveau** — depuis Refined Storage 2.0.10, le cache s'était coupé sans rien dire, donc chaque sauvegarde automatique réencodait tous les disques de stockage du monde sur le thread serveur. Refined Storage a ajouté une méthode à sa classe de disque, qui ne fait que lire les informations « modifié par », et le contrôle de sécurité refuse une classe qu'il ne connaît pas. Il accepte maintenant cette méthode, seulement quand son contenu est la simple lecture d'aujourd'hui ; tout autre changement laisse toujours Refined Storage tranquille. Les données sauvegardées et le format du fichier sont les mêmes.
- **Le log de démarrage dit ce qui est réellement appliqué** — la ligne du module Refined Storage affichait la configuration, donc elle disait le cache actif alors qu'il ne l'était pas. Elle liste maintenant aussi les correctifs trouvés dans le jeu lancé, et un avertissement commence par `ENABLED BUT NOT APPLIED` quand il en manque un sur un serveur dédié.
- **Cache de sauvegarde des disques : utilisé seulement par la sauvegarde du monde** — un autre mod qui encode des disques avec le même codec, comme PlayerSync quand un joueur change de serveur, reçoit maintenant toujours sa propre copie fraîche, jamais celle gardée pour la sauvegarde suivante.

### Performances

- **Plus de sauvegarde qui vérifie tous les disques d'un coup** — le contrôle de sécurité réencodait tous les disques en cache une sauvegarde sur 20, et cette sauvegarde durait aussi longtemps que sans le cache. Chaque sauvegarde vérifie maintenant un disque sur 20, donc chaque disque reste vérifié une fois toutes les 20 sauvegardes. `storage_save_cache_verify_interval` garde son sens et sa valeur par défaut.

### Autres changements

- À l'arrêt du serveur, le log dit combien de disques ont été réutilisés, encodés et vérifiés, et si une différence a été trouvée.
- Un serveur en 0.3.2 accepte les joueurs qui ont un ArcadiaTweaks plus ancien, ou qui ne l'ont pas : le mod n'a aucun paquet, aucune entrée de registre et aucune configuration synchronisée. Un test échoue désormais si l'un d'eux est ajouté.
- Compilé et testé avec Refined Storage 2.0.15 ; les contrôles passent aussi avec la 2.0.9.
- GameTests : un objet que Refined Storage refuse de sauvegarder, un disque remplacé sous le même identifiant (comme le fait PlayerSync), un encodage hors sauvegarde, et la liste des correctifs appliqués.

---

## [0.3.1] - 2026-11-06

### Fixed

- **Macaw's Doors: a double garage door no longer crashes the client** — clicking a garage door next to another one, in a chunk Bobby shows from its cache before the server has sent it, crashed the client with a `StackOverflowError` in `GarageDoor.toggleDoor` (2026-11-06): Bobby's chunks refuse every block write, so the two doors called each other without end. A door whose write was refused no longer toggles its neighbours; when writes go through, every call is unchanged. Players get the fix with the client jar. Pinned to Macaw's Doors 1.1.5, switch `[safety] macawsGarageDoorGuard`.
- **Macaw's Doors: closing a garage door above the void no longer freezes the game** — the fill below a closing door went on past the bottom of the world for about four billion positions, on the server as on the client, long enough for the watchdog to stop a server. It now stops at the bottom of the world. Found while fixing the crash above, not seen on the live servers. Same pin and switch.

### Performance

- **New `sparework` module: work the pack repeats for nothing, skipped with the same results** — found with Spark on the live servers. Same answers at the same moments, dedicated server only, one kill switch per patch under `[sparework]` and the whole module under `[modules] sparework`. The times below are per call, measured on a copy of the server pack.
- **FastSuite: no thread pool for a recipe type without parallel recipes** — FastSuite only parallelizes vanilla recipe classes, so every lookup of a mod's recipe type (all of Create's) submitted a task to stream an empty list, and the server thread waited for it. The lookup now goes straight to the serial recipes (30 µs to 3 µs for a lookup without a match on `create:milling`). Pinned to FastSuite 6.0.7. Switch `fastsuite_skip_empty_parallel_lookup`.
- **Simply Swords: a read of a chest slot no longer allocates a stack** — Simply Swords hooks `unpackLootTable`, which vanilla calls on every read of a chest slot, and each call created a deque and a thread local entry for its pity loot, then removed them. The deque stays on the server thread (80 ns to 10 ns per read). The pairing of nested calls is kept, so chests roll their pity loot as before. Pinned to Simply Swords 1.70.2. Switch `simplyswords_reuse_pity_stack`.
- **Structure lookups read a loaded chunk directly** — Twilight Forest looks up structures for every natural spawn, in every dimension, and vanilla asks the chunk system for an older status of the chunk, which adds a ticket and returns a wrapper around the same chunk. A fully loaded chunk is now read directly (350 ns to 200 ns per lookup). Any other chunk, any other thread and world generation go through the original call. Switch `structure_lookup_uses_loaded_chunk`.
- **Crabber's Delight: the tackle box search is skipped when it can only find nothing** — every player tick read the 343 positions around the player, which scales with the player count. The search is skipped when the loaded chunks hold no tackle box and the reads would change nothing (15 µs to 300 ns with nothing around, 2 µs with chests around). A tackle box, a pending, removed or missing block entity, or a chunk that is not loaded runs the original search. Pinned to Crabber's Delight 1.3.1. Switch `crabbersdelight_skip_empty_tackle_box_search`.
- **CosmeticArmours: the two new chains are gated** — `ThreadAdvProdProcedure` and `ClothAdvProdProcedure` of CosmeticArmours 1.6 test 16 items each, every player tick. They now go through the item presence gate like the 15 others.

### Other changes

- Built and tested against the jars of the production pack: CosmeticWeapons 1.2.0.1, CosmeticArmours 1.6.0.1, and FastSuite, Crabber's Delight, Placebo and Farmer's Delight in the dev runs.
- New admin menu row "Spare work" with the module switch and the four patches.
- The startup log says whether each patch is applied (`[sparework] ... patches applied: fastsuite=true ...`).
- GameTests: differential tests for each patch, and a way to run them on a copy of the server pack (`-Darcadia.packTests=true`).

### Correctifs

- **Macaw's Doors : une porte de garage double ne fait plus crasher le client** — cliquer sur une porte de garage à côté d'une autre, dans un chunk que Bobby affiche depuis son cache avant que le serveur l'ait envoyé, faisait crasher le client avec un `StackOverflowError` dans `GarageDoor.toggleDoor` (2026-11-06) : les chunks de Bobby refusent toute écriture de bloc, donc les deux portes s'appelaient sans fin. Une porte dont l'écriture est refusée ne bascule plus ses voisines ; quand les écritures passent, chaque appel reste identique. Les joueurs reçoivent le correctif avec le jar client. Lié à Macaw's Doors 1.1.5, interrupteur `[safety] macawsGarageDoorGuard`.
- **Macaw's Doors : fermer une porte de garage au-dessus du vide ne gèle plus le jeu** — le remplissage sous une porte qui se ferme continuait sous le bas du monde sur environ quatre milliards de positions, côté serveur comme côté client, assez longtemps pour que le watchdog arrête un serveur. Il s'arrête maintenant en bas du monde. Trouvé en corrigeant le crash ci-dessus, pas observé sur les serveurs en production. Même liaison et même interrupteur.

### Performances

- **Nouveau module `sparework` : le travail que le pack répète pour rien, sauté avec les mêmes résultats** — repéré avec Spark sur les serveurs en production. Mêmes réponses aux mêmes moments, serveur dédié uniquement, un interrupteur par patch dans `[sparework]` et le module entier dans `[modules] sparework`. Les temps ci-dessous sont par appel, mesurés sur une copie du pack serveur.
- **FastSuite : plus de pool de threads pour un type de recette sans recette parallèle** — FastSuite ne parallélise que les classes de recettes vanilla, donc chaque recherche sur un type de recette d'un mod (tous ceux de Create) soumettait une tâche pour parcourir une liste vide, et le thread du serveur l'attendait. La recherche va maintenant directement aux recettes en série (30 µs à 3 µs pour une recherche sans résultat sur `create:milling`). Lié à FastSuite 6.0.7. Interrupteur `fastsuite_skip_empty_parallel_lookup`.
- **Simply Swords : la lecture d'un emplacement de coffre n'alloue plus de pile** — Simply Swords se branche sur `unpackLootTable`, que vanilla appelle à chaque lecture d'un emplacement de coffre, et chaque appel créait une deque et une entrée de thread local pour son butin de pitié, puis les retirait. La deque reste sur le thread du serveur (80 ns à 10 ns par lecture). L'appariement des appels imbriqués est conservé, donc les coffres tirent leur butin de pitié comme avant. Lié à Simply Swords 1.70.2. Interrupteur `simplyswords_reuse_pity_stack`.
- **Les recherches de structures lisent directement un chunk chargé** — Twilight Forest cherche les structures à chaque apparition naturelle, dans toutes les dimensions, et vanilla demande au système de chunks un statut plus ancien du chunk, ce qui ajoute un ticket et renvoie une enveloppe autour du même chunk. Un chunk entièrement chargé est maintenant lu directement (350 ns à 200 ns par recherche). Tout autre chunk, tout autre thread et la génération du monde passent par l'appel d'origine. Interrupteur `structure_lookup_uses_loaded_chunk`.
- **Crabber's Delight : la recherche de boîte à pêche est sautée quand elle ne peut rien trouver** — chaque tick joueur lisait les 343 positions autour du joueur, un coût proportionnel au nombre de joueurs. La recherche est sautée quand les chunks chargés ne contiennent aucune boîte à pêche et que les lectures ne changeraient rien (15 µs à 300 ns sans rien autour, 2 µs avec des coffres autour). Une boîte à pêche, une entité de bloc en attente, supprimée ou manquante, ou un chunk non chargé exécute la recherche d'origine. Lié à Crabber's Delight 1.3.1. Interrupteur `crabbersdelight_skip_empty_tackle_box_search`.
- **CosmeticArmours : les deux nouvelles chaînes passent par le filtre** — `ThreadAdvProdProcedure` et `ClothAdvProdProcedure` de CosmeticArmours 1.6 testent 16 objets chacune, à chaque tick joueur. Elles passent maintenant par le filtre de présence, comme les 15 autres.

### Autres changements

- Compilé et testé avec les jars du pack de production : CosmeticWeapons 1.2.0.1, CosmeticArmours 1.6.0.1, et FastSuite, Crabber's Delight, Placebo et Farmer's Delight dans les exécutions de dev.
- Nouvelle ligne « Spare work » dans le menu d'administration, avec l'interrupteur du module et les quatre patchs.
- Le log de démarrage indique si chaque patch est appliqué (`[sparework] ... patches applied: fastsuite=true ...`).
- GameTests : des tests différentiels pour chaque patch, et un moyen de les lancer sur une copie du pack serveur (`-Darcadia.packTests=true`).

---

## [0.3.0] - 2026-11-05

### Performance

- **Refined Storage: autocrafting calculations no longer copy the whole network (A1)** — `CraftingState.of` copies every resource of the network before each autocrafting calculation, and Refined Storage runs at least two calculations (one more per extra pattern of the item) each time an exporter, interface or constructor with an autocrafting upgrade asks for an item it cannot find and cannot craft, on every work cycle and for every filter. On a network of thousands of resources that copy was most of the cost. Calculations that run on the server thread now read the network directly through a read-only view; nothing can change the network while they run, so the results are the same. Crafting previews, which run on Refined Storage's own threads, keep the copy. Bench `refinedstorage_autocraft` (16 exporters with 3 speed upgrades and an autocrafting upgrade, 9 missing patterned filters each, 3549 resources): 22.7 ms to 0.29 ms per tick. A differential GameTest compares 3600 task plans, previews and craftable amounts over 5 random pattern graphs (alternatives, byproducts, cycles): all equal with A1 off and on. Kill switch `[refinedstorage] autocrafting_live_storage_view_enabled`.
- **Refined Storage: idle importers, exporters and refused crafting steps try less often (B1 to B3)** — an importer, an exporter or a processing step of a running autocrafting task whose attempts move nothing (empty source, full destination, missing item, busy or locked machine) tried again on every work cycle, which is every tick with speed upgrades, and each attempt simulates extractions and insertions through the network and the neighbouring inventory. Such a node now waits 2 ticks, then 4, 8... up to `idle_backoff_max_ticks` (10 by default, a little less per node so idle nodes do not all retry on the same tick), and is back to every cycle at the first transfer. It is still tried at least once per maximum, its energy use is unchanged, and any change of filters, upgrades, facing or network brings it back to every cycle. A node whose own cycle is already that slow (no speed upgrades) is never slowed down. Bench `refinedstorage_idle_io` (24 exporters with missing filters, 24 exporters into full chests, 24 importers on empty chests, 12 tasks waiting for a full machine, 4 speed upgrades each): 5.06 ms to 0.72 ms per tick (p95 7.3 ms to 2.7 ms), same results; the busy bench loop moves the same 460 items per phase with and without. GameTests: after an idle period the first item moves within 10 ticks (1 tick in plain Refined Storage), and the backoff is engaged beforehand. Kill switches `[refinedstorage] importer_idle_backoff_enabled`, `exporter_idle_backoff_enabled`, `autocrafting_sink_backoff_enabled`.

### Other changes

- With every 0.3.0 patch, the `refinedstorage_autocraft` bench goes from 20.9 ms to 0.16 ms per tick.
- New admin menu row "Refined Storage IO" with B1 to B3 and the maximum.
- The startup log now says whether A1 and B1 to B3 are applied (`patches applied: A1=true ...`): their target classes are loaded at server start, so a patch that no longer fits a Refined Storage version shows at once instead of the first time a node uses it.
- Bench: two new scenarios (`refinedstorage_autocraft`, `refinedstorage_idle_io`), each filter's last result recorded per phase, and `-PbenchJfr=<file.jfr>` records a Java Flight Recorder profile of a run.
- This release also carries the 0.2.2 client crash fixes, which were handed out as a jar but never published.

### Performances

- **Refined Storage : les calculs d'autocrafting ne copient plus tout le réseau (A1)** — `CraftingState.of` copie chaque ressource du réseau avant chaque calcul d'autocrafting, et Refined Storage lance au moins deux calculs (un de plus par pattern supplémentaire de l'objet) chaque fois qu'un exporter, une interface ou un constructeur avec upgrade d'autocrafting demande un objet qu'il ne trouve pas et ne peut pas crafter, à chaque cycle de travail et pour chaque filtre. Sur un réseau de milliers d'objets, cette copie faisait l'essentiel du coût. Les calculs qui tournent sur le thread serveur lisent maintenant le réseau directement, par une vue en lecture seule ; rien ne peut modifier le réseau pendant qu'ils tournent, les résultats sont donc les mêmes. Les aperçus de craft, calculés sur les threads de Refined Storage, gardent la copie. Banc `refinedstorage_autocraft` (16 exporters avec 3 upgrades de vitesse et une upgrade d'autocrafting, 9 filtres à pattern manquants chacun, 3549 ressources) : 22,7 ms à 0,29 ms par tick. Un GameTest différentiel compare 3600 plans de tâche, aperçus et quantités craftables sur 5 graphes de patterns aléatoires (alternatives, sous-produits, cycles) : tous égaux avec A1 coupé ou actif. Interrupteur `[refinedstorage] autocrafting_live_storage_view_enabled`.
- **Refined Storage : les importers, exporters et étapes de craft refusées inactifs réessaient moins souvent (B1 à B3)** — un importer, un exporter ou une étape de traitement d'une tâche d'autocrafting en cours dont les essais ne déplacent rien (source vide, destination pleine, objet absent, machine occupée ou verrouillée) réessayait à chaque cycle de travail, donc à chaque tick avec des upgrades de vitesse, et chaque essai simule des extractions et insertions dans le réseau et l'inventaire voisin. Un tel nœud attend maintenant 2 ticks, puis 4, 8... jusqu'à `idle_backoff_max_ticks` (10 par défaut, un peu moins selon le nœud pour que les nœuds inactifs ne réessaient pas tous au même tick), et revient à chaque cycle au premier transfert. Il est quand même essayé au moins une fois par maximum, sa consommation d'énergie ne change pas, et tout changement de filtres, d'upgrades, d'orientation ou de réseau le ramène à chaque cycle. Un nœud dont le cycle est déjà aussi lent (sans upgrade de vitesse) n'est jamais ralenti. Banc `refinedstorage_idle_io` (24 exporters à filtres manquants, 24 exporters vers des coffres pleins, 24 importers sur des coffres vides, 12 tâches qui attendent une machine pleine, 4 upgrades de vitesse chacun) : 5,06 ms à 0,72 ms par tick (p95 7,3 ms à 2,7 ms), mêmes résultats ; la boucle active du banc déplace les mêmes 460 objets par phase avec et sans. GameTests : après une période d'attente, le premier objet bouge en moins de 10 ticks (1 tick dans Refined Storage normal), et le ralentissement est bien engagé avant. Interrupteurs `[refinedstorage] importer_idle_backoff_enabled`, `exporter_idle_backoff_enabled`, `autocrafting_sink_backoff_enabled`.

### Autres changements

- Avec tous les patchs de la 0.3.0, le banc `refinedstorage_autocraft` passe de 20,9 ms à 0,16 ms par tick.
- Nouvelle ligne « Refined Storage IO » dans le menu d'administration, avec B1 à B3 et le maximum.
- Le log de démarrage indique maintenant si A1 et B1 à B3 sont appliqués (`patches applied: A1=true ...`) : leurs classes cibles sont chargées au démarrage du serveur, donc un patch qui ne correspond plus à une version de Refined Storage se voit tout de suite, et pas la première fois qu'un nœud l'utilise.
- Banc : deux nouveaux scénarios (`refinedstorage_autocraft`, `refinedstorage_idle_io`), le dernier résultat de chaque filtre relevé à chaque phase, et `-PbenchJfr=<fichier.jfr>` enregistre un profil Java Flight Recorder d'une exécution.
- Cette version contient aussi les correctifs de crash client de la 0.2.2, distribuée en jar mais jamais publiée.

---

## [0.2.2] - 2026-11-03

### Fixed

- **Copycats+: client crash while building chunk meshes** — `MultiStateCopycatBlockEntity.invalidate()` empties the copycat's material storage, and Create calls it from `setRemoved()`, which runs whenever a chunk is unloaded or resent by the server. Sodium builds chunk meshes on worker threads from a copy of the section that keeps the same block entity objects, so a mesh task started just before the removal still reads that copycat; with its storage empty, `getMaterialItem(property)` returned null and `IMultiStateCopycatBlockEntity.isCTEnabled()` threw a `NullPointerException` ("Encountered exception while building chunk meshes", `copycats:copycat_slab`, two client crashes on 2026-11-02). The storage is now kept on removal; the chunk drops the block entity anyway. New module `copycats`, applied only when Copycats+ is installed and its `invalidate()` still clears the storage. Kill switch `[safety] copycatsKeepMaterialsOnRemove`.
- **Client: block entity maps of client chunks changed from another thread** — on a client, `Level.getBlockEntity` has no thread check (the server returns null to other threads), so a call from any thread reaches `LevelChunk.getBlockEntity` with `IMMEDIATE` creation and can remove, promote or create a block entity in the chunk's maps, which are not thread-safe. When that happened while the render thread did the same (Sodium cloning a section, NeoForge refreshing model data), the client crashed with a `ConcurrentModificationException` in `LevelChunk.updateBlockEntityTicker` or an `ArrayIndexOutOfBoundsException` in `Object2ObjectOpenHashMap.rehash` (four client crashes on 2026-11-03). For a chunk the client level holds, a call from another thread now only reads what is already in the map, and `setBlockEntity` / `removeBlockEntity` from another thread run on the render thread. The mod making those calls could not be identified from the crash reports, which only show the render thread; the first five calls are logged with their stack trace so it can be found. Kill switch `[safety] clientBlockEntityThreadGuard`, read from each player's own config.

### Correctifs

- **Copycats+ : crash du client pendant la construction des meshes de chunks** — `MultiStateCopycatBlockEntity.invalidate()` vide le stockage des matériaux du copycat, et Create l'appelle depuis `setRemoved()`, qui s'exécute dès qu'un chunk est déchargé ou renvoyé par le serveur. Sodium construit les meshes de chunks sur des threads de travail à partir d'une copie de la section qui garde les mêmes objets block entity : une tâche de mesh lancée juste avant le retrait lit donc encore ce copycat ; avec un stockage vide, `getMaterialItem(property)` renvoyait null et `IMultiStateCopycatBlockEntity.isCTEnabled()` levait une `NullPointerException` (« Encountered exception while building chunk meshes », `copycats:copycat_slab`, deux crashs client le 2026-11-02). Le stockage est maintenant conservé au retrait ; le chunk abandonne le block entity de toute façon. Nouveau module `copycats`, appliqué seulement si Copycats+ est installé et que son `invalidate()` vide toujours le stockage. Interrupteur `[safety] copycatsKeepMaterialsOnRemove`.
- **Client : tables de block entities des chunks client modifiées depuis un autre thread** — côté client, `Level.getBlockEntity` ne vérifie pas le thread (le serveur renvoie null aux autres threads) : un appel depuis n'importe quel thread arrive dans `LevelChunk.getBlockEntity` en création `IMMEDIATE` et peut retirer, promouvoir ou créer un block entity dans les tables du chunk, qui ne sont pas thread-safe. Quand cela arrivait pendant que le thread de rendu faisait de même (Sodium qui copie une section, NeoForge qui rafraîchit les model data), le client crashait avec une `ConcurrentModificationException` dans `LevelChunk.updateBlockEntityTicker` ou une `ArrayIndexOutOfBoundsException` dans `Object2ObjectOpenHashMap.rehash` (quatre crashs client le 2026-11-03). Pour un chunk que le monde client possède, un appel depuis un autre thread ne fait plus que lire ce qui est déjà dans la table, et `setBlockEntity` / `removeBlockEntity` depuis un autre thread s'exécutent sur le thread de rendu. Le mod à l'origine de ces appels n'a pas pu être identifié depuis les rapports de crash, qui ne montrent que le thread de rendu ; les cinq premiers appels sont journalisés avec leur pile d'appels pour le retrouver. Interrupteur `[safety] clientBlockEntityThreadGuard`, lu dans la config de chaque joueur.

---

## [0.2.1] - 2026-11-01

### Fixed

- **Simply Swords: server crash in the gloam stain purge (Arcadia bug #328)** — `GloamStainManager.purgeOrphans` walks every entity of the level and discarded orphan gloam stain visuals during that walk. Each discard removes the entity from the level's entity index, the map the walk is reading; once enough entities go, the map shrinks and the walk reads past its table (`ArrayIndexOutOfBoundsException` in `Int2ObjectLinkedOpenHashMap`) and the server crashes. Server1 crashed this way when a player was teleported into a dungeon: their chunks stayed loaded but stopped ticking, so their stains outlived their own tick and the purge removed them all at once. The stains are now collected during the walk and discarded right after it, in the same tick. Reproduced on a test server with 400 orphan stains (crash with 0.2.0, all 400 removed and no crash with 0.2.1). Kill switch `[safety] gloamStainPurgeDeferredDiscard`.

### Correctifs

- **Simply Swords : crash du serveur pendant la purge des taches de Gloam (bug Arcadia #328)** — `GloamStainManager.purgeOrphans` parcourt toutes les entités du monde et supprimait les visuels de taches de Gloam orphelins pendant ce parcours. Chaque suppression retire l'entité de l'index des entités du monde, la table que le parcours est en train de lire ; une fois assez d'entités retirées, la table rétrécit, le parcours lit au-delà (`ArrayIndexOutOfBoundsException` dans `Int2ObjectLinkedOpenHashMap`) et le serveur crashe. Server1 a crashé ainsi quand un joueur a été téléporté dans un donjon : ses chunks restaient chargés mais ne tournaient plus, ses taches survivaient donc à leur propre tick et la purge les retirait toutes d'un coup. Les taches sont maintenant relevées pendant le parcours et supprimées juste après, dans le même tick. Reproduit sur un serveur de test avec 400 taches orphelines (crash en 0.2.0, les 400 retirées sans crash en 0.2.1). Interrupteur `[safety] gloamStainPurgeDeferredDiscard`.

---

## [0.2.0] - 2026-10-26

### Fixed

- **Refined Storage: activeness changes applied up to 19 s late** — The S1 activeness coalescing only called `updateActiveness` every 20 ticks, but Refined Storage 2.0.9 debounces changes with a counter that only moves on calls, so every change after the first one (power back, redstone mode switched) waited up to about 380 ticks instead of 19 before importers and exporters reacted. The counter now advances by the ticks that were skipped, so a change lands at most `interval - 1` ticks away from plain Refined Storage. Measured in a GameTest: delays of 6 to 20 ticks with the fix, 386 ticks before it.
- **Simply Swords: no more free Runic Tablets (Arcadia bug #321)** — A unique weapon without the `simplyswords:awakening` component (weapons from before the awakening system, or handed out as a plain item by lootboxes, quests and commands) counts as level 8, and the Runic Forge turned those 8 implicit levels into 8 real Runic Tablets. The implicit level is now stored on the weapon as a lock the first time it enters the forge: the forge gives no tablet for it, the weapon keeps its power, its gems can still be changed, and the tablet slots covered by the lock refuse tablets. Weapons awakened with real tablets are untouched. Kill switch `[safety] runicForgeImplicitLevelLock`.
- **Waystones: "Visible to Team" follows FTB Teams** — Waystones resolved TEAM visibility from the vanilla scoreboard team, which the Arcadia tab list uses to sort players by rank, so every player of the same rank saw everyone else's team waystones. A TEAM waystone is now offered only to its owner and to the owner's FTB Teams party (allies excluded, fail closed while FTB Teams is not loaded). Kill switches `[modules] waystones` and `[waystones] team_visibility_uses_ftb_teams`.
- **Server freeze from runaway entity movement** — An entity whose velocity grew to absurd values (seen on Aether mobs, up to 1e20 blocks per tick) made `Entity.move` walk millions of blocks in the collision search and the watchdog killed the server. A movement that is NaN, infinite or above the limit on one axis now resets the entity's velocity and skips the move, with one rate-limited warning. Dedicated servers only, kill switch `[safety] entityMoveGuard`, limit `entityMoveGuardLimit` (100 blocks per tick).
- **The BotanyPots module switch did nothing** — `[modules] botany = false` left every BotanyPots strategy running. Each strategy now also requires the module switch, like the other modules.

### Performance

- **CosmeticWeapons and CosmeticArmours: item presence gate** — The 15 advancement procedures that test several items every player tick called `Inventory.contains` once per item, and every call scanned the inventory, Curios and Accessories. After the first lookup of a call, items that are not in the inventory are now answered without a new scan. Same answers and same advancements (822 placements, near misses and 500 random inventories compared with the gate on and off). Bench: 434 to 100 microseconds per player tick for the 26 procedures. A startup audit turns the gate off if an unknown Mixin hooks `Inventory.contains` or the ItemStack comparison. New module `cosmetic`, switch `[cosmetic] contains_presence_gate`.
- **Accessories: `contains` fast path and lighter entity tick** — Accessories' extension of `Inventory.contains(ItemStack)` can never match (its predicate tests `isEmpty()`), yet it scanned every accessory slot on each call; the scan is now skipped while every state-changing call is kept in order (1.6 to 0.5-0.7 microseconds per call). The per-entity Accessories tick allocates about 45% less (3976 to 2360 bytes per player tick). Both are pinned to Accessories 1.1.0-beta.54 by bytecode fingerprints and switch themselves off on any other build. New module `accessories`, switches `[accessories] contains_fast_path` and `tick_allocation_trimmed`.
- **Refined Storage: faster autosave** — Every autosave re-encoded every storage disk of the world as soon as one disk changed. Disks unchanged since the last save now reuse their encoded form (200 disks with 5% changed: 95 to 8 ms per save in the bench). Saved data is byte-identical with the cache on and off; every 20th save re-encodes and compares, and any difference turns the cache off for the session. Switches `storage_save_cache_enabled`, `storage_save_cache_verify_interval`.
- **Refined Storage: single component lookup and quieter debug log** — One hash lookup instead of two per network component access, and the "External storage has changed" and transmitter retry lines no longer flood `debug.log` from the tick loop. Switches `single_component_lookup_enabled`, `quiet_hot_debug_logs_enabled`.

### Changed

- **One published jar** — `arcadiatweaks-0.2.0.jar` carries every module; the single-module jars stay available as Gradle tasks for internal testing only.
- **Admin menu** — `/arcadia_tweaks gui` (renamed from `/arcadiatweaks gui`, `admin` stays an alias) is now a paged 9x6 menu: one row per module with its switch first, a safety guards row, the default value in every tooltip, and a two-click "Recommended defaults" reset.
- **Defaults** — Every optimization proven identical by the tests is on by default; BotanyPots A2 (light flag downgrade) stays off because it changes neighbour updates.
- **Built against the current Arcadia modpack** — Target mod versions in `gradle.properties` match the jars the modpack runs, so a plain `./gradlew build` works.
- **Cleaner logs** — The unused `refmap` entry is gone from every Mixin config (six warnings less on each start).
- **Tests** — 83 JUnit tests and 39 GameTests, including the real Runic Forge, FTB Teams parties, a Refined Storage network and its save, and Cosmetic and Accessories differential tests (patch on against patch off). A GameTest drives the admin menu with a FakePlayer.
- **Documentation** — README (English and French) lists every module, the `[safety]` section and the test commands; this changelog was added. Curveo added to the authors.

### Correctifs

- **Refined Storage : changements d'activité appliqués jusqu'à 19 s en retard** — La fusion S1 des vérifications d'activité n'appelait `updateActiveness` que toutes les 20 ticks, alors que Refined Storage 2.0.9 temporise les changements avec un compteur qui n'avance qu'à chaque appel : chaque changement après le premier (retour du courant, mode redstone modifié) attendait jusqu'à environ 380 ticks au lieu de 19 avant que les importeurs et exportateurs réagissent. Le compteur avance maintenant des ticks sautés, donc un changement arrive au plus `interval - 1` ticks de Refined Storage normal. Mesuré en GameTest : 6 à 20 ticks avec le correctif, 386 ticks avant.
- **Simply Swords : plus de Runic Tablets gratuites (bug Arcadia #321)** — Une arme unique sans le composant `simplyswords:awakening` (armes d'avant le système d'éveil, ou données comme simple objet par les lootboxes, les quêtes et les commandes) compte comme niveau 8, et la Runic Forge transformait ces 8 niveaux implicites en 8 vraies Runic Tablets. Le niveau implicite est maintenant enregistré sur l'arme comme un verrou la première fois qu'elle entre dans la forge : la forge ne donne aucune tablette pour lui, l'arme garde sa puissance, ses gemmes peuvent toujours être changées, et les emplacements couverts par le verrou refusent les tablettes. Les armes éveillées avec de vraies tablettes ne changent pas. Interrupteur `[safety] runicForgeImplicitLevelLock`.
- **Waystones : « Visible to Team » suit FTB Teams** — Waystones déterminait la visibilité TEAM à partir de l'équipe du scoreboard vanilla, que la tab list d'Arcadia utilise pour trier les joueurs par grade : tous les joueurs d'un même grade voyaient les waystones d'équipe des autres. Une waystone TEAM n'est maintenant proposée qu'à son propriétaire et à la partie FTB Teams du propriétaire (alliés exclus, rien n'est proposé tant que FTB Teams n'est pas chargé). Interrupteurs `[modules] waystones` et `[waystones] team_visibility_uses_ftb_teams`.
- **Gel du serveur par un mouvement d'entité incontrôlé** — Une entité dont la vitesse grimpait à des valeurs absurdes (vu sur des mobs de l'Aether, jusqu'à 1e20 blocs par tick) faisait parcourir des millions de blocs à `Entity.move` pendant la recherche de collisions, et le watchdog tuait le serveur. Un mouvement NaN, infini ou au-delà de la limite sur un axe remet maintenant la vitesse de l'entité à zéro et saute le déplacement, avec un avertissement limité dans le temps. Serveurs dédiés uniquement, interrupteur `[safety] entityMoveGuard`, limite `entityMoveGuardLimit` (100 blocs par tick).
- **L'interrupteur du module BotanyPots ne faisait rien** — `[modules] botany = false` laissait tourner toutes les stratégies BotanyPots. Chaque stratégie exige maintenant aussi l'interrupteur du module, comme les autres modules.

### Performance

- **CosmeticWeapons et CosmeticArmours : filtre de présence des objets** — Les 15 procédures de progrès qui testent plusieurs objets à chaque tick joueur appelaient `Inventory.contains` une fois par objet, et chaque appel parcourait l'inventaire, Curios et Accessories. Après la première recherche d'un appel, les objets absents de l'inventaire obtiennent maintenant leur réponse sans nouveau parcours. Mêmes réponses et mêmes progrès (822 placements, quasi-correspondances et 500 inventaires aléatoires comparés filtre activé et désactivé). Banc : 434 à 100 microsecondes par tick joueur pour les 26 procédures. Un audit au démarrage coupe le filtre si un Mixin inconnu modifie `Inventory.contains` ou la comparaison d'ItemStack. Nouveau module `cosmetic`, interrupteur `[cosmetic] contains_presence_gate`.
- **Accessories : raccourci de `contains` et tick d'entité allégé** — L'extension d'Accessories pour `Inventory.contains(ItemStack)` ne peut jamais correspondre (son prédicat teste `isEmpty()`), mais elle parcourait chaque emplacement d'accessoire à chaque appel ; ce parcours est maintenant sauté en gardant, dans l'ordre, chaque appel qui modifie un état (1,6 à 0,5-0,7 microseconde par appel). Le tick Accessories de chaque entité alloue environ 45 % de moins (3976 à 2360 octets par tick joueur). Les deux sont liés à Accessories 1.1.0-beta.54 par des empreintes de bytecode et se coupent seuls sur toute autre version. Nouveau module `accessories`, interrupteurs `[accessories] contains_fast_path` et `tick_allocation_trimmed`.
- **Refined Storage : sauvegarde automatique plus rapide** — Chaque sauvegarde automatique réencodait tous les disques de stockage du monde dès qu'un seul disque avait changé. Les disques inchangés depuis la dernière sauvegarde réutilisent maintenant leur forme encodée (200 disques dont 5 % modifiés : 95 à 8 ms par sauvegarde au banc). Les données sauvegardées sont identiques octet pour octet avec et sans le cache ; une sauvegarde sur 20 réencode et compare, et toute différence coupe le cache pour la session. Interrupteurs `storage_save_cache_enabled`, `storage_save_cache_verify_interval`.
- **Refined Storage : une seule recherche de composant et log debug allégé** — Une seule recherche dans la table au lieu de deux pour chaque accès à un composant du réseau, et les lignes « External storage has changed » et de nouvel essai des transmetteurs n'inondent plus `debug.log` depuis la boucle de tick. Interrupteurs `single_component_lookup_enabled`, `quiet_hot_debug_logs_enabled`.

### Modifications

- **Un seul jar publié** — `arcadiatweaks-0.2.0.jar` contient tous les modules ; les jars à module unique restent disponibles comme tâches Gradle pour les tests internes uniquement.
- **Menu d'administration** — `/arcadia_tweaks gui` (renommé depuis `/arcadiatweaks gui`, `admin` reste un alias) est maintenant un menu 9x6 en pages : une ligne par module avec son interrupteur en premier, une ligne de gardes-fous, la valeur par défaut dans chaque info-bulle, et un bouton « Réglages recommandés » à deux clics.
- **Valeurs par défaut** — Toute optimisation prouvée identique par les tests est activée par défaut ; BotanyPots A2 (rétrogradation des drapeaux de lumière) reste désactivée car elle change les mises à jour des blocs voisins.
- **Compilé contre le modpack Arcadia actuel** — Les versions des mods ciblés dans `gradle.properties` correspondent aux jars du modpack : un simple `./gradlew build` fonctionne.
- **Logs plus propres** — L'entrée `refmap` inutile a disparu de chaque config Mixin (six avertissements de moins à chaque démarrage).
- **Tests** — 83 tests JUnit et 39 GameTests, dont la vraie Runic Forge, les parties FTB Teams, un réseau Refined Storage et sa sauvegarde, et des tests comparatifs Cosmetic et Accessories (patch activé contre patch désactivé). Un GameTest manipule le menu d'administration avec un FakePlayer.
- **Documentation** — Le README (anglais et français) liste chaque module, la section `[safety]` et les commandes de test ; ce changelog a été ajouté. Curveo ajouté aux auteurs.

---

## [0.1.1] - 2026-05-18

### Added

- **Refined Storage module** — Coalesced network node and transmitter activeness checks.
- **Mekanism module** — Backoff for idle transmitter pull scans, network emit scans and Logistical Transporter idle path recalculations, plus an optional client-side safe rendering path for colored Logistical Transporters with a model cache guard.
- **Jar variants** — `all`, `botany`, `refinedstorage` and `mekanism`; the admin GUI command follows the selected variant.
- **Structural Mixin checks** — A changed target skips only the affected Mixin instead of crashing the whole jar.

### Ajouts

- **Module Refined Storage** — Regroupement des vérifications d'activité des nœuds et transmetteurs du réseau.
- **Module Mekanism** — Temporisation des scans d'aspiration des câbles inactifs, des scans d'émission des réseaux et des recalculs de chemin à vide des Logistical Transporters, plus un rendu client sûr et optionnel des Logistical Transporters colorés avec une garde sur le cache de modèles.
- **Variantes de jar** — `all`, `botany`, `refinedstorage` et `mekanism` ; la commande du menu d'administration suit la variante choisie.
- **Vérifications structurelles des Mixins** — Une cible modifiée ne saute que le Mixin concerné au lieu de faire planter tout le jar.

---

## [0.1.0] - 2026-04-25

### Added

- **BotanyPots module** — Server-side optimizations for BotanyPots, each behind its own kill switch: crop and soil match memoization (S1), tick coalescing with growth compensation (S2), hopper export backoff (S3), required growth ticks cache (A1) and an optional block update flag downgrade (A2).

### Ajouts

- **Module BotanyPots** — Optimisations côté serveur pour BotanyPots, chacune avec son propre interrupteur : mémorisation des correspondances culture et sol (S1), regroupement des ticks avec compensation de croissance (S2), temporisation des exports par entonnoir (S3), cache des ticks de croissance requis (A1) et rétrogradation optionnelle des drapeaux de mise à jour de bloc (A2).

---
