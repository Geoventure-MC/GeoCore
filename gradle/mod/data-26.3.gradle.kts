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
//   loot tables    a minecraft:tag entry's "name" becomes "items": "#<tag>".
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

    @Suppress("UNCHECKED_CAST")
    fun entityCondition(value: Any?): Any? = when (value) {
        is Map<*, *> -> if (value.containsKey("type") && (value["type"] as? String)?.let { !it.contains("entity_type") } == true
                && value.containsKey("entity")) value
            else linkedMapOf("type" to "minecraft:entity_properties", "entity" to "this",
                    "predicate" to entityPredicate(value as Map<String, Any?>))
        is List<*> -> if (value.size == 1) entityCondition(value[0]) else linkedMapOf("type" to "minecraft:all_of",
                "terms" to value.map { term ->
                    val t = term as? MutableMap<String, Any?>
                    if (t != null && t.containsKey("condition")) { t["type"] = t.remove("condition"); t } else term
                })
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

    @Suppress("UNCHECKED_CAST")
    fun lootTags(node: Any?): Boolean {
        var changed = false
        when (node) {
            is MutableMap<*, *> -> {
                val m = node as MutableMap<String, Any?>
                if (m["type"] == "minecraft:tag" && m.containsKey("name") && !m.containsKey("items")) {
                    m["items"] = "#" + m.remove("name"); changed = true
                }
                for (v in m.values) changed = lootTags(v) || changed
            }
            is List<*> -> for (v in node) changed = lootTags(v) || changed
        }
        return changed
    }

    fun foreignNamespaces(node: Any?, own: String, into: MutableSet<String>) {
        when (node) {
            is Map<*, *> -> node.forEach { (k, v) -> if (k != "neoforge:conditions") foreignNamespaces(v, own, into) }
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
            var advancements = 0; var loot = 0; var recipes = 0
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
                        m.groupValues[2].startsWith("loot") -> lootTags(json).also { if (it) loot++ }
                        else -> {
                            val foreign = sortedSetOf<String>()
                            foreignNamespaces(json, own, foreign)
                            if (foreign.isEmpty()) false else {
                                @Suppress("UNCHECKED_CAST")
                                val existing = (json.remove("neoforge:conditions") as? List<Any?>) ?: emptyList()
                                val out = LinkedHashMap<String, Any?>()
                                out["neoforge:conditions"] = existing + foreign.map { mapOf("type" to "neoforge:mod_loaded", "modid" to it) }
                                out.putAll(json)
                                json.clear(); json.putAll(out)
                                recipes++
                                true
                            }
                        }
                    }
                    if (changed) file.writeText(JsonOutput.prettyPrint(JsonOutput.toJson(json)))
                }
            logger.lifecycle("data263: $advancements advancement(s), $loot loot table(s), $recipes conditioned recipe(s) ($name)")
        }
    }
}

applyData263((findProperty("mc_version") ?: error("data-26.3 needs extra[\"mc_version\"]")).toString())
