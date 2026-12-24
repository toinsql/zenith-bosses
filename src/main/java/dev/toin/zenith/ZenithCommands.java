package dev.toin.zenith;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import dev.toin.zenith.api.ZenithApi;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.ZBoss;
import dev.toin.zenith.shrine.ShrineEntity;
import dev.toin.zenith.shrine.Site;
import dev.toin.zenith.shrine.Sites;
import dev.toin.zenith.trial.Trial;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

public final class ZenithCommands {
    private static final ArrayDeque<Runnable> JOBS = new ArrayDeque<>();

    private ZenithCommands() {}

    static void register(RegisterCommandsEvent e) {
        var boss = Commands.argument("boss", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(ZenithRegistry.BOSSES.keySet(), b));
        var site = Commands.argument("boss", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(Sites.NAMES, b));
        e.getDispatcher().register(Commands.literal("zenith").requires(s -> s.hasPermission(2))
                .then(Commands.literal("spawn").then(boss.executes(c -> spawn(c.getSource(), StringArgumentType.getString(c, "boss")))))
                .then(Commands.literal("arena").then(site.executes(c -> {
                    int who = Sites.NAMES.indexOf(StringArgumentType.getString(c, "boss"));
                    if (who < 0) return fail(c.getSource(), "commands.zenith.unknown");
                    place(c.getSource().getLevel(), BlockPos.containing(c.getSource().getPosition()).below(), who);
                    c.getSource().sendSuccess(() -> Component.translatable("commands.zenith.arena"), true);
                    return 1;
                })))
                .then(Commands.literal("scatter").then(Commands.argument("radius", IntegerArgumentType.integer(200, 20000)).executes(c -> scatter(c.getSource(), IntegerArgumentType.getInteger(c, "radius")))))
                .then(Commands.literal("awaken").executes(c -> {
                    ServerLevel w = c.getSource().getLevel();
                    ShrineEntity best = null;
                    for (int i = 0; i < 10; i++) {
                        ShrineEntity x = ShrineEntity.near(w, BlockPos.containing(c.getSource().getPosition()), 64, i);
                        if (x != null && (best == null || x.getBlockPos().distToCenterSqr(c.getSource().getPosition()) < best.getBlockPos().distToCenterSqr(c.getSource().getPosition()))) best = x;
                    }
                    if (best == null) return fail(c.getSource(), "commands.zenith.none");
                    var p = c.getSource().getPlayer();
                    best.force(p != null ? p : w.getNearestPlayer(best.getBlockPos().getX(), best.getBlockPos().getY(), best.getBlockPos().getZ(), 120, false));
                    return 1;
                }))
                .then(Commands.literal("goddess")
                        .then(Commands.literal("here").executes(c -> throne(c, 40)).then(Commands.argument("radius", IntegerArgumentType.integer(14, 90)).executes(c -> throne(c, IntegerArgumentType.getInteger(c, "radius")))))
                        .then(Commands.literal("awaken").executes(c -> ZenithApi.awakenGoddess(c.getSource().getServer()) != null ? 1 : fail(c.getSource(), "commands.zenith.throne.none")))
                        .then(Commands.literal("phase").then(Commands.argument("phase", IntegerArgumentType.integer(3, 4)).executes(c -> Trial.jump(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "phase")) ? 1 : 0))))
                .then(Commands.literal("attack").then(Commands.argument("clip", StringArgumentType.word()).suggests((c, b) -> {
                    ZBoss z = near(c.getSource());
                    return z == null ? b.buildFuture() : SharedSuggestionProvider.suggest(java.util.Arrays.stream(z.animator.rig.clips).map(k -> k.name), b);
                }).executes(c -> {
                    ZBoss z = near(c.getSource());
                    String a = StringArgumentType.getString(c, "clip");
                    if (z == null || !z.hasClip(a)) return fail(c.getSource(), "commands.zenith.none");
                    z.forceAttack(a);
                    return 1;
                })))
                .then(Commands.literal("break").then(Commands.argument("sigil", IntegerArgumentType.integer(0, 4)).executes(c -> {
                    if (!(near(c.getSource()) instanceof Orogath o)) return fail(c.getSource(), "commands.zenith.none");
                    o.debugBreak(IntegerArgumentType.getInteger(c, "sigil"));
                    return 1;
                })))
                .then(Commands.literal("clear").executes(c -> {
                    List<ZBoss> all = new ArrayList<>();
                    for (var x : c.getSource().getLevel().getAllEntities()) if (x instanceof ZBoss z) all.add(z);
                    all.forEach(ZBoss::discard);
                    return all.size();
                })));
    }

    private static int fail(CommandSourceStack s, String key) {
        s.sendFailure(Component.translatable(key));
        return 0;
    }

    private static ZBoss near(CommandSourceStack s) {
        return Zenith.bossNear(s.getLevel(), s.getPosition(), 200);
    }

    private static int throne(CommandContext<CommandSourceStack> c, int radius) {
        ZenithApi.setGoddessPlace(c.getSource().getLevel(), c.getSource().getPosition(), radius);
        c.getSource().sendSuccess(() -> Component.translatable("commands.zenith.throne", radius), true);
        return 1;
    }

    private static int spawn(CommandSourceStack s, String name) {
        var type = ZenithRegistry.boss(name);
        if (type == null) return fail(s, "commands.zenith.unknown");
        double ahead = switch (name) {
            case "orogath" -> 34;
            case "maravel" -> 22;
            case "ismare" -> 18;
            case "titan" -> 0;
            case "vesper", "noctavar", "mordrake" -> 9;
            default -> 14;
        };
        return summon(s.getLevel(), type, s.getPosition(), s.getRotation().y, ahead) != null ? 1 : 0;
    }

    public static ZBoss summon(ServerLevel level, net.minecraft.world.entity.EntityType<? extends ZBoss> type, Vec3 from, float yaw, double ahead) {
        ZBoss b = type.create(level);
        if (b == null) return null;
        Vec3 p = from.add(ZBoss.dir(yaw).scale(ahead));
        b.moveTo(p.x, b.ground(p.x, p.z, from.y + 6), p.z, yaw + 180, 0);
        level.addFreshEntity(b);
        b.awaken();
        return b;
    }

    // ---- places ----
    public static void place(ServerLevel w, BlockPos floor, int who) {
        // A place set over another one takes over: two shrines in one arena would both answer.
        for (int i = 0; i < 10; i++) {
            ShrineEntity old = ShrineEntity.near(w, floor, 32, i);
            if (old != null) w.removeBlock(old.getBlockPos(), false);
        }
        Site s = Sites.of(who, floor.asLong() ^ w.getSeed());
        s.write(w, floor, null);
    }

    static void tick(ServerTickEvent.Post e) {
        if (JOBS.isEmpty() || e.getServer().getTickCount() % 8 != 0) return;
        JOBS.poll().run();
    }

    /** Puts one place of each boss somewhere around the source. For worlds whose terrain generator leaves structures out. */
    private static int scatter(CommandSourceStack src, int radius) {
        ServerLevel w = src.getLevel();
        BlockPos c = BlockPos.containing(src.getPosition());
        List<BlockPos> taken = new ArrayList<>();
        RandomSource r = RandomSource.create();
        for (int i = 0; i < 10; i++) {
            int who = i;
            JOBS.add(() -> seek(src, w, c, radius, who, taken, r, 0));
        }
        src.sendSuccess(() -> Component.translatable("commands.zenith.scatter"), true);
        return 1;
    }

    private static void seek(CommandSourceStack src, ServerLevel w, BlockPos c, int radius, int who, List<BlockPos> taken, RandomSource r, int round) {
        var gen = w.getChunkSource().getGenerator();
        var state = w.getChunkSource().randomState();
        int sea = w.getSeaLevel(), R = Sites.radius(who) - 6;
        for (int i = 0; i < 160; i++) {
            double a = r.nextDouble() * Math.TAU, d = Math.max(120, radius * Math.sqrt(r.nextDouble()));
            int x = c.getX() + (int) (Math.cos(a) * d), z = c.getZ() + (int) (Math.sin(a) * d);
            if (!w.getWorldBorder().isWithinBounds(new BlockPos(x, 0, z)) || taken.stream().anyMatch(p -> p.distSqr(new BlockPos(x, p.getY(), z)) < 150 * 150)) continue;
            boolean wet = gen.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, w, state) < sea - 4;
            if (wet != Sites.ocean(who)) continue;
            int y = level(w, x, z, R, sea, Sites.ocean(who));
            if (y == Integer.MIN_VALUE) {
                if (i > 24) break;
                continue;
            }
            BlockPos o = new BlockPos(x, y, z);
            place(w, o, who);
            taken.add(o);
            src.sendSuccess(() -> Component.translatable("commands.zenith.scatter.done", Component.translatable("entity.zenith." + Sites.NAMES.get(who)), x, y + 1, z), true);
            return;
        }
        if (round < 12) JOBS.add(() -> seek(src, w, c, radius, who, taken, r, round + 1));
        else src.sendFailure(Component.translatable("commands.zenith.scatter.fail", Component.translatable("entity.zenith." + Sites.NAMES.get(who))));
    }

    /** Height of the floor at a real spot, or MIN_VALUE when the ground does not suit it. */
    private static int level(ServerLevel w, int x, int z, int R, int sea, boolean ocean) {
        int sum = 0, min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, wet = 0;
        for (int i = 0; i < 9; i++) {
            double a = i * Math.PI / 4, d = i == 8 ? 0 : R;
            int px = x + (int) (Math.cos(a) * d), pz = z + (int) (Math.sin(a) * d);
            w.getChunk(px >> 4, pz >> 4);
            int h = w.getHeight(Heightmap.Types.OCEAN_FLOOR, px, pz) - 1;
            if (h < sea - 1) wet++;
            sum += h;
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        if (ocean) return wet < 9 || max > sea - 4 ? Integer.MIN_VALUE : sea;
        return wet > 1 || max - min > 26 ? Integer.MIN_VALUE : Math.max(sea + 1, sum / 9);
    }
}
