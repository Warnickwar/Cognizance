package org.warnickwar.cognizance.api.client.debug;

import com.ibm.icu.impl.Pair;
import com.mojang.blaze3d.vertex.PoseStack;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.profiling.ProfilerFiller;
import org.jetbrains.annotations.NotNull;
import org.warnickwar.cognizance.Constants;
import org.warnickwar.cognizance.api.client.debug.render.DebugDetail;
import org.warnickwar.cognizance.api.client.debug.render.DebugSystem;
import org.warnickwar.cognizance.api.core.identifier.Identity;
import org.warnickwar.cognizance.api.debug.DebugComponentType;
import org.warnickwar.cognizance.api.debug.DebugInformation;
import org.warnickwar.cognizance.network.S2CDebugInformationPacket;
import org.warnickwar.cognizance.network.S2CRemoveDebugInformationPacket;

import java.util.*;
import java.util.stream.Collectors;

@SuppressWarnings("unused")
public final class DebugManagement {

    private static final String STARTING_DETAILS = Constants.MODID + ":preparingDetails";
    private static final String STARTING_RENDER_FRAME = Constants.MODID + ":renderingDebug";

    // TODO: Menu of enabling certain systems?
    // Render Systems
    private static final Map<ResourceLocation, SystemEntry> registeredSystems = new Object2ObjectOpenHashMap<>();
    private static final Set<SystemEntry> activeSystems = Collections.synchronizedSet(new TreeSet<>(DebugManagement::entryComparator));

    // Render Details
    private static final Map<Identity<DebugDetail>, DebugDetail> registeredDetails = new Object2ObjectOpenHashMap<>();

    // Archetype Sorting
    private static final Map<Set<DebugComponentType<?>>, Archetype> createdArchetypes = new Object2ObjectOpenHashMap<>();

    // Debug Information Management
    private static final Map<UUID, InfoEntry> entries = new Object2ObjectOpenHashMap<>();

    // Logic

    // Updates all Information before Rendering
    public static void update(float delta) {
        // Collect and update all Entries
        List<UUID> cachedListToClear = new LinkedList<>();
        for (Map.Entry<UUID, InfoEntry> entry : entries.entrySet()) {
            InfoEntry value = entry.getValue();
            value.timeLeft -= delta;
            if (value.timeLeft <= 0) {
                UUID uuid = entry.getKey();
                cachedListToClear.add(uuid);
            }
        }

        // Handle after iteration checking to ensure
        //  no concurrency errors, if any at all.
        while (!cachedListToClear.isEmpty()) {
            removeInformation(cachedListToClear.removeFirst());
        }
    }

    // Begins the Render sequence
    public static void render(PoseStack poseStack, MultiBufferSource.BufferSource buffer, double camX, double camY, double camZ) {
        Minecraft client = Minecraft.getInstance();
        ProfilerFiller profiler = client.getProfiler();
        profiler.push(STARTING_DETAILS);
        Collection<DebugInformation> allEntries = entries.values().stream().map(e -> e.info).collect(Collectors.toUnmodifiableSet());
        registeredDetails.values().forEach(entry -> entry.process(client, allEntries));
        profiler.popPush(STARTING_RENDER_FRAME);
        Map<Pair<DebugSystem, ResourceLocation>, Collection<DebugInformation>> queued = getQueuedRenderInformation();
        queued.forEach((pair, informationList) -> {
            DebugSystem system = pair.first;
            // Profile time it takes for each system
            profiler.push(pair.second.toString());
            // Setup system for preliminary rendering
            system.preRender(informationList);

            informationList.forEach(info -> system.render(client, info, poseStack, buffer, camX, camY, camZ));

            // Clean up system after rendering
            system.postRender(informationList);
            profiler.pop();
        });
        profiler.pop();
    }

    // Debug Information Management

    public static void handleNewInformation(S2CDebugInformationPacket packet) {
        DebugInformation info = packet.info();
        InfoEntry entry = new InfoEntry(info);
        entries.put(info.getUUID(), new InfoEntry(info));

        // Handle Archetyping
        createdArchetypes.values().forEach(a -> {
            if (a.isInArchetype(info)) {
                a.add(info.getUUID(), entry);
            }
        });
    }

    public static void handleRemovingInformation(S2CRemoveDebugInformationPacket packet) {
        removeInformation(packet.id());
    }

    private static void removeInformation(UUID id) {
        removeInformationFromArchetypes(entries.get(id));
        entries.remove(id);
    }

    private static void removeInformationFromArchetypes(InfoEntry entry) {
        createdArchetypes.values().forEach(archetype -> archetype.remove(entry.identifier));
    }

    public static void clear() {
        for (UUID id : entries.keySet()) {
            removeInformation(id);
        }
    }

    public static boolean toggleSystem(ResourceLocation systemId) {
        // If system doesn't exist, return false
        if (!registeredSystems.containsKey(systemId)) return false;

        SystemEntry entry = registeredSystems.get(systemId);
        entry.active = !entry.active;

        if (entry.active) {
            activeSystems.add(entry);
        } else {
            activeSystems.remove(entry);
        }

        return true;
    }

    public static boolean isSystemEnabled(ResourceLocation systemId) {
        return activeSystems.contains(registeredSystems.get(systemId));
    }

    public static void addNewSystem(@NotNull ResourceLocation id, @NotNull DebugSystem system, boolean defaultState) {
        if (registeredSystems.containsKey(id)) {
            throw new IllegalStateException("Cannot share Debug System Identifiers!");
        }
        Set<DebugComponentType<?>> requirements = system.requiredComponents();
        SystemEntry res = new SystemEntry(id, system, defaultState, getOrCreateArchetype(requirements));
        registeredSystems.put(id, res);
        if (defaultState) {
            activeSystems.add(res);
        }
    }

    // Archetype Management

    private static Archetype getOrCreateArchetype(Set<DebugComponentType<?>> type) {
        return createdArchetypes.computeIfAbsent(type, Archetype::new);
    }

    // Detail Management

    @SuppressWarnings("unchecked")
    public static <T extends DebugDetail> void addNewDetail(@NotNull Identity<T> id, @NotNull T detail) {
        if (registeredDetails.containsKey(id)) {
            throw new IllegalStateException("Cannot share Debug Detail Identifiers!");
        }

        registeredDetails.put((Identity<DebugDetail>) id, detail);
    }

    @SuppressWarnings("unchecked")
    public static <T extends DebugDetail> T getDetail(@NotNull Identity<T> id) {
        if (!registeredDetails.containsKey(id)) {
            throw new IllegalStateException(String.format("Debugging Detail of %s does not exist!", id));
        }

        return (T) registeredDetails.get(id);
    }

    // Data Accessors

    public static Collection<Pair<ResourceLocation, Boolean>> getAllRenderSystems() {
        return registeredSystems.entrySet().stream().map(e -> Pair.of(e.getKey(), e.getValue().active)).collect(Collectors.toList());
    }

    /**
     * @return a read-only map of each DebugSystem, along with their identifier, with valid DebugInformation to render.
     */
    // TODO: Figure out a better way to do this other than getting it every frame.
    private static Map<Pair<DebugSystem, ResourceLocation>, Collection<DebugInformation>> getQueuedRenderInformation() {
        Map<Pair<DebugSystem, ResourceLocation>, Collection<DebugInformation>> results = new HashMap<>();

        activeSystems.forEach(entry ->
            results.put(Pair.of(entry.system, entry.id),
                entry.archetype.patrons.values()
                    .stream()
                    .map(e -> e.info)
                    .collect(Collectors.toUnmodifiableSet())));

        return Collections.unmodifiableMap(results);
    }

    private static class InfoEntry {

        final UUID identifier;

        final DebugInformation info;
        float timeLeft;

        InfoEntry(DebugInformation information) {
            this.info = information;
            this.identifier = information.getUUID();
            this.timeLeft = information.getTTL();
        }

    }

    private static class SystemEntry {

        // Used primarily to render to user
        @SuppressWarnings({"FieldCanBeLocal", "unused"})
        private final ResourceLocation id;
        private final DebugSystem system;
        private boolean active;

        // Quick access to the Archetype of Valid Information
        private final Archetype archetype;

        SystemEntry(@NotNull ResourceLocation id, @NotNull DebugSystem system, boolean defaultState, @NotNull Archetype archetype) {
            this.id = id;
            this.system = system;
            this.active = defaultState;
            this.archetype = archetype;
        }

    }

    private static class Archetype {
        final Set<DebugComponentType<?>> archetypeComponents;

        // TODO: Swap Archetypes to directly hold DebugInformation instead of Entries
        final Map<UUID, InfoEntry> patrons = new Object2ObjectOpenHashMap<>();

        Archetype(Set<DebugComponentType<?>> archetypeComponents) {
            this.archetypeComponents = archetypeComponents;
        }

        void add(UUID uuid, InfoEntry info) {
            patrons.put(uuid, info);
        }

        // Used when clearing the cache
        void remove(UUID uuid) {
            patrons.remove(uuid);
        }

        boolean isInArchetype(DebugInformation patron) {
            for (DebugComponentType<?> type : archetypeComponents) {
                if (!patron.hasComponent(type))
                    return false;
            }
            return true;
        }
    }

    private static int entryComparator(SystemEntry one, SystemEntry two) {
        int priorityOne = one.system.renderPriority();
        int priorityTwo = two.system.renderPriority();
        return priorityOne == priorityTwo ? 1 : priorityOne < priorityTwo ? -1 : 1;
    }
}
