package net.mebahel.zombiehorde.util;

import net.mebahel.zombiehorde.platform.ServerTickEvents;
import net.mebahel.zombiehorde.platform.ServerWorldEvents;
import net.mebahel.zombiehorde.MebahelZombieHorde;
import net.mebahel.zombiehorde.config.HordeMemberModConfig;
import net.mebahel.zombiehorde.config.ZombieHordeModConfig;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.DimensionDataStorage;
import java.util.*;

public class ZombieHordeManager {
    private static final int OVERWORLD_SPAWN_ATTEMPTS = 16;
    private static final Map<ServerLevel, Long> lastHordeSpawnTime = new HashMap<>();
    private static final Map<ServerLevel, Long> nextScheduledHordeTick = new HashMap<>();
    private static final int NETHER_CHECK_INTERVAL = 300;
    private static int netherCheckCounter = 0;
    private static final Map<ServerLevel, Integer> worldDifficultyLevels = new HashMap<>();
    private static final Map<ServerLevel, ServerTickEvents.EndTick> registeredListeners = new HashMap<>();
    private static final int TEMP_PERSIST_TICKS = 20 * 90; // 1m30 = 1800 ticks

    public static void register() {
        if (!ZombieHordeModConfig.patrolSpawning) {
            MebahelZombieHorde.LOGGER.info("[Mebahel's Zombie Horde] Zombie horde spawning is disabled in config file.");
            return;
        }

        MebahelZombieHorde.LOGGER.info("[Mebahel's Zombie Horde] Registering zombie horde spawning for " + MebahelZombieHorde.MOD_ID + ".");

        ServerWorldEvents.LOAD.register((server, world) -> {
            DimensionDataStorage stateManager = world.getDataStorage();
            ModDifficultyState difficultyState = stateManager.computeIfAbsent(
                    ModDifficultyState.TYPE,
                    "zombie_horde_difficulty"
            );

            int difficultyLevel = difficultyState.getDifficultyLevel();
            worldDifficultyLevels.put(world, difficultyLevel);
            lastHordeSpawnTime.put(world, world.getGameTime());

            MebahelZombieHorde.LOGGER.info("[Zombie Horde] Loaded difficulty for world " + world.dimension().location());

            ServerTickEvents.EndTick listener = serverTick -> {
                long currentTick = world.getGameTime();

                ZombieHordeModConfig.HordeDelayResult delayInfo = ZombieHordeModConfig.getHordeDelayInTicksWithUnit();
                long delayInTicks = delayInfo.ticks;

                if (!nextScheduledHordeTick.containsKey(world)) {
                    long targetTick;

                    if (delayInfo.unit.equals("day")) {
                        long nextFullDay = ((currentTick / 24000L) + 1) * 24000L;
                        long randomOffset = world.random.nextInt(24000);
                        targetTick = nextFullDay + randomOffset;
                    } else {
                        targetTick = currentTick + delayInTicks;
                    }

                    nextScheduledHordeTick.put(world, targetTick);
                    System.out.println("[Zombie Horde] Next horde scheduled for: " + targetTick + " in " + world.dimension().location());
                }

                long scheduledTick = nextScheduledHordeTick.getOrDefault(world, Long.MAX_VALUE);
                boolean canSpawnNow = ZombieHordeModConfig.spawnInDaylight || isNightTime(world);

                if (canSpawnNow && currentTick >= scheduledTick) {
                    nextScheduledHordeTick.remove(world);

                    for (int i = 0; i < ZombieHordeModConfig.hordeNumber; i++) {
                        if (world.random.nextFloat() <= ZombieHordeModConfig.hordeSpawnChance) {
                            checkAndSpawnPatrol(world);
                        } else {
                            System.out.println("[Zombie Horde] Horde didn't spawn this time (chance miss).");
                        }
                    }
                }

                if (ZombieHordeModConfig.enableDifficultySystem && world.dimension() == Level.OVERWORLD) {
                    if (worldDifficultyLevels.get(world) == 1) {
                        netherCheckCounter++;
                        if (netherCheckCounter >= NETHER_CHECK_INTERVAL) {
                            netherCheckCounter = 0;
                            checkNetherVisit(world, difficultyState);
                        }
                    }
                }
            };

            ServerTickEvents.END_SERVER_TICK.register(listener);
            registeredListeners.put(world, listener);
        });

        ServerWorldEvents.UNLOAD.register((server, world) -> {
            if (world.dimension() == Level.OVERWORLD) {
                registeredListeners.remove(world);
                lastHordeSpawnTime.remove(world);
                MebahelZombieHorde.LOGGER.info("[Mebahel's Zombie Horde] World unloaded, event listener removed.");
            }
        });
    }

    private static void markTemporaryPersistent(ServerLevel world, Entity entity) {
        if (!(entity instanceof Mob mob)) return;


        mob.setPersistenceRequired(); // met persistent = true


        long expireAt = world.getGameTime() + TEMP_PERSIST_TICKS;
        ((TemporaryPersistentMob) mob).zombiehorde$setPersistentUntil(expireAt);
    }

    // -------------------- API --------------------
    public static void forceSpawnPatrol(ServerLevel world, BlockPos pos, UUID patrolId) {
        spawnPatrol(world, pos, patrolId);
    }

    public static Long getNextScheduledHordeTick(ServerLevel world) {
        return nextScheduledHordeTick.get(world);
    }

    // -------------------- SPAWN LOGIC --------------------
    private static void checkAndSpawnPatrol(ServerLevel world) {
        List<ServerPlayer> players = world.players();

        if (!players.isEmpty()) {
            Random random = new Random();
            Player randomPlayer = players.get(random.nextInt(players.size()));

            if (randomPlayer.isAlive()) {
                BlockPos spawnPos = findSpawnPosition(world, randomPlayer);
                if (spawnPos != null) {
                    UUID patrolId = UUID.randomUUID();
                    spawnPatrol(world, spawnPos, patrolId);
                }
            }
        }
    }

    private static BlockPos findSpawnPosition(ServerLevel world, Player player) {
        if (world.dimension() == Level.OVERWORLD) {
            for (int attempt = 0; attempt < OVERWORLD_SPAWN_ATTEMPTS; attempt++) {
                BlockPos base = randomSpawnOffset(world, player);
                BlockPos surface = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, base);
                if (isValidSpawnPosition(world, surface)) return surface;
            }
            return null;
        }

        return randomSpawnOffset(world, player);
    }

    private static BlockPos randomSpawnOffset(ServerLevel world, Player player) {
        int x = ZombieHordeModConfig.hordeSpawnDistanceFromPlayer + world.random.nextInt(20);
        int z = ZombieHordeModConfig.hordeSpawnDistanceFromPlayer + world.random.nextInt(20);

        if (world.random.nextBoolean()) x = -x;
        if (world.random.nextBoolean()) z = -z;

        BlockPos base = player.blockPosition().offset(x, 0, z);
        return new BlockPos(base.getX(), player.blockPosition().getY(), base.getZ()); // ✅ on conserve Y du joueur
    }

    private static void checkNetherVisit(ServerLevel world, ModDifficultyState difficultyState) {
        List<ServerPlayer> players = world.players();

        for (ServerPlayer player : players) {
            if (player.getAdvancements().getOrStartProgress(world.getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath("minecraft", "nether/root"))).isDone()) {
                int difficultyLevel = 2;
                worldDifficultyLevels.put(world, difficultyLevel);
                difficultyState.setDifficultyLevel(difficultyLevel);
                System.out.println("[Mebahel's Zombie Horde] Difficulty increased to 2 due to Nether visit by " + player.getName().getString());
                break;
            }
        }
    }

    private static boolean isNightTime(ServerLevel world) {
        return !world.dimensionType().hasFixedTime() && !world.isDay();
    }

    private static HordeMemberModConfig.HordeComposition getRandomHordeComposition(Random random, ServerLevel world, BlockPos spawnPos) {
        String currentDimension = world.dimension().location().toString();
        String currentBiome = world.getBiome(spawnPos).unwrapKey()
                .map(key -> key.location().toString()).orElse("");

        List<HordeMemberModConfig.HordeComposition> eligible = HordeMemberModConfig.hordeCompositions.stream()
                .filter(comp -> comp.dimensions.contains(currentDimension))
                .filter(comp -> comp.biomes == null || comp.biomes.isEmpty() || comp.biomes.contains(currentBiome))
                .toList();

        if (eligible.isEmpty()) {
            System.err.println("[Mebahel's Zombie Horde] No eligible horde compositions for dimension: " + currentDimension + ", biome: " + currentBiome);
            return null;
        }

        if (eligible.stream().anyMatch(comp -> comp.biomes != null && !comp.biomes.isEmpty())) {
            eligible = eligible.stream().filter(comp -> comp.biomes != null && !comp.biomes.isEmpty()).toList();
        }

        int totalWeight = eligible.stream().mapToInt(c -> c.weight).sum();
        int randomValue = random.nextInt(totalWeight);

        for (HordeMemberModConfig.HordeComposition comp : eligible) {
            randomValue -= comp.weight;
            if (randomValue < 0) {
                return comp;
            }
        }

        return eligible.get(0);
    }

    private static EntityType<?> getRandomEntityTypeFromComposition(Random random, HordeMemberModConfig.HordeComposition composition) {
        int totalWeight = composition.mobTypes.stream().mapToInt(mobType -> mobType.weight).sum();
        int randomValue = random.nextInt(totalWeight);

        for (HordeMemberModConfig.HordeMobType mobType : composition.mobTypes) {
            randomValue -= mobType.weight;
            if (randomValue < 0) {
                ResourceLocation entityId = ResourceLocation.parse(mobType.id);
                return BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).orElse(null);
            }
        }

        return null;
    }

    private static void spawnPatrol(ServerLevel world, BlockPos pos, UUID patrolId) {
        Random random = new Random();
        BlockPos playerGroundPos = world.dimension() == Level.OVERWORLD
                ? world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos)
                : findSafeSpawnPosition(world, pos);
        BlockPos distantTarget = setRandomPatrolTarget(world, playerGroundPos);
        int difficultyLevel = worldDifficultyLevels.getOrDefault(world, 1);
        int numFollowers = 4 + (2 * difficultyLevel) + random.nextInt(1 + (2 * difficultyLevel));

        if (ZombieHordeModConfig.randomNumberHordeReinforcements > 0) {
            int reinforcement = random.nextInt(ZombieHordeModConfig.randomNumberHordeReinforcements);
            numFollowers += reinforcement;
            System.out.printf("[Mebahel's Zombie Horde] The Horde has been reinforced by %d Zombies.%n", reinforcement);
        }

        List<BlockPos> validPositions = findValidSpawnPositionsAround(world, playerGroundPos, 8);
        if (validPositions.isEmpty()) {
            System.err.println("[Mebahel's Zombie Horde] ❌ No valid spawn positions found near: " + playerGroundPos);
            return;
        }

        BlockPos leaderPos = validPositions.remove(random.nextInt(validPositions.size()));
        HordeMemberModConfig.HordeComposition composition = getRandomHordeComposition(random, world, actualSpawnPosition(world, leaderPos));
        if (composition == null) {
            System.err.println("[Mebahel's Zombie Horde] No valid horde composition found for this dimension and biome. Skipping spawn.");
            return;
        }
        if (composition.biomes != null && !composition.biomes.isEmpty()) {
            var leaderBiome = world.getBiome(actualSpawnPosition(world, leaderPos)).unwrapKey();
            validPositions.removeIf(candidate -> !world.getBiome(actualSpawnPosition(world, candidate)).unwrapKey().equals(leaderBiome));
        }
        spawnPatrolLeader(composition, world, leaderPos, distantTarget, random, patrolId, difficultyLevel);

        int remaining = Math.min(numFollowers, validPositions.size());
        for (int i = 0; i < remaining; i++) {
            BlockPos spawnPos = validPositions.remove(random.nextInt(validPositions.size()));
            spawnPatrolMember(composition, world, 1, spawnPos, distantTarget, random, patrolId, difficultyLevel);
        }

        if (ZombieHordeModConfig.showHordeSpawningMessage) {
            String coords = leaderPos.getX() + " " + leaderPos.getY() + " " + leaderPos.getZ();
            Component clickableCoords = Component.literal("[" + coords + "]")
                    .setStyle(Style.EMPTY
                            .withColor(ChatFormatting.AQUA)
                            .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/tp @s " + coords))
                            .withHoverEvent(new net.minecraft.network.chat.HoverEvent(
                                    net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT,
                                    Component.literal("Click to teleport")
                            ))
                    );

            Component finalMsg = Component.literal("A horde has spawned at : ")
                    .append(clickableCoords)
                    .append("!");

            for (ServerPlayer p : world.players()) {
                p.displayClientMessage(finalMsg, false);
            }
        }
    }

    private static List<BlockPos> findValidSpawnPositionsAround(ServerLevel world, BlockPos center, int radius) {
        List<BlockPos> validPositions = new ArrayList<>();

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double distance = Math.sqrt(dx * dx + dz * dz);
                if (distance > radius) continue;

                BlockPos candidate = center.offset(dx, 0, dz);
                if (world.dimension() == Level.OVERWORLD) {
                    candidate = world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, candidate);
                }

                if (isValidSpawnPosition(world, candidate)) {
                    validPositions.add(candidate);
                }
            }
        }

        return validPositions;
    }

    private static boolean isValidSpawnPosition(ServerLevel world, BlockPos pos) {
        BlockPos below = pos.below();
        boolean validGround = world.getBlockState(below).isRedstoneConductor(world, below)
                && !world.getBlockState(below).getFluidState().isSource();
        boolean freeSpace = world.dimension() == Level.OVERWORLD
                ? world.getBlockState(pos).getCollisionShape(world, pos).isEmpty()
                    && world.getBlockState(pos.above()).getCollisionShape(world, pos.above()).isEmpty()
                : world.getBlockState(pos).isAir() && world.getBlockState(pos.above()).isAir();
        freeSpace = freeSpace && (world.dimension() == Level.OVERWORLD
                ? world.getBlockState(pos).getFluidState().isEmpty()
                    && world.getBlockState(pos.above()).getFluidState().isEmpty()
                : !world.getBlockState(pos).getFluidState().isSource());
        return validGround && freeSpace && (world.dimension() != Level.OVERWORLD || world.canSeeSky(pos));
    }

    private static BlockPos actualSpawnPosition(ServerLevel world, BlockPos pos) {
        return world.dimension() == Level.OVERWORLD ? pos : findSafeSpawnPosition(world, pos);
    }

    private static void spawnPatrolLeader(HordeMemberModConfig.HordeComposition composition, ServerLevel world, BlockPos groundPos,
                                          BlockPos distantTarget, Random random, UUID patrolId, int difficultyLevel) {
        EntityType<?> randomEntityType = getRandomEntityTypeFromComposition(random, composition);
        if (randomEntityType == null) {
            System.err.println("[Mebahel's Zombie Horde] Error: Invalid or unregistered entity type in horde composition.");
            return;
        }

        var leader = randomEntityType.create(world);
        if (leader == null) {
            System.err.println("[Mebahel's Zombie Horde] Error: Failed to create entity of type " + randomEntityType);
            return;
        }

        BlockPos leaderPos = actualSpawnPosition(world, groundPos);
        if (world.dimension() == Level.OVERWORLD && !isValidSpawnPosition(world, leaderPos)) return;
        leader.setPos(leaderPos.getX() + 0.5, leaderPos.getY(), leaderPos.getZ() + 0.5);

        if (leader instanceof Mob livingMember) {
            if (ZombieHordeModConfig.hordeMemberBonusHealth > 0) {
                livingMember.getAttribute(Attributes.MAX_HEALTH)
                        .setBaseValue(livingMember.getMaxHealth() + ZombieHordeModConfig.hordeMemberBonusHealth);
                livingMember.setHealth(livingMember.getMaxHealth());
            }
        }

        IPatrolData patrolData = (IPatrolData) leader;
        patrolData.setHordeEntityPatrolLeader(true);
        patrolData.setHordeEntityPatrolTarget(distantTarget);
        patrolData.setHordeEntityPatrolling(true);
        patrolData.setHordeEntityPatrolId(patrolId.toString());

        equipWithGear(leader, random, composition, difficultyLevel);

        // ✅ persistent 1m30
        markTemporaryPersistent(world, leader);

        // (optionnel) force chunk load au moment du spawn
        world.getChunk(leaderPos);

        world.addFreshEntity(leader);
    }

    private static void spawnPatrolMember(HordeMemberModConfig.HordeComposition composition, ServerLevel world, int entityNumber,
                                          BlockPos initialPos, BlockPos distantTarget, Random random, UUID patrolId, int difficultyLevel) {
        BlockPos currentSpawnPos = initialPos;

        for (int i = 0; i < entityNumber; i++) {
            EntityType<?> randomEntityType = getRandomEntityTypeFromComposition(random, composition);
            if (randomEntityType == null) {
                randomEntityType = EntityType.ZOMBIE;
                System.err.println("[Mebahel's Zombie Horde] Error: Invalid or unregistered entity type in horde composition.");
                continue;
            }

            var member = randomEntityType.create(world);
            if (member == null) {
                System.err.println("[Mebahel's Zombie Horde] Error: Failed to create entity of type " + randomEntityType);
                continue;
            }

            BlockPos memberSpawnPos = actualSpawnPosition(world, currentSpawnPos);
            if (world.dimension() == Level.OVERWORLD && !isValidSpawnPosition(world, memberSpawnPos)) continue;
            member.setPos(memberSpawnPos.getX() + 0.5, memberSpawnPos.getY(), memberSpawnPos.getZ() + 0.5);

            if (member instanceof Mob livingMember) {
                if (ZombieHordeModConfig.hordeMemberBonusHealth > 0) {
                    livingMember.getAttribute(Attributes.MAX_HEALTH)
                            .setBaseValue(livingMember.getMaxHealth() + ZombieHordeModConfig.hordeMemberBonusHealth);
                    livingMember.setHealth(livingMember.getMaxHealth());
                }
            }

            IPatrolData patrolData = (IPatrolData) member;
            patrolData.setHordeEntityPatrolTarget(distantTarget);
            patrolData.setHordeEntityPatrolling(true);
            patrolData.setHordeEntityPatrolId(patrolId.toString());

            equipWithGear(member, random, composition, difficultyLevel);

            // ✅ persistent 1m30
            markTemporaryPersistent(world, member);

            // (optionnel) force chunk load au moment du spawn
            world.getChunk(memberSpawnPos);

            world.addFreshEntity(member);
            currentSpawnPos = getOffsetPosition(currentSpawnPos, random);
        }
    }

    private static BlockPos findSafeSpawnPosition(ServerLevel world, BlockPos pos) {
        boolean isCeilingWorld = world.dimensionType().hasCeiling();
        int playerY = pos.getY();
        int maxAllowedY = isCeilingWorld ? 122 : world.getMaxBuildHeight() - 1;

        int startY = Math.min(playerY, maxAllowedY);
        int minY = world.getMinBuildHeight();

        System.out.println("[Zombie Horde][DEBUG] Finding safe spawn position in world: " + world.dimension().location());
        System.out.println("[Zombie Horde][DEBUG] hasCeiling = " + isCeilingWorld + ", startY = " + startY + ", maxY = " + maxAllowedY + ", minY = " + minY);

        // Étape 1 : montée limitée
        for (int y = startY; y <= maxAllowedY; y++) {
            BlockPos check = new BlockPos(pos.getX(), y, pos.getZ());
            boolean solidBelow = !world.getBlockState(check).isAir();
            boolean airAbove = world.getBlockState(check.above()).isAir();

            if (solidBelow && airAbove) {
                System.out.printf("[Zombie Horde][DEBUG] ✅ Valid upward spawn at Y=%d%n", y + 1);
                return check.above();
            }
        }

        // Étape 2 : descente
        for (int y = startY - 1; y >= minY; y--) {
            BlockPos check = new BlockPos(pos.getX(), y, pos.getZ());
            boolean solidBelow = !world.getBlockState(check).isAir();
            boolean airAbove = world.getBlockState(check.above()).isAir();

            if (solidBelow && airAbove) {
                System.out.printf("[Zombie Horde][DEBUG] ✅ Valid downward spawn at Y=%d%n", y + 1);
                return check.above();
            }
        }

        System.err.println("[Zombie Horde][WARN] ❌ No valid spawn position found. Using fallback: " + pos);
        return pos;
    }

    private static BlockPos getOffsetPosition(BlockPos basePos, Random random) {
        int offsetX = 5 + random.nextInt(5);
        int offsetZ = 5 + random.nextInt(5);

        if (random.nextBoolean()) offsetX = -offsetX;
        if (random.nextBoolean()) offsetZ = -offsetZ;

        return basePos.offset(offsetX, 0, offsetZ);
    }

    public static BlockPos setRandomPatrolTarget(ServerLevel world, BlockPos pos) {
        return setRandomPatrolTarget(world, pos, 0);
    }

    private static BlockPos setRandomPatrolTarget(ServerLevel world, BlockPos pos, int tries) {
        if (tries >= 10) {
            System.err.println("[Mebahel's Zombie Horde] Failed to find valid patrol target after 10 attempts.");
            return pos;
        }

        int x = 150 + world.random.nextInt(110);
        int z = 150 + world.random.nextInt(110);

        if (world.random.nextBoolean()) x = -x;
        if (world.random.nextBoolean()) z = -z;

        BlockPos roughTargetPos = new BlockPos(pos.getX() + x, world.getHeight(), pos.getZ() + z);
        BlockPos finalTargetPos = findTopSolidBlock(world, roughTargetPos);

        if (finalTargetPos.getY() == -64) {
            return setRandomPatrolTarget(world, pos, tries + 1);
        }

        return finalTargetPos;
    }

    private static BlockPos findTopSolidBlock(ServerLevel world, BlockPos pos) {
        return world.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    private static HordeMemberModConfig.HordeMobType getMobTypeFromComposition(Entity entity, HordeMemberModConfig.HordeComposition composition) {
        String mobId = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).toString();

        for (HordeMemberModConfig.HordeMobType mobType : composition.mobTypes) {
            if (mobType.id.equals(mobId)) {
                return mobType;
            }
        }

        return null;
    }

    // ✅ utilitaire weighted pick
    private static HordeMemberModConfig.WeaponConfig pickWeightedWeapon(Random random, List<HordeMemberModConfig.WeaponConfig> weapons) {
        int totalWeight = 0;
        for (HordeMemberModConfig.WeaponConfig w : weapons) {
            totalWeight += Math.max(0, w.getEffectiveWeight());
        }
        if (totalWeight <= 0) return null;

        int r = random.nextInt(totalWeight);
        for (HordeMemberModConfig.WeaponConfig w : weapons) {
            r -= Math.max(0, w.getEffectiveWeight());
            if (r < 0) return w;
        }
        return weapons.get(0);
    }

    private static void equipArmorSlot(LivingEntity living, Random random, EquipmentSlot slot,
                                       List<HordeMemberModConfig.ArmorPieceConfig> pieces, float chance) {
        if (pieces == null || pieces.isEmpty() || random.nextFloat() >= chance) return;

        int totalWeight = pieces.stream().mapToInt(piece -> Math.max(0, piece.weight)).sum();
        if (totalWeight <= 0) return;

        int value = random.nextInt(totalWeight);
        for (HordeMemberModConfig.ArmorPieceConfig piece : pieces) {
            value -= Math.max(0, piece.weight);
            if (value < 0) {
                if (piece.itemId != null) {
                    ResourceLocation itemId = ResourceLocation.tryParse(piece.itemId);
                    if (itemId != null) {
                        BuiltInRegistries.ITEM.getOptional(itemId).ifPresent(item -> living.setItemSlot(slot, new ItemStack(item)));
                    }
                }
                return;
            }
        }
    }

    private static void equipWithGear(Entity entity, Random random, HordeMemberModConfig.HordeComposition composition, int difficultyLevel) {
        if (!(entity instanceof LivingEntity living)) return;

        float armorChance = 0.06f * difficultyLevel;
        HordeMemberModConfig.HordeMobType mobType = getMobTypeFromComposition(entity, composition);
        if (mobType != null && mobType.armor != null) {
            if (mobType.spawnWithArmorProbability != null) armorChance = mobType.spawnWithArmorProbability;
            equipArmorSlot(living, random, EquipmentSlot.HEAD, mobType.armor.head, armorChance);
            equipArmorSlot(living, random, EquipmentSlot.CHEST, mobType.armor.chest, armorChance);
            equipArmorSlot(living, random, EquipmentSlot.LEGS, mobType.armor.legs, armorChance);
            equipArmorSlot(living, random, EquipmentSlot.FEET, mobType.armor.feet, armorChance);
        } else {
            if (random.nextFloat() < armorChance) living.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
            if (random.nextFloat() < armorChance) living.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.IRON_CHESTPLATE));
            if (random.nextFloat() < armorChance) living.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.IRON_LEGGINGS));
            if (random.nextFloat() < armorChance) living.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));
        }

        // --- PILLAGER / VINDICATOR ---
        if (entity.getType() == EntityType.PILLAGER || entity.getType() == EntityType.VINDICATOR) {
            if (mobType != null && mobType.weapons != null && !mobType.weapons.isEmpty()) {
                var picked = pickWeightedWeapon(random, mobType.weapons);
                if (picked != null) {
                    ItemStack weaponStack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(picked.itemId)));
                    living.setItemSlot(EquipmentSlot.MAINHAND, weaponStack);
                    return;
                }
            }

            if (entity.getType() == EntityType.PILLAGER) {
                living.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
            } else {
                living.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_AXE));
            }
            return;
        }

        // --- Autres mobs ---
        if (mobType != null && mobType.weapons != null && !mobType.weapons.isEmpty()) {
            if (random.nextFloat() < mobType.spawnWithWeaponProbability) {
                var picked = pickWeightedWeapon(random, mobType.weapons);
                if (picked != null) {
                    ItemStack weaponStack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(picked.itemId)));
                    living.setItemSlot(EquipmentSlot.MAINHAND, weaponStack);
                }
            }
        }
    }
}
