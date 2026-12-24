package dev.toin.zenith;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.toin.zenith.entity.Orogath;
import dev.toin.zenith.entity.ZBoss;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class ZenithCommands {
    private static final String[] NAMES = {"vesper", "heliarch", "orogath"};

    private ZenithCommands() {}

    static void register(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("zenith").requires(s -> s.hasPermission(2))
                .then(Commands.literal("spawn").then(Commands.argument("boss", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(NAMES, b))
                        .executes(c -> spawn(c.getSource(), StringArgumentType.getString(c, "boss")))))
                .then(Commands.literal("arena").then(Commands.argument("boss", StringArgumentType.word()).suggests((c, b) -> SharedSuggestionProvider.suggest(NAMES, b))
                        .executes(c -> {
                            String n = StringArgumentType.getString(c, "boss");
                            if (ZenithRegistry.boss(n) == null) return fail(c.getSource(), "commands.zenith.unknown");
                            Arenas.build(c.getSource().getLevel(), net.minecraft.core.BlockPos.containing(c.getSource().getPosition()).below(), n);
                            c.getSource().sendSuccess(() -> Component.translatable("commands.zenith.arena"), true);
                            return 1;
                        })))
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
                    int n = 0;
                    java.util.List<ZBoss> all = new java.util.ArrayList<>();
                    for (var x : c.getSource().getLevel().getAllEntities()) if (x instanceof ZBoss z) all.add(z);
                    for (ZBoss z : all) {
                        z.discard();
                        n++;
                    }
                    return n;
                })));
    }

    private static int fail(CommandSourceStack s, String key) {
        s.sendFailure(Component.translatable(key));
        return 0;
    }

    private static ZBoss near(CommandSourceStack s) {
        return Zenith.bossNear(s.getLevel(), s.getPosition(), 200);
    }

    private static int spawn(CommandSourceStack s, String name) {
        var type = ZenithRegistry.boss(name);
        if (type == null) return fail(s, "commands.zenith.unknown");
        double ahead = name.equals("orogath") ? 34 : name.equals("heliarch") ? 14 : 9;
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
}
