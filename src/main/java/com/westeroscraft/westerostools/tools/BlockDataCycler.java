package com.westeroscraft.westerostools.tools;

import com.google.common.collect.Lists;
import com.sk89q.worldedit.EditSession;
import com.sk89q.worldedit.LocalConfiguration;
import com.sk89q.worldedit.LocalSession;
import com.sk89q.worldedit.MaxChangedBlocksException;
import com.sk89q.worldedit.entity.Player;
import com.sk89q.worldedit.extension.platform.Actor;
import com.sk89q.worldedit.extension.platform.Platform;
import com.sk89q.worldedit.math.BlockVector3;
import com.sk89q.worldedit.registry.state.Property;
import com.sk89q.worldedit.registry.state.BooleanProperty;
import com.sk89q.worldedit.util.Direction;
import com.sk89q.worldedit.util.Location;
import com.sk89q.worldedit.util.formatting.text.TextComponent;
import com.sk89q.worldedit.util.formatting.text.TranslatableComponent;
import com.sk89q.worldedit.world.World;
import com.sk89q.worldedit.world.block.BaseBlock;
import com.sk89q.worldedit.command.tool.DoubleActionBlockTool;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import javax.annotation.Nullable;
 
/**
 * A mode that cycles the data values of supported blocks.
 * 
 * This is identical to the WorldEdit BlockDataCycler tool, except in that
 * it automatically sets the state "Unconnect" to "True" if that property
 * exists for a particular block.
*/
public class BlockDataCycler implements DoubleActionBlockTool {

    @Override
    public boolean canUse(Actor player) {
        return player.hasPermission("westerostools.data-cycler");
    }

    private final Predicate<Property<?>> isUnconnect = p -> p.getName().equals("unconnect");

    private static final List<String> WALL_DIRS = List.of("north", "south", "east", "west");

    private boolean isInvisibleWall(BaseBlock block) {
        for (String dir : WALL_DIRS) {
            Property<?> prop = block.getStates().keySet().stream()
                .filter(p -> p.getName().equals(dir)).findFirst().orElse(null);
            if (prop == null) return false;
            if (!"none".equals(String.valueOf(block.getState(prop)))) return false;
        }
        Property<?> upProp = block.getStates().keySet().stream()
            .filter(p -> p.getName().equals("up")).findFirst().orElse(null);
        if (upProp == null) return false;
        return Boolean.FALSE.equals(block.getState(upProp));
    }

    // Keyed by name, not Property: a Property belongs to one block type, and using
    // it on another type can read or change an unrelated property (notably on FAWE).
    private final Map<UUID, String> selectedProperties = new ConcurrentHashMap<>();

    private boolean handleCycle(LocalConfiguration config, Player player, LocalSession session,
                                Location clicked, boolean forward) {

        World world = (World) clicked.getExtent();

        BlockVector3 blockPoint = clicked.toVector().toBlockPoint();
        BaseBlock block = world.getFullBlock(blockPoint);

        if (!config.allowedDataCycleBlocks.isEmpty()
                && !player.hasPermission("worldedit.override.data-cycler")
                && !config.allowedDataCycleBlocks.contains(block.getBlockType().id())) {
            player.printError(TranslatableComponent.of("worldedit.tool.data-cycler.block-not-permitted"));
            return true;
        }

        if (!block.getStates().keySet().stream().filter(Predicate.not(isUnconnect)).findAny().isPresent()) {
            player.printError(TranslatableComponent.of("worldedit.tool.data-cycler.cant-cycle"));
        } else {
            String selectedName = selectedProperties.get(player.getUniqueId());
            Property<?> currentProperty = block.getStates().keySet().stream()
                .filter(p -> p.getName().equals(selectedName)).findFirst().orElse(null);

            if (currentProperty == null && (forward || selectedName == null)) {
                currentProperty = block.getStates().keySet().stream().filter(Predicate.not(isUnconnect)).findFirst().get();
                selectedProperties.put(player.getUniqueId(), currentProperty.getName());
            }

            if (forward) {
                int size = currentProperty.getValues().size();
                int index = currentProperty.getValues().indexOf(block.getState(currentProperty));
                @SuppressWarnings("unchecked")
                Property<Object> objProp = (Property<Object>) currentProperty;
                BaseBlock newBlock = block;
                // Skip a value that would leave an invisible wall, so the cycle does not end there
                for (int step = 0; step < size; step++) {
                    index = (index + 1) % size;
                    newBlock = block.with(objProp, currentProperty.getValues().get(index));
                    if (!isInvisibleWall(newBlock)) break;
                }

                // Attempt to set unconnect state if it exists
                Property<?> unconnectProperty = block.getStates().keySet().stream().filter(isUnconnect).findFirst().orElse(null);
                if (unconnectProperty != null) {
                    BooleanProperty unconnectProp = (BooleanProperty) unconnectProperty;
                    newBlock = newBlock.with(unconnectProp, Boolean.valueOf(true));
                }

                if (isInvisibleWall(newBlock)) return true;

                try (EditSession editSession = session.createEditSession(player)) {

                    try {
                        editSession.setBlock(blockPoint, newBlock);
                        player.printInfo(TranslatableComponent.of(
                                "worldedit.tool.data-cycler.new-value",
                                TextComponent.of(currentProperty.getName()),
                                TextComponent.of(String.valueOf(currentProperty.getValues().get(index)))
                        ));
                    } catch (MaxChangedBlocksException e) {
                        player.printError(TranslatableComponent.of("worldedit.tool.max-block-changes"));
                    } finally {
                        session.remember(editSession);
                    }
                }

            } else {
                List<Property<?>> properties = Lists.newArrayList(block.getStates().keySet().stream().filter(Predicate.not(isUnconnect)).toList());
                int index = properties.indexOf(currentProperty);
                index = (index + 1) % properties.size();
                currentProperty = properties.get(index);
                selectedProperties.put(player.getUniqueId(), currentProperty.getName());
                player.printInfo(TranslatableComponent.of("worldedit.tool.data-cycler.cycling", TextComponent.of(currentProperty.getName())));

            }
        }

        return true;
    }

    @Override
    public boolean actPrimary(Platform server, LocalConfiguration config, Player player, LocalSession session, Location clicked, @Nullable Direction face) {
        return handleCycle(config, player, session, clicked, true);
    }

    @Override
    public boolean actSecondary(Platform server, LocalConfiguration config, Player player, LocalSession session, Location clicked, @Nullable Direction face) {
        return handleCycle(config, player, session, clicked, false);
    }

}