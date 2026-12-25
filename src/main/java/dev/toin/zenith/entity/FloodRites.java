package dev.toin.zenith.entity;

import dev.toin.zenith.ZenithSounds;
import dev.toin.zenith.api.BossEvent;
import dev.toin.zenith.net.Fx;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The turning points of her first three forms. Her health stops at each of them and goes on only when it is over:
 * the wings, the seals, the fury of the abyss and the chains of the dragon.
 */
final class FloodRites {
    private static final String[] ECHOES = {"cataclysm:coralssus", "cataclysm:ender_golem", "cataclysm:the_prowler", "cataclysm:ignited_revenant"};
    private final Ismare b;
    /** Turning points of this form that are behind her. */
    int step;
    private final LivingEntity[] echoes = new LivingEntity[4];
    private final boolean[] fallen = new boolean[4];
    private final List<ZProp> seals = new ArrayList<>();
    private final ZProp[] pylons = new ZProp[4];
    private final int[] cut = new int[4];
    private int total;
    /** What follows the current scene, one after another. */
    final List<String> next = new ArrayList<>();

    FloodRites(Ismare b) {
        this.b = b;
    }

    /** Share of health that nothing takes her below until the next turning point is over. */
    float gate() {
        return switch (b.phase()) {
            // She has to stand up again before the last quarter.
            case 1 -> step == 0 ? .55F : step == 1 ? .25F : 0;
            case 2 -> step == 0 ? .70F : step == 1 ? .36F : 0;
            case 3 -> step == 0 ? .58F : 0;
            default -> 0;
        };
    }

    String due() {
        float g = gate();
        if (g <= 0 || b.phase() == 1 && step > 0 || b.getHealth() > b.getMaxHealth() * g + .5F) return null;
        return switch (b.phase()) {
            case 1 -> "wings";
            case 2 -> step == 0 ? "seals" : "fury";
            default -> "chains";
        };
    }

    static boolean scene(String a) {
        return a != null && switch (a) {
            case "wings", "seals", "fury", "chains", "enough" -> true;
            default -> false;
        };
    }

    void start(String a) {
        b.clearLoose();
        b.arts.clear();
        b.veiled(false);
        b.host.dismiss();
        next.clear();
        b.begin(a);
        b.setDeltaMovement(Vec3.ZERO);
    }

    boolean tick(String a, int t) {
        switch (a) {
            case "wings" -> wings(t);
            case "enough" -> {
                if (t == 2) b.say("ismare.enough", 50);
                if (t == 10) b.sound(ZenithSounds.CHARGE.get(), 9, .7F);
                if (t == 24) {
                    step++;
                    Vec3 g = b.onGround(b.position());
                    b.fx(Fx.Kind.NOVA, b.center(), Vec3.ZERO, 26, 0, b.color(), 22);
                    b.fx(Fx.Kind.FLASH, g, Vec3.ZERO, .5, 0, 0xffffff, 12);
                    b.circle(g, 15, 9, 8, 2.4, .9);
                    b.arts.tide(12);
                    b.chunks(g, 12, 50);
                    b.sound(ZenithSounds.ISMARE_VOICE.get(), 14, .9F);
                    b.shake(1.6, 110, 24);
                }
                if (t == 46) b.endAttack();
            }
            case "seals" -> seals(t);
            case "fury" -> fury(t);
            case "chains" -> chains(t);
            default -> {
                return false;
            }
        }
        return true;
    }

    // ---- the wings ----
    private Vec3 corner(int i, double far) {
        return b.arts.within(b.home().add(ZBoss.dir(45 + i * 90).scale(Math.min(far, b.reach() * .55))));
    }

    private void wings(int t) {
        b.glide(b.home(), .2);
        b.setYRot(b.getYRot() + 1.2F);
        if (t == 2) {
            b.say("ismare.wings", 80);
            b.sound(ZenithSounds.ISMARE_VOICE.get(), 10, .8F);
            b.tell(BossEvent.Moment.WINGS);
            java.util.Arrays.fill(echoes, null);
            java.util.Arrays.fill(fallen, false);
        }
        for (int i = 0; i < 4; i++) if (t == 24 + i * 12) {
            Vec3 g = corner(i, 18);
            int c = Minion.WINGS[i];
            b.fx(Fx.Kind.PILLAR, g, Vec3.ZERO, .7, 0, c, 44);
            b.fx(Fx.Kind.GROUND, g.add(0, .1, 0), Vec3.ZERO, 4, 5, c, 80);
            b.soundAt(g, ZenithSounds.PILLAR.get(), 5, .8F + i * .1F);
            echoes[i] = echo(i, g);
        }
        if (t < 64) return;
        int down = 0;
        for (int i = 0; i < 4; i++) {
            LivingEntity e = echoes[i];
            int c = Minion.WINGS[i];
            if (!fallen[i] && e != null) Host.answer(e);
            if (!fallen[i] && (e == null || e.isRemoved() || !e.isAlive())) {
                // One wing is torn from her.
                fallen[i] = true;
                if (e != null && !(e instanceof Minion)) Host.leave(e);
                team(i, null, false);
                b.fx(Fx.Kind.FLASH, b.center(), Vec3.ZERO, .4, 0, c, 14);
                b.fx(Fx.Kind.NOVA, b.center(), Vec3.ZERO, 11, 0, c, 18);
                b.fx(Fx.Kind.BURST, b.center().add(0, 7, 0), Vec3.ZERO, 120, 1.6, c, 50);
                b.sound(ZenithSounds.SHATTER.get(), 8, .8F + i * .08F);
                b.shake(.7, 100, 14);
            }
            if (fallen[i]) {
                down++;
                continue;
            }
            if (t % 20 == 0) {
                b.fx(Fx.Kind.LINK, b.center(), e.position(), .24, e.getId(), c, 21);
                // A borrowed guard that cannot be put down does not hold the fight for ever.
                if (t > 1800 && !(e instanceof Minion)) e.setHealth(Math.min(e.getHealth(), e.getMaxHealth() * (1 - (t - 1800) / 500F)));
                if (e.getY() < b.home().y - 12 || e.position().subtract(b.home()).horizontalDistance() > b.reach() + 4) {
                    Vec3 g = corner(i, 18);
                    e.teleportTo(g.x, g.y + .1, g.z);
                }
                if (e instanceof Mob m && !(m instanceof Minion) && (m.getTarget() == null || !m.getTarget().isAlive())) Host.hunt(m);
            }
        }
        if (t % 10 == 4) b.goal("echoes", 0, down, 4);
        if (down == 4) {
            step++;
            b.goal("strike", 165, 0, 0);
            b.say("ismare.fallen", 60);
            b.tell(BossEvent.Moment.WINGS_FALLEN);
            next.add("enough");
            b.collapse(0);
            return;
        }
        if (t % 110 == 80) b.arts.lances(2);
        if (t % 260 == 200) b.arts.tide(12);
    }

    private LivingEntity echo(int i, Vec3 g) {
        int n = Math.max(1, b.party().size());
        LivingEntity e = Host.kind(ECHOES[i]) == null ? null : Host.summon(b, ECHOES[i], g);
        if (e == null) {
            Minion m = b.minion(2, g);
            if (m == null) return null;
            m.wing(i);
            m.getAttribute(Attributes.MAX_HEALTH).setBaseValue((70 + 30 * (n - 1)) * dev.toin.zenith.ZenithConfig.health());
            m.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(9);
            m.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(.5);
            m.setHealth(m.getMaxHealth());
            e = m;
        } else {
            // A borrowed creature shines in the colour of its wing.
            e.setGlowingTag(true);
            e.addTag(Host.ECHO);
            team(i, e, true);
        }
        return e;
    }

    private void team(int i, LivingEntity e, boolean in) {
        if (!(b.level() instanceof ServerLevel w)) return;
        var board = w.getScoreboard();
        String n = "zenith_wing" + i;
        var t = board.getPlayerTeam(n);
        if (in) {
            if (t == null) t = board.addPlayerTeam(n);
            t.setColor(new net.minecraft.ChatFormatting[] {net.minecraft.ChatFormatting.AQUA, net.minecraft.ChatFormatting.GREEN, net.minecraft.ChatFormatting.LIGHT_PURPLE, net.minecraft.ChatFormatting.GOLD}[i]);
            board.addPlayerToTeam(e.getStringUUID(), t);
        } else if (t != null) board.removePlayerTeam(t);
    }

    // ---- the seals ----
    private void seals(int t) {
        b.glide(b.home(), .2);
        Vec3 h = b.home();
        if (t == 2) {
            b.say("ismare.seals", 80);
            b.sound(ZenithSounds.ISMARE_VOICE.get(), 10, .75F);
            b.fx(Fx.Kind.DOME, b.position().add(0, 4, 0), Vec3.ZERO, 6.4, 0, 0x3d8bff, 640);
            b.tell(BossEvent.Moment.SEALS);
            int n = Math.max(1, b.party().size());
            total = Math.min(6, 3 + (n - 1) / 2);
            for (int i = 0; i < total; i++) {
                ZProp s = b.prop(ZProp.SEAL, ring(i, t), 26 + 12 * n);
                s.slot = i;
                seals.add(s);
            }
            b.sound(ZenithSounds.CHIME.get(), 9, .7F);
        }
        for (int i = 0; i < seals.size(); i++) {
            ZProp s = seals.get(i);
            s.sail(ring(s.slot, t), 0);
            if (t % 20 == 3) b.fx(Fx.Kind.LINK, b.center(), s.position(), .28, s.getId(), 0x58b4ff, 21);
        }
        if (t % 10 == 4) b.goal("seals", 640 - t, total - seals.size(), total);
        if (t > 40 && t % 55 == 0) for (LivingEntity p : b.prey(80)) b.arts.jet(ZBoss.lead(p, 12), 20, 2.6, 12);
        if (t > 60 && t % 130 == 0) b.arts.lances(1);
        if (seals.isEmpty() && t > 10) {
            step++;
            b.fx(Fx.Kind.NOVA, b.center(), Vec3.ZERO, 16, 0, 0x58b4ff, 20);
            b.fx(Fx.Kind.DOME, b.position().add(0, 4, 0), Vec3.ZERO, .1, 0, 0x3d8bff, 1);
            b.sound(ZenithSounds.SHATTER.get(), 12, .7F);
            b.goal("strike", 100, 0, 0);
            b.tell(BossEvent.Moment.SEALS_BROKEN);
            b.collapse(100);
            return;
        }
        if (t >= 640) {
            // She drinks what is left of them.
            step++;
            for (ZProp s : seals) {
                b.fx(Fx.Kind.BEAM, s.position().add(0, 2, 0), b.center(), .9, 0, 0x58b4ff, 24);
                s.discard();
            }
            seals.clear();
            b.heal(b.getMaxHealth() * .1F);
            b.fx(Fx.Kind.FLASH, h, Vec3.ZERO, .5, 0, 0x58b4ff, 16);
            b.goal("", 0, 0, 0);
            b.tell(BossEvent.Moment.SEALS_LOST);
            next.add("scream");
            next.add("eruption");
            b.begin("tide");
        }
    }

    private Vec3 ring(int i, int t) {
        Vec3 g = b.home().add(ZBoss.dir(i * 360F / Math.max(1, total) + t * .9F).scale(Math.min(12, b.reach() * .42)));
        return b.arts.within(g).add(0, .5 + .4 * Math.sin(t * .1 + i), 0);
    }

    void broken(ZProp p) {
        if (seals.remove(p)) {
            b.fx(Fx.Kind.FLASH, p.position(), Vec3.ZERO, .25, 0, 0x58b4ff, 10);
            b.goal("seals", 640 - b.attackTick, total - seals.size(), total);
            return;
        }
        for (int i = 0; i < 4; i++) if (pylons[i] == p) {
            pylons[i] = null;
            cut[i] = b.attackTick;
            b.fx(Fx.Kind.RIPPLE, p.position(), Vec3.ZERO, .9, 0, 0, 16);
            b.shake(.8, 110, 14);
        }
    }

    // ---- the abyss ----
    private void fury(int t) {
        if (t == 2) {
            b.say("ismare.fury", 70);
            b.sound(ZenithSounds.RUMBLE.get(), 12, .6F);
            b.fx(Fx.Kind.TINT, b.center(), Vec3.ZERO, .5, 0, 0x7a0a18, 100);
            b.tell(BossEvent.Moment.FURY);
        }
        if (t < 88 && t % 8 == 0) {
            b.shake(.2 + t * .012, 120, 10);
            b.chunks(b.onGround(b.position()), 4 + t * .12, 4 + t / 8);
        }
        if (t < 80 && t % 10 == 0) b.sound(ZenithSounds.HEART.get(), 6, .8F + t * .006F);
        if (t == 90) {
            step++;
            b.rage(true);
            Vec3 g = b.onGround(b.position());
            b.fx(Fx.Kind.FLASH, b.center(), Vec3.ZERO, 1, 0, 0xffffff, 22);
            b.fx(Fx.Kind.NOVA, b.center(), Vec3.ZERO, 40, 0, Ismare.ABYSS, 28);
            b.fx(Fx.Kind.RIPPLE, b.center(), Vec3.ZERO, 2, 0, 0, 30);
            b.circle(g, 12, 9, 10, 2.2, .9);
            b.arts.tide(13);
            b.chunks(g, 14, 60);
            b.sound(ZenithSounds.ISMARE_VOICE.get(), 16, .6F);
            b.sound(ZenithSounds.THUNDER.get(), 14, .5F);
            b.shake(2, 140, 30);
        }
    }

    // ---- the chains ----
    private void chains(int t) {
        b.glide(b.home(), .2);
        int n = b.party().size();
        if (t == 2) {
            b.say("ismare.chains", 80);
            b.sound(ZenithSounds.ISMARE_VOICE.get(), 12, .7F);
            b.bind();
            b.tell(BossEvent.Moment.CHAINS);
            java.util.Arrays.fill(cut, -1);
        }
        for (int i = 0; i < 4; i++) if (t == 20 + i * 8) pylon(i, Math.max(1, n));
        if (t < 60) return;
        int down = 0, wait = 0;
        for (int i = 0; i < 4; i++) {
            int mate = (i + 2) % 4;
            if (pylons[i] != null) {
                if (t % 10 == 0) b.chain(pylons[i].position().add(0, 6.6, 0));
                if (t % 20 == 0 && pylons[mate] != null) b.fx(Fx.Kind.BEAM, pylons[i].position().add(0, 6.6, 0), pylons[mate].position().add(0, 6.6, 0), .12, 0, i % 2 == 0 ? Ismare.VEIL : 0xff7ad2, 22);
                continue;
            }
            down++;
            if (n > 1 && pylons[mate] != null) {
                int left = 200 - (t - cut[i]);
                wait = wait == 0 ? left : Math.min(wait, left);
                if (left <= 0) {
                    // Its partner still stands: the chain closes again.
                    pylon(i, n);
                    down--;
                    b.say("ismare.again", 50);
                }
            }
        }
        if (t % 10 == 4) b.goal(wait > 0 ? "pair" : "chains", Math.max(0, wait), down, 4);
        if (down == 4) {
            step++;
            b.free();
            b.say("ismare.free", 80);
            b.goal("dragon", 120, 0, 0);
            b.tell(BossEvent.Moment.DRAGON_FREE);
            b.collapse(120);
            return;
        }
        if (t % 95 == 70) b.arts.lances(2);
        if (t % 40 == 0 && b.arts.any(b.getTarget()) instanceof LivingEntity e) b.arts.jet(ZBoss.lead(e, 10), 20, 2.8, 12);
        if (t % 300 == 260) b.arts.tide(12);
    }

    private void pylon(int i, int n) {
        Vec3 g = b.arts.within(b.home().add(ZBoss.dir(i * 90).scale(Math.min(17, b.reach() * .5))));
        pylons[i] = b.prop(ZProp.PYLON, g, 34 + 16 * n);
        b.fx(Fx.Kind.PILLAR, g, Vec3.ZERO, 1.8, 0, Ismare.VEIL, 40);
        b.soundAt(g, ZenithSounds.CLANG.get(), 6, .5F);
        b.chunks(g, 3, 12);
    }

    /** Everything that a scene left behind. */
    void clear() {
        for (int i = 0; i < 4; i++) if (echoes[i] != null) {
            Host.leave(echoes[i]);
            team(i, null, false);
        }
        java.util.Arrays.fill(echoes, null);
        for (ZProp p : seals) p.discard();
        seals.clear();
        for (int i = 0; i < 4; i++) {
            if (pylons[i] != null) pylons[i].discard();
            pylons[i] = null;
        }
        next.clear();
    }
}
