package emberfx;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.random.Random;
import org.lwjgl.glfw.GLFW;

public class EmberFX implements ClientModInitializer {
    private static final KeyBinding.Category CATEGORY =
        KeyBinding.Category.create(net.minecraft.util.Identifier.of("emberfx", "keys"));
    public static boolean enabled = true;
    public static boolean sparks = true;
    public static boolean halo = false, hat = false, wings = false;
    public static int density = 25, length = 8, fall = 8, slant = 2;
    public static int trailType = 0, ringType = 0, ringSize = 12, hitType = 1, hitCount = 20, sparkCount = 60;
    private static net.minecraft.particle.SimpleParticleType kind(int t) {
        return t == 0 ? ParticleTypes.FLAME : t == 1 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME;
    }
    public static boolean hud = true, trail = false, jumpCircle = true, hitFx = true,
        keys = true, effects = true;
    private static boolean wasOnGround = true, brightOn = false;
    public static boolean fullBright = false, noFire = false, noHurtCam = false;
    public static int swing = 0, hand = 0;
    public static int theme = 0;
    public static int accent() { return new int[]{0xFFFF6A1A, 0xFF4AC8FF, 0xFF7CFF4A}[theme]; }
    public static int dance = 0; // 0 = не танцуем

    private static int ping(net.minecraft.client.MinecraftClient mc) {
        var entry = mc.getNetworkHandler() == null ? null
            : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return entry == null ? 0 : entry.getLatency();
    }

    private static void ring(net.minecraft.client.MinecraftClient mc, net.minecraft.particle.ParticleEffect fx,
            double x, double y, double z, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            mc.world.addParticleClient(fx, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, 0, 0, 0);
        }
    }

    @Override
    public void onInitializeClient() {
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("EmberFX on/off", GLFW.GLFW_KEY_O, CATEGORY));
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("EmberFX menu", GLFW.GLFW_KEY_RIGHT_SHIFT, CATEGORY));
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
            net.minecraft.util.Identifier.of("emberfx", "hud"), (ctx, tick) -> {
            var mc = net.minecraft.client.MinecraftClient.getInstance();
            if (!hud || mc.player == null || mc.options.hudHidden) return;
            ctx.drawTextWithShadow(mc.textRenderer, "EmberFX | " + mc.getCurrentFps() + " fps | " + ping(mc) + " ms | "
                + mc.player.getBlockPos().toShortString(), 6, 6, accent());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.world == null || mc.isPaused() || p.age % 3 != 0) return;
            if (mc.options.getPerspective().isFirstPerson()) return;
            var dust = new net.minecraft.particle.DustParticleEffect(accent() & 0xFFFFFF, 0.5f);
            double x = p.getX(), y = p.getY() + p.getHeight(), z = p.getZ();
            if (halo) ring(mc, dust, x, y + 0.35, z, 0.3, 16);
            if (hat)
                for (int i = 0; i < 4; i++) ring(mc, dust, x, y + i * 0.1, z, 0.6 - i * 0.18, 20 - i * 5);
            if (wings) {
                double a = Math.toRadians(p.bodyYaw), bx = Math.sin(a), bz = -Math.cos(a);
                for (int side = -1; side <= 1; side += 2)
                    for (int i = 1; i <= 8; i++)
                        for (int j = 0; j < 3; j++) {
                            double w = i * 0.11 * side;
                            mc.world.addParticleClient(dust,
                                x + bx * 0.25 + Math.cos(a) * w,
                                p.getY() + 1.2 + Math.sin(i * 0.35) * 0.4 - j * 0.15 * (1 - i / 10.0),
                                z + bz * 0.25 + Math.sin(a) * w, 0, 0, 0);
                        }
            }
        });
        Random r = Random.create();
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((p, world, hand, target, hit) -> {
            if (hitFx && world.isClient())
                for (int i = 0; i < hitCount; i++)
                    world.addParticleClient(kind(hitType), target.getX(), target.getBodyY(0.6), target.getZ(),
                        r.nextGaussian() * 0.1, r.nextGaussian() * 0.1, r.nextGaussian() * 0.1);
            return net.minecraft.util.ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.world == null || mc.isPaused()) return;
            if (trail && p.getVelocity().horizontalLengthSquared() > 0.005)
                mc.world.addParticleClient(kind(trailType), p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
            if (jumpCircle && wasOnGround && !p.isOnGround() && p.getVelocity().y > 0)
                for (int i = 0; i < 40; i++) {
                    double a = i * Math.PI / 20;
                    mc.world.addParticleClient(kind(ringType), p.getX(), p.getY() + 0.05, p.getZ(),
                        Math.cos(a) * ringSize * 0.01, 0, Math.sin(a) * ringSize * 0.01);
                }
            wasOnGround = p.isOnGround();
            var nv = net.minecraft.entity.effect.StatusEffects.NIGHT_VISION;
            if (fullBright) {
                var cur = p.getStatusEffect(nv);
                if (cur == null || (brightOn && cur.getDuration() < 300))
                    { p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(nv, 600, 0, false, false, false)); brightOn = true; }
            } else if (brightOn) {
                p.removeStatusEffect(nv);
                brightOn = false;
            }
        });
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
            net.minecraft.util.Identifier.of("emberfx", "info"), (ctx, tick) -> {
            var mc = net.minecraft.client.MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            var font = mc.textRenderer;
            int y = 20;
            if (keys) {
                var o = mc.options;
                KeyBinding[] list = {o.forwardKey, o.leftKey, o.backKey, o.rightKey, o.jumpKey};
                int x = 6;
                for (KeyBinding k : list) {
                    String name = k.getBoundKeyLocalizedText().getString();
                    ctx.drawTextWithShadow(font, name, x, y, k.isPressed() ? accent() : 0xFFAAAAAA);
                    x += font.getWidth(name) + 6;
                }
                y += 14;
            }
            if (effects)
                for (var fx : mc.player.getStatusEffects()) {
                    String line = net.minecraft.client.resource.language.I18n.translate(fx.getTranslationKey())
                        + " " + (fx.getAmplifier() + 1) + (fx.isInfinite() ? "" : " - " + fx.getDuration() / 20 + " с");
                    ctx.drawTextWithShadow(font, line, 6, y, accent());
                    y += 11;
                }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.wasPressed()) mc.setScreen(new MenuScreen());
            if (!sparks || mc.world == null || mc.isPaused()) return;
            for (var e : mc.world.getEntities()) {
                if (e instanceof net.minecraft.entity.LivingEntity l && l.deathTime == 1)
                    for (int i = 0; i < sparkCount; i++)
                        mc.world.addParticleClient(ParticleTypes.FIREWORK,
                            l.getX(), l.getY() + r.nextDouble() * l.getHeight(), l.getZ(),
                            r.nextGaussian() * 0.12, r.nextDouble() * 0.2, r.nextGaussian() * 0.12);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.wasPressed()) enabled = !enabled;
            if (!enabled || mc.world == null || mc.player == null || mc.isPaused()) return;
            for (int i = 0; i < density; i++) {
                double x = mc.player.getX() + r.nextDouble() * 40 - 20;
                double y = mc.player.getY() + 4 + r.nextDouble() * 12;
                double z = mc.player.getZ() + r.nextDouble() * 40 - 20;
                // огненные полосы, летящие вниз
                for (int j = 0; j < length; j++)
                    mc.world.addParticleClient(ParticleTypes.FLAME, x - j * slant * 0.03, y + j * 0.14, z, slant * 0.1, -fall * 0.1, 0);
                if (i % 5 == 0)
                    mc.world.addParticleClient(ParticleTypes.FALLING_LAVA, x, y, z, 0, 0, 0);
            }
        });
    }
}package emberfx;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.random.Random;
import org.lwjgl.glfw.GLFW;

public class EmberFX implements ClientModInitializer {
    private static final KeyBinding.Category CATEGORY =
        KeyBinding.Category.create(net.minecraft.util.Identifier.of("emberfx", "keys"));
    public static boolean enabled = true;
    public static boolean sparks = true;
    public static boolean halo = false, hat = false, wings = false;
    public static int density = 25, length = 8, fall = 8, slant = 2;
    public static int trailType = 0, ringType = 0, ringSize = 12, hitType = 1, hitCount = 20, sparkCount = 60;
    private static net.minecraft.particle.SimpleParticleType kind(int t) {
        return t == 0 ? ParticleTypes.FLAME : t == 1 ? ParticleTypes.END_ROD : ParticleTypes.SOUL_FIRE_FLAME;
    }
    public static boolean hud = true, trail = false, jumpCircle = true, hitFx = true,
        keys = true, effects = true;
    private static boolean wasOnGround = true, brightOn = false;
    public static boolean fullBright = false, noFire = false, noHurtCam = false;
    public static int swing = 0, hand = 0;
    public static int theme = 0;
    public static int accent() { return new int[]{0xFFFF6A1A, 0xFF4AC8FF, 0xFF7CFF4A}[theme]; }
    public static int dance = 0; // 0 = не танцуем

    private static int ping(net.minecraft.client.MinecraftClient mc) {
        var entry = mc.getNetworkHandler() == null ? null
            : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        return entry == null ? 0 : entry.getLatency();
    }

    private static void ring(net.minecraft.client.MinecraftClient mc, net.minecraft.particle.ParticleEffect fx,
            double x, double y, double z, double radius, int points) {
        for (int i = 0; i < points; i++) {
            double a = i * Math.PI * 2 / points;
            mc.world.addParticleClient(fx, x + Math.cos(a) * radius, y, z + Math.sin(a) * radius, 0, 0, 0);
        }
    }

    @Override
    public void onInitializeClient() {
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("EmberFX on/off", GLFW.GLFW_KEY_O, CATEGORY));
        KeyBinding menu = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("EmberFX menu", GLFW.GLFW_KEY_RIGHT_SHIFT, CATEGORY));
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
            net.minecraft.util.Identifier.of("emberfx", "hud"), (ctx, tick) -> {
            var mc = net.minecraft.client.MinecraftClient.getInstance();
            if (!hud || mc.player == null || mc.options.hudHidden) return;
            ctx.drawTextWithShadow(mc.textRenderer, "EmberFX | " + mc.getCurrentFps() + " fps | " + ping(mc) + " ms | "
                + mc.player.getBlockPos().toShortString(), 6, 6, accent());
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.world == null || mc.isPaused() || p.age % 3 != 0) return;
            if (mc.options.getPerspective().isFirstPerson()) return;
            var dust = new net.minecraft.particle.DustParticleEffect(accent() & 0xFFFFFF, 0.5f);
            double x = p.getX(), y = p.getY() + p.getHeight(), z = p.getZ();
            if (halo) ring(mc, dust, x, y + 0.35, z, 0.3, 16);
            if (hat)
                for (int i = 0; i < 4; i++) ring(mc, dust, x, y + i * 0.1, z, 0.6 - i * 0.18, 20 - i * 5);
            if (wings) {
                double a = Math.toRadians(p.bodyYaw), bx = Math.sin(a), bz = -Math.cos(a);
                for (int side = -1; side <= 1; side += 2)
                    for (int i = 1; i <= 8; i++)
                        for (int j = 0; j < 3; j++) {
                            double w = i * 0.11 * side;
                            mc.world.addParticleClient(dust,
                                x + bx * 0.25 + Math.cos(a) * w,
                                p.getY() + 1.2 + Math.sin(i * 0.35) * 0.4 - j * 0.15 * (1 - i / 10.0),
                                z + bz * 0.25 + Math.sin(a) * w, 0, 0, 0);
                        }
            }
        });
        Random r = Random.create();
        net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((p, world, hand, target, hit) -> {
            if (hitFx && world.isClient())
                for (int i = 0; i < hitCount; i++)
                    world.addParticleClient(kind(hitType), target.getX(), target.getBodyY(0.6), target.getZ(),
                        r.nextGaussian() * 0.1, r.nextGaussian() * 0.1, r.nextGaussian() * 0.1);
            return net.minecraft.util.ActionResult.PASS;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            var p = mc.player;
            if (p == null || mc.world == null || mc.isPaused()) return;
            if (trail && p.getVelocity().horizontalLengthSquared() > 0.005)
                mc.world.addParticleClient(kind(trailType), p.getX(), p.getY() + 0.1, p.getZ(), 0, 0, 0);
            if (jumpCircle && wasOnGround && !p.isOnGround() && p.getVelocity().y > 0)
                for (int i = 0; i < 40; i++) {
                    double a = i * Math.PI / 20;
                    mc.world.addParticleClient(kind(ringType), p.getX(), p.getY() + 0.05, p.getZ(),
                        Math.cos(a) * ringSize * 0.01, 0, Math.sin(a) * ringSize * 0.01);
                }
            wasOnGround = p.isOnGround();
            var nv = net.minecraft.entity.effect.StatusEffects.NIGHT_VISION;
            if (fullBright) {
                var cur = p.getStatusEffect(nv);
                if (cur == null || (brightOn && cur.getDuration() < 300))
                    { p.addStatusEffect(new net.minecraft.entity.effect.StatusEffectInstance(nv, 600, 0, false, false, false)); brightOn = true; }
            } else if (brightOn) {
                p.removeStatusEffect(nv);
                brightOn = false;
            }
        });
        net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.addLast(
            net.minecraft.util.Identifier.of("emberfx", "hud"), (ctx, tick) -> {
            var mc = net.minecraft.client.MinecraftClient.getInstance();
            if (mc.player == null || mc.options.hudHidden) return;
            var font = mc.textRenderer;
            int y = 20;
            if (keys) {
                var o = mc.options;
                KeyBinding[] list = {o.forwardKey, o.leftKey, o.backKey, o.rightKey, o.jumpKey};
                int x = 6;
                for (KeyBinding k : list) {
                    String name = k.getBoundKeyLocalizedText().getString();
                    ctx.drawTextWithShadow(font, name, x, y, k.isPressed() ? accent() : 0xFFAAAAAA);
                    x += font.getWidth(name) + 6;
                }
                y += 14;
            }
            if (effects)
                for (var fx : mc.player.getStatusEffects()) {
                    String line = net.minecraft.client.resource.language.I18n.translate(fx.getTranslationKey())
                        + " " + (fx.getAmplifier() + 1) + (fx.isInfinite() ? "" : " - " + fx.getDuration() / 20 + " с");
                    ctx.drawTextWithShadow(font, line, 6, y, accent());
                    y += 11;
                }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (menu.wasPressed()) mc.setScreen(new MenuScreen());
            if (!sparks || mc.world == null || mc.isPaused()) return;
            for (var e : mc.world.getEntities()) {
                if (e instanceof net.minecraft.entity.LivingEntity l && l.deathTime == 1)
                    for (int i = 0; i < sparkCount; i++)
                        mc.world.addParticleClient(ParticleTypes.FIREWORK,
                            l.getX(), l.getY() + r.nextDouble() * l.getHeight(), l.getZ(),
                            r.nextGaussian() * 0.12, r.nextDouble() * 0.2, r.nextGaussian() * 0.12);
            }
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            while (toggle.wasPressed()) enabled = !enabled;
            if (!enabled || mc.world == null || mc.player == null || mc.isPaused()) return;
            for (int i = 0; i < density; i++) {
                double x = mc.player.getX() + r.nextDouble() * 40 - 20;
                double y = mc.player.getY() + 4 + r.nextDouble() * 12;
                double z = mc.player.getZ() + r.nextDouble() * 40 - 20;
                // огненные полосы, летящие вниз
                for (int j = 0; j < length; j++)
                    mc.world.addParticleClient(ParticleTypes.FLAME, x - j * slant * 0.03, y + j * 0.14, z, slant * 0.1, -fall * 0.1, 0);
                if (i % 5 == 0)
                    mc.world.addParticleClient(ParticleTypes.FALLING_LAVA, x, y, z, 0, 0, 0);
            }
        });
    }
}
