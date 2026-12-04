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
import org.warnickwar.cognizance.api.client.debug.render.DebugSystem;
import org.warnickwar.cognizance.api.debug.DebugComponentType;
import org.warnickwar.cognizance.api.debug.DebugInformation;
import org.warnickwar.cognizance.network.S2CDebugInformationPacket;

import javax.annotation.Nullable;
import java.util.*;
import java.util.stream.Collectors;

@SuppressWarnings("unused")
public final class DebugManagement {

    private static final String STARTING_RENDER_FRAME = Constants.MODID + ":renderingDebug";

    // TODO: Menu of enabling certain systems?
    // Render Systems
    private static final Map<ResourceLocation, SystemEntry> registeredSystems = new Object2ObjectOpenHashMap<>();
    private static final Set<SystemEntry> activeSystems = Collections.synchronizedSet(new TreeSet<>(DebugManagement::entryComparator));

    // Archetype Sorting
    private static final Map<Set<DebugComponentType<?>>, Archetype> createdArchetypes = new Object2ObjectOpenHashMap<>();

    // Client
    @Nullable
    private static Minecraft minecraftInstance = null;

    // Debug Information Management
    private static final Map<UUID, InfoEntry> entries = new Object2ObjectOpenHashMap<>();

    // Logic

    // Updates all Information before Rendering
    public static void update(float delta) {
        // Collect and update all Entries
        List<UUID> cachedListToClear = new LinkedList<>();
        for (Map.Entry<UUID, InfoEntry> entry : entries.entrySet()) {
            UUID uuid = entry.getKey();
            InfoEntry value = entry.getValue();
            value.timeLeft -= delta;
            if (value.timeLeft <= 0) {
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
        ProfilerFiller profiler = Minecraft.getInstance().getProfiler();
        profiler.push(STARTING_RENDER_FRAME);
        Map<Pair<DebugSystem, ResourceLocation>, Collection<DebugInformation>> queued = getQueuedRenderInformation();
        queued.forEach((pair, informationList) -> {
            DebugSystem system = pair.first;
            // Profile time it takes for each system
            profiler.push(pair.second.toString());
            // Setup system for preliminary rendering
            system.preRender(informationList);

            informationList.forEach(info -> system.render(minecraftInstance, info, poseStack, buffer, camX, camY, camZ));

            // Clean up system after rendering
            system.postRender(informationList);
            profiler.pop();
        });
        profiler.pop();
    }

    // Client Management

    public static void setClient(@NotNull Minecraft client) {
        minecraftInstance = client;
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

    public static boolean toggleSystem(ResourceLocation renderId) {
        // If system doesn't exist, return false
        if (!registeredSystems.containsKey(renderId)) return false;

        SystemEntry entry = registeredSystems.get(renderId);
        entry.active = !entry.active;

        if (entry.active) {
            activeSystems.add(entry);
        } else {
            activeSystems.remove(entry);
        }

        return true;
    }

    static void addNewSystem(@NotNull ResourceLocation id, @NotNull DebugSystem system, boolean defaultState) {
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

    @Nullable
    public static Minecraft getClient() {
        return minecraftInstance;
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
