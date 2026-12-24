package dev.toin.zenith.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import dev.toin.zenith.Zenith;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.function.Consumer;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RegisterShadersEvent;

final class FxShaders {
    static ShaderInstance spark, beam, slash, decal, shell, astro, blackhole, blackholeGlow, galaxy, sky, sky2, ground, wall, blur, bloom, screen;

    private FxShaders() {}

    static void register(RegisterShadersEvent e) {
        add(e, "spark", s -> spark = s);
        add(e, "beam", s -> beam = s);
        add(e, "slash", s -> slash = s);
        add(e, "decal", s -> decal = s);
        add(e, "shell", s -> shell = s);
        add(e, "astro", s -> astro = s);
        add(e, "blackhole", s -> blackhole = s);
        add(e, "blackhole_glow", s -> blackholeGlow = s);
        add(e, "galaxy", s -> galaxy = s);
        add(e, "sky", s -> sky = s);
        add(e, "sky2", s -> sky2 = s);
        add(e, "ground", s -> ground = s);
        add(e, "wall", s -> wall = s);
        post(e, "blur", s -> blur = s);
        post(e, "bloom", s -> bloom = s);
        post(e, "screen", s -> screen = s);
    }

    private static void add(RegisterShadersEvent e, String n, Consumer<ShaderInstance> c) {
        load(e, n, DefaultVertexFormat.POSITION_TEX_COLOR, c);
    }

    private static void post(RegisterShadersEvent e, String n, Consumer<ShaderInstance> c) {
        load(e, n, DefaultVertexFormat.POSITION, c);
    }

    private static void load(RegisterShadersEvent e, String n, VertexFormat f, Consumer<ShaderInstance> c) {
        try {
            e.registerShader(new ShaderInstance(e.getResourceProvider(), Zenith.id(n), f), c);
        } catch (IOException x) {
            throw new UncheckedIOException(x);
        }
    }
}
