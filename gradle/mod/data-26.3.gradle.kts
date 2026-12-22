import groovy.json.JsonOutput
import groovy.json.JsonSlurper

// Shared by every GeoCore mod. Apply it from the NeoForge buildscript, after recipe-conditions.gradle.kts:
//
//     apply(from = rootProject.file("../GeoCore/gradle/mod/data-26.3.gradle.kts"))
//
// Data files are written in the 26.1 shape. From Minecraft 26.3 some of them no longer parse, and a data registry that
// fails to parse one file fails the whole world load. This rewrites processResources' output, on nodes >= 26.3 only:
//
//   advancements   recipe_crafted's "recipe_id" becomes the "recipes" holder set; an entity field given as a bare
//                  entity predicate ("player": {...}) becomes the minecraft:entity_properties condition it now must be,
//                  its predicate keyed by sub-predicate type ("type" -> "minecraft:entity_type", "type_specific":
//                  {"type": "minecraft:player", ...} -> "minecraft:type_specific/player": {...}).
//   loot tables    "conditions" lists become one "condition" (all_of), "functions" lists the "modifier" list, the
//                  "condition" / "function" dispatch key becomes "type" (26.3 ignores the old keys without a word: a
//                  silk-touch alternative would always match), block_state_property becomes match_block {blocks, state},
//                  value_check {value, range} becomes int_value_check {value, test},
//                  entity_properties predicates are keyed by sub-predicate,
//                  a minecraft:tag entry's "name" becomes "items": "#<tag>".
//   recipes        a recipe naming another mod's content (an id outside minecraft, c, neoforge, its own namespace and
//                  geocore.build.data263.namespaces) gets one neoforge:mod_loaded condition per such mod, so it is
//                  skipped, not fatal, when the mod is absent.
//
// Parameters (gradle.properties):
//   geocore.build.data263.namespaces   comma-separated namespaces that are always present beside the mod (default: none)
//   geocore.build.resourceTasks        the ProcessResources tasks to convert (default processResources)

fun Project.applyData263(mcVersion: String) {
    val major = mcVersion.substringBefore('.').toIntOrNull() ?: 0
    val minor = mcVersion.substringAfter('.', "0").substringBefore('.').toIntOrNull() ?: 0
    if (major < 26 || (major == 26 && minor < 3)) return

    val known = setOf("minecraft", "c", "neoforge") +
            (findProperty("geocore.build.data263.namespaces")?.toString() ?: "").split(',').map { it.trim() }.filter { it.isNotEmpty() }
    val idPattern = Regex("^#?([a-z0-9_.-]+):[a-z0-9_./-]+$")
    val entityFields = setOf("player", "entity", "victim", "killer", "source", "projectile", "shooter", "parent",
            "partner", "child", "villager", "zombie", "lightning", "bystander", "item_entity", "direct_entity")

    @Suppress("UNCHECKED_CAST")
    fun entityPredicate(predicate: Map<String, Any?>): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>()
        for ((key, value) in predicate) {
            when {
                key.contains(':') -> out[key] = value
                key == "type" -> out["minecraft:entity_type"] = value
                key == "type_specific" && value is Map<*, *> -> {
                    val sub = LinkedHashMap(value as Map<String, Any?>)
                    val type = (sub.remove("type") as? String ?: "").substringAfter(':')
                    sub["looking_at"]?.let { if (it is Map<*, *>) sub["looking_at"] = entityPredicate(it as Map<String, Any?>) }
                    out["minecraft:type_specific/$type"] = sub
                }
                (key == "vehicle" || key == "passenger" || key == "targeted_entity") && value is Map<*, *> ->
                    out["minecraft:$key"] = entityPredicate(value as Map<String, Any?>)
                else -> out["minecraft:$key"] = value
            }
        }
        return out
    }

    // 26.1 loot JSON -> 26.3: an object's "conditions" list becomes one "condition" (minecraft:all_of when several), its
    // "functions" list the "modifier" list (a minecraft:sequence keeps "functions"), the "condition" / "function" type key of
    // a condition or function becomes "type", an entity_properties predicate is keyed by sub-predicate, a tag entry's
    // "name" becomes "items". Returns the converted node and whether anything changed.
    @Suppress("UNCHECKED_CAST")
    fun loot(node: Any?): Pair<Any?, Boolean> {
        when (node) {
            is List<*> -> {
                var changed = false
                val out = node.map { val (v, c) = loot(it); changed = changed || c; v }
                return out to changed
            }
            is Map<*, *> -> {
                val m = node as Map<String, Any?>
                var changed = false
                val out = LinkedHashMap<String, Any?>()
                for ((k, v) in m) {
                    val (cv, c) = loot(v); changed = changed || c
                    out[k] = cv
                }
                // type keys first: only a string value is the 26.1 dispatch key (an object "condition" is already 26.3)
                for (typeKey in listOf("condition", "function")) {
                    val t = out[typeKey]
                    if (t is String && !out.containsKey("type")) {
                        val rebuilt = LinkedHashMap<String, Any?>(); rebuilt["type"] = t
                        out.forEach { (k, v) -> if (k != typeKey) rebuilt[k] = v }
                        out.clear(); out.putAll(rebuilt); changed = true
                    }
                }
                // block_state_property {block, properties} is now match_block, a block predicate {blocks, state}
                if (out["type"] == "minecraft:block_state_property") {
                    val rebuilt = LinkedHashMap<String, Any?>()
                    for ((k, v) in out) when (k) {
                        "type" -> rebuilt["type"] = "minecraft:match_block"
                        "block" -> rebuilt["blocks"] = v
                        "properties" -> rebuilt["state"] = v
                        else -> rebuilt[k] = v
                    }
                    out.clear(); out.putAll(rebuilt); changed = true
                }
                // value_check {value, range} is now int_value_check {value, test}
                if (out["type"] == "minecraft:value_check") {
                    val rebuilt = LinkedHashMap<String, Any?>()
                    for ((k, v) in out) when (k) {
                        "type" -> rebuilt["type"] = "minecraft:int_value_check"
                        "range" -> rebuilt["test"] = v
                        else -> rebuilt[k] = v
                    }
                    out.clear(); out.putAll(rebuilt); changed = true
                }
                val conditions = out["conditions"]
                if (conditions is List<*>) {
                    out.remove("conditions")
                    out["condition"] = if (conditions.size == 1) conditions[0]
                        else linkedMapOf("type" to "minecraft:all_of", "terms" to conditions)
                    changed = true
                }
                val functions = out["functions"]
                if (functions is List<*> && out["type"] != "minecraft:sequence") {
                    out.remove("functions")
                    out["modifier"] = if (functions.size == 1) functions[0] else functions
                    changed = true
                }
                if (out["type"] == "minecraft:entity_properties") {
                    val p = out["predicate"]
                    if (p is Map<*, *>) {
                        val n = entityPredicate(p as Map<String, Any?>)
                        if (n != p) { out["predicate"] = n; changed = true }
                    }
                }
                if (out["type"] == "minecraft:tag" && out.containsKey("name") && !out.containsKey("items")) {
                    out["items"] = "#" + out.remove("name"); changed = true
                }
                return out to changed
            }
            else -> return node to false
        }
    }

    @Suppress("UNCHECKED_CAST")
    fun entityCondition(value: Any?): Any? = when (value) {
        is Map<*, *> -> if (value.containsKey("condition") || (value.containsKey("entity") && value["type"] is String)) loot(value).first
            else linkedMapOf("type" to "minecraft:entity_properties", "entity" to "this",
                    "predicate" to entityPredicate(value as Map<String, Any?>))
        is List<*> -> loot(if (value.size == 1) value[0] else linkedMapOf("type" to "minecraft:all_of", "terms" to value)).first
        else -> value
    }

    @Suppress("UNCHECKED_CAST")
    fun advancement(json: MutableMap<String, Any?>): Boolean {
        var changed = false
        val criteria = json["criteria"] as? Map<String, Any?> ?: return false
        for (criterion in criteria.values) {
            val c = criterion as? MutableMap<String, Any?> ?: continue
            val conditions = c["conditions"] as? MutableMap<String, Any?> ?: continue
            if (conditions.containsKey("recipe_id")) {
                conditions["recipes"] = conditions.remove("recipe_id"); changed = true
            }
            for (field in entityFields) {
                val v = conditions[field] ?: continue
                val n = entityCondition(v)
                if (n != v) { conditions[field] = n; changed = true }
            }
        }
        return changed
    }

    val conditionKeys = setOf("neoforge:conditions", "forge:conditions", "conditions", "fabric:load_conditions")
    fun foreignNamespaces(node: Any?, own: String, into: MutableSet<String>) {
        when (node) {
            // the loaders' own condition lists name loaders and the mods they test, not items this recipe needs
            is Map<*, *> -> node.forEach { (k, v) -> if (k !in conditionKeys) foreignNamespaces(v, own, into) }
            is List<*> -> node.forEach { foreignNamespaces(it, own, into) }
            is String -> idPattern.matchEntire(node)?.let {
                val ns = it.groupValues[1]
                if (ns != own && ns !in known) into += ns
            }
        }
    }

    val resourceTasks = (findProperty("geocore.build.resourceTasks")?.toString() ?: "processResources").split(',').map { it.trim() }
    tasks.withType<ProcessResources>().matching { it.name in resourceTasks }.configureEach {
        doLast {
            var advancements = 0; var lootTables = 0; var recipes = 0
            val dataPath = Regex("/data/([^/]+)/(advancements?|loot_tables?|recipes?)/")
            destinationDir.walkTopDown()
                .filter { it.isFile && it.extension == "json" }
                .forEach { file ->
                    val m = dataPath.find(file.invariantSeparatorsPath) ?: return@forEach
                    val own = m.groupValues[1]
                    @Suppress("UNCHECKED_CAST")
                    val json = JsonSlurper().parseText(file.readText()) as? MutableMap<String, Any?> ?: return@forEach
                    val changed = when {
                        m.groupValues[2].startsWith("advancement") -> advancement(json).also { if (it) advancements++ }
                        m.groupValues[2].startsWith("loot") -> {
                            val (converted, c) = loot(json)
                            @Suppress("UNCHECKED_CAST")
                            if (c) { json.clear(); json.putAll(converted as Map<String, Any?>); lootTables++ }
                            c
                        }
                        else -> {
                            val foreign = sortedSetOf<String>()
                            foreignNamespaces(json, own, foreign)
                            if (foreign.isEmpty()) false else {
                                @Suppress("UNCHECKED_CAST")
                                val existing = (json.remove("neoforge:conditions") as? List<Any?>) ?: emptyList()
                                // idempotent: a file both resource tasks pass over is not conditioned twice
                                val present = existing.mapNotNull { (it as? Map<*, *>)?.takeIf { c -> c["type"] == "neoforge:mod_loaded" }?.get("modid") }.toSet()
                                val out = LinkedHashMap<String, Any?>()
                                out["neoforge:conditions"] = existing + foreign.filter { it !in present }.map { mapOf("type" to "neoforge:mod_loaded", "modid" to it) }
                                out.putAll(json)
                                json.clear(); json.putAll(out)
                                recipes++
                                true
                            }
                        }
                    }
                    if (changed) file.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(json)))
                }
            // 26.3 : un biome n'a plus de spawners / spawn_costs / creature_spawn_probability ; ils deviennent les attributs
            // d'environnement minecraft:gameplay/natural_mob_spawns et minecraft:gameplay/creature_world_gen_spawn_probability.
            // Le codec 26.3 ignore les anciens champs sans erreur : sans cette conversion, le biome n'a aucune apparition.
            var biomes = 0
            destinationDir.walkTopDown()
                .filter { it.isFile && it.extension == "json" && it.invariantSeparatorsPath.contains("/worldgen/biome/") }
                .forEach { file ->
                    @Suppress("UNCHECKED_CAST")
                    val json = JsonSlurper().parseText(file.readText()) as? MutableMap<String, Any?> ?: return@forEach
                    if (!json.containsKey("spawners") && !json.containsKey("spawn_costs") && !json.containsKey("creature_spawn_probability")) return@forEach
                    @Suppress("UNCHECKED_CAST")
                    val attributes = LinkedHashMap((json["attributes"] as? Map<String, Any?>) ?: emptyMap())
                    @Suppress("UNCHECKED_CAST")
                    val spawners = json.remove("spawners") as? Map<String, Any?> ?: emptyMap()
                    @Suppress("UNCHECKED_CAST")
                    val costs = json.remove("spawn_costs") as? Map<String, Any?> ?: emptyMap()
                    val byCategory = LinkedHashMap<String, Any?>()
                    spawners.forEach { (category, list) ->
                        val entries = (list as? List<*>)?.mapNotNull { e ->
                            @Suppress("UNCHECKED_CAST")
                            val entry = LinkedHashMap(e as? Map<String, Any?> ?: return@mapNotNull null)
                            val lo = entry.remove("minCount"); val hi = entry.remove("maxCount")
                            if (!entry.containsKey("count") && lo != null) {
                                entry["count"] = if (lo == hi || hi == null) lo
                                    else mapOf("type" to "minecraft:uniform", "min_inclusive" to lo, "max_inclusive" to hi)
                            }
                            entry
                        } ?: emptyList()
                        if (entries.isNotEmpty()) byCategory[category] = entries
                    }
                    if ((byCategory.isNotEmpty() || costs.isNotEmpty()) && !attributes.containsKey("minecraft:gameplay/natural_mob_spawns")) {
                        // "overlay" comme les biomes vanilla : sinon NeoForge refuse les biome modifiers sur ce biome.
                        attributes["minecraft:gameplay/natural_mob_spawns"] = mapOf("modifier" to "overlay",
                            "argument" to mapOf("spawns_by_category" to byCategory, "spawn_costs" to costs))
                    }
                    json.remove("creature_spawn_probability")?.let { attributes.putIfAbsent("minecraft:gameplay/creature_world_gen_spawn_probability", it) }
                    val out = LinkedHashMap<String, Any?>()
                    out["attributes"] = attributes
                    json.forEach { (k, v) -> if (k != "attributes") out[k] = v }
                    file.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(out)))
                    biomes++
                }
            logger.lifecycle("data263: $advancements advancement(s), $lootTables loot table(s), $recipes conditioned recipe(s), $biomes biome(s) ($name)")
        }
    }
}

applyData263((findProperty("mc_version") ?: error("data-26.3 needs extra[\"mc_version\"]")).toString())
