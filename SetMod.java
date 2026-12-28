package setmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Arm;
import net.minecraft.util.Identifier;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class SetMod implements ClientModInitializer {
    public static final java.util.Map<java.util.UUID, Integer> POPS = new java.util.HashMap<>();
    private LivingEntity target;
    private float lastHp, lastHit, total;
    private int showTicks, hitTicks;
    private static final String[] NAMES = {"Mod", "Serca", "Zbroja", "Zadane serca", "Prawa reka", "Lewa reka", "Totemy", "Efekty"};
    private final boolean[] on = {true, true, true, true, true, true, true, true};
    private final int[] px = {-170, -170, -170, -170, -170, -170, -170, -170};
    private final int[] lx = new int[8];
    private final int[] py = {98, 110, 166, 154, 198, 218, 126, 58};
    private final int[] w = new int[8], h = new int[8];
    private int posX, posY;
    private int right, bottom;
    private static final String[] COLOR_NAMES = {"czerwona", "zielona", "niebieska", "zolta", "biala"};
    private static final int[] COLORS = {0xFFFF0000, 0xFF00FF00, 0xFF3060FF, 0xFFFFFF00, 0xFFFFFFFF};
    private int color = 0, thick = 2, textColor = 4;
    private final java.util.Map<String, int[]> effPos = new java.util.HashMap<>();
    private final java.util.Map<String, int[]> effBoxes = new java.util.HashMap<>();
    private final Path file = FabricLoader.getInstance().getConfigDir().resolve("setmod.properties");

    @Override
    public void onInitializeClient() {
        load();
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "setmod", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_EQUAL, KeyBinding.Category.MISC));

        AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
            if (world.isClient() && entity instanceof LivingEntity living) {
                if (living != target) {
                    target = living;
                    total = 0;
                    lastHit = 0;
                    lastHp = hp(living);
                }
                showTicks = 200;
                hitTicks = 15;
            }
            return ActionResult.PASS;
        });

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggle.wasPressed()) client.setScreen(new Menu());
            if (client.world == null) {
                target = null;
                POPS.clear();
            }
            if (target == null) return;
            float now = hp(target);
            if (hitTicks > 0 && now < lastHp) {
                lastHit = lastHp - now;
                total += lastHit;
                hitTicks = 0;
            }
            lastHp = now;
            if (hitTicks > 0) hitTicks--;
            if (--showTicks <= 0) target = null;
        });

        HudElementRegistry.addLast(Identifier.of("setmod", "hud"), (context, tick) -> {
            if (on[0] && !(MinecraftClient.getInstance().currentScreen instanceof Menu)) render(context, target, false);
        });
    }

    private void heart(DrawContext context, String name, int x, int y) {
        context.drawGuiTexture(RenderPipelines.GUI_TEXTURED, Identifier.ofVanilla("hud/heart/" + name), x, y, 9, 9);
        right = Math.max(right, x + 9);
        bottom = Math.max(bottom, y + 9);
    }

    private static float hp(LivingEntity e) {
        return e.getHealth() + e.getAbsorptionAmount();
    }

    private void render(DrawContext context, LivingEntity target, boolean preview) {
        int left = 100000, top = 100000, maxX = 0, maxY = 0;
        effBoxes.clear();
        for (int i = 0; i < 8; i++) {
            w[i] = h[i] = 0;
            if (i > 0 && !on[i]) continue;
            if (target == null && i != 7) continue;
            posX = px[i];
            if (posX < 0) posX += context.getScaledWindowWidth();
            if (i == 7 && px[7] == -170) {
                var me = MinecraftClient.getInstance().player;
                int count = me == null ? 0 : (int) me.getStatusEffects().stream().filter(e -> !effPos.containsKey(e.getTranslationKey())).count();
                int edge = maxX > 0 ? maxX : context.getScaledWindowWidth() - 6;
                posX = edge - Math.max(1, count) * 30 + 4;
            }
            right = lx[i] = posX;
            posY = bottom = py[i];
            element(context, target, i);
            if (preview && right == posX) text(context, NAMES[i == 0 ? 0 : i], posX, posY);
            if (right == posX) continue;
            w[i] = right - posX;
            h[i] = bottom - posY;
            if (preview) border(context);
            left = Math.min(left, posX);
            top = Math.min(top, posY);
            maxX = Math.max(maxX, right);
            maxY = Math.max(maxY, bottom);
        }
        if (!preview && maxX > 0) {
            posX = left;
            posY = top;
            right = maxX;
            bottom = maxY;
            border(context);
        }
    }

    private void element(DrawContext context, LivingEntity target, int i) {
        ClientPlayerEntity me = MinecraftClient.getInstance().player;
        int x = posX, y = posY;
        boolean rightIsMain = target != null && target.getMainArm() == Arm.RIGHT;
        if (i == 0) {
            String name = target.getName().getString();
            text(context, name, x, y);
        } else if (i == 1) {
            int red = (int) Math.ceil(target.getHealth());
            int gold = (int) Math.ceil(target.getAbsorptionAmount());
            int slots = (int) Math.ceil(target.getMaxHealth() / 2);
            int all = slots + (gold + 1) / 2;
            for (int n = 0; n < all; n++) {
                int hx = x + n % 10 * 8, hy = y + n / 10 * 10;
                heart(context, "container", hx, hy);
                int left = n < slots ? red - n * 2 : gold - (n - slots) * 2;
                String type = n < slots ? "" : "absorbing_";
                if (left >= 2) heart(context, type + "full", hx, hy);
                else if (left == 1) heart(context, type + "half", hx, hy);
            }
        } else if (i == 2) {
            EquipmentSlot[] armor = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            int ax = x;
            for (EquipmentSlot slot : armor) {
                ItemStack stack = target.getEquippedStack(slot);
                if (stack.isEmpty()) continue;
                context.drawItem(stack, ax, y);
                context.drawStackOverlay(MinecraftClient.getInstance().textRenderer, stack, ax, y);
                if (stack.isDamageable()) text(context, "" + (stack.getMaxDamage() - stack.getDamage()), ax, y + 18);
                right = Math.max(right, ax + 16);
                bottom = Math.max(bottom, y + 16);
                ax += 30;
            }
        } else if (i == 3) {
            text(context, String.format("Zadajesz: %.1f, razem: %.1f", lastHit / 2, total / 2), x, y);
        } else if (i == 4) {
            item(context, "Prawa: ", target.getEquippedStack(rightIsMain ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND), y);
        } else if (i == 5) {
            item(context, "Lewa: ", target.getEquippedStack(rightIsMain ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND), y);
        } else if (i == 6 && me != null) {
            text(context, "Totemy: " + me.getInventory().count(Items.TOTEM_OF_UNDYING), x, y);
            text(context, "Padniete totemy: " + POPS.getOrDefault(target.getUuid(), 0), x, y + 11);
        } else if (i == 7 && me != null) {
            for (var effect : me.getStatusEffects()) {
                int sec = effect.getDuration() / 20;
                String time = effect.isInfinite() ? "--" : String.format("%d:%02d", sec / 60, sec % 60);
                String key = effect.getTranslationKey();
                int[] own = effPos.get(key);
                int ex = own == null ? x : own[0], ey = own == null ? y : own[1];
                int oldRight = right, oldBottom = bottom;
                context.fill(ex, ey, ex + 26, ey + 26, 0x90000000);
                context.drawGuiTexture(RenderPipelines.GUI_TEXTURED,
                        InGameHud.getEffectTexture(effect.getEffectType()), ex + 4, ey + 4, 18, 18);
                text(context, time, ex, ey + 28);
                effBoxes.put(key, new int[]{ex, ey});
                if (own == null) {
                    right = Math.max(right, ex + 26);
                    x += 30;
                } else {
                    int oldX = posX, oldY = posY;
                    posX = ex;
                    posY = ey;
                    right = ex + 26;
                    bottom = ey + 37;
                    border(context);
                    posX = oldX;
                    posY = oldY;
                    right = oldRight;
                    bottom = oldBottom;
                }
            }
        }
    }

    private void border(DrawContext context) {
        int l = posX - 6, t = posY - 6, r = right + 6, b = bottom + 6, c = COLORS[color];
        context.fill(l, t, r, t + thick, c);
        context.fill(l, b - thick, r, b, c);
        context.fill(l, t, l + thick, b, c);
        context.fill(r - thick, t, r, b, c);
    }

    private int item(DrawContext context, String label, ItemStack stack, int y) {
        if (stack.isEmpty()) return y;
        String s = label + stack.getName().getString();
        context.drawItem(stack, posX, y);
        context.drawStackOverlay(MinecraftClient.getInstance().textRenderer, stack, posX, y);
        bottom = Math.max(bottom, y + 16);
        text(context, s, posX + 20, y + 4);
        return y + 18;
    }

    private void text(DrawContext context, String s, int x, int y) {
        context.drawTextWithShadow(MinecraftClient.getInstance().textRenderer, s, x, y, COLORS[textColor]);
        right = Math.max(right, x + MinecraftClient.getInstance().textRenderer.getWidth(s));
        bottom = Math.max(bottom, y + 9);
    }

    private void load() {
        try (var in = Files.newInputStream(file)) {
            Properties p = new Properties();
            p.load(in);
            for (int i = 0; i < 8; i++) {
                px[i] = Integer.parseInt(p.getProperty("sx" + i, "" + px[i]));
                py[i] = Integer.parseInt(p.getProperty("ty" + i, "" + py[i]));
            }
            color = Math.floorMod(Integer.parseInt(p.getProperty("color", "0")), COLORS.length);
            thick = Math.max(1, Math.min(4, Integer.parseInt(p.getProperty("thick", "2"))));
            textColor = Math.floorMod(Integer.parseInt(p.getProperty("text", "4")), COLORS.length);
            for (String name : p.stringPropertyNames()) {
                if (!name.startsWith("eff.")) continue;
                String[] xy = p.getProperty(name).split(",");
                if (xy.length == 2) effPos.put(name.substring(4), new int[]{Integer.parseInt(xy[0]), Integer.parseInt(xy[1])});
            }
            for (int i = 0; i < on.length; i++) on[i] = Boolean.parseBoolean(p.getProperty("o" + i, "true"));
        } catch (IOException | NumberFormatException ignored) {
        }
    }

    private void save() {
        Properties p = new Properties();
        for (int i = 0; i < 8; i++) {
            p.setProperty("sx" + i, "" + px[i]);
            p.setProperty("ty" + i, "" + py[i]);
        }
        p.setProperty("color", "" + color);
        p.setProperty("text", "" + textColor);
        effPos.forEach((key, pos) -> p.setProperty("eff." + key, pos[0] + "," + pos[1]));
        p.setProperty("thick", "" + thick);
        for (int i = 0; i < on.length; i++) p.setProperty("o" + i, "" + on[i]);
        try (var out = Files.newOutputStream(file)) {
            p.store(out, "setmod");
        } catch (IOException ignored) {
        }
    }

    private class Menu extends Screen {
        private int dragging = -1;
        private String dragEffect;
        private double dx, dy;

        Menu() {
            super(Text.literal("setmod_by_Antoni_66"));
        }

        @Override
        protected void init() {
            for (int i = 0; i < NAMES.length; i++) {
                int n = i;
                addDrawableChild(ButtonWidget.builder(label(n), b -> {
                    on[n] = !on[n];
                    b.setMessage(label(n));
                }).dimensions(10, 4 + i * 20, 120, 18).build());
            }
            addDrawableChild(ButtonWidget.builder(Text.literal("Ramka: " + COLOR_NAMES[color]), b -> {
                color = (color + 1) % COLORS.length;
                b.setMessage(Text.literal("Ramka: " + COLOR_NAMES[color]));
            }).dimensions(10, 4 + NAMES.length * 20, 120, 18).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Grubosc: " + thick), b -> {
                thick = thick % 4 + 1;
                b.setMessage(Text.literal("Grubosc: " + thick));
            }).dimensions(10, 24 + NAMES.length * 20, 120, 18).build());
            addDrawableChild(ButtonWidget.builder(Text.literal("Napisy: " + COLOR_NAMES[textColor]), b -> {
                textColor = (textColor + 1) % COLORS.length;
                b.setMessage(Text.literal("Napisy: " + COLOR_NAMES[textColor]));
            }).dimensions(10, 44 + NAMES.length * 20, 120, 18).build());
        }

        private Text label(int i) {
            return Text.literal(NAMES[i] + ": " + (on[i] ? "TAK" : "NIE"));
        }

        @Override
        public void render(DrawContext context, int mouseX, int mouseY, float delta) {
            super.render(context, mouseX, mouseY, delta);
            if (client.player != null) SetMod.this.render(context, client.player, true);
        }

        @Override
        public boolean mouseClicked(Click click, boolean doubled) {
            if (super.mouseClicked(click, doubled)) return true;
            double mx = click.x(), my = click.y();
            for (var box : effBoxes.entrySet()) {
                int[] pos = box.getValue();
                if (mx >= pos[0] && mx <= pos[0] + 26 && my >= pos[1] && my <= pos[1] + 37) {
                    dragEffect = box.getKey();
                    dx = mx - pos[0];
                    dy = my - pos[1];
                    return true;
                }
            }
            for (int i = 6; i >= 0; i--) {
                if (w[i] > 0 && mx >= lx[i] - 6 && mx <= lx[i] + w[i] + 6 && my >= py[i] - 6 && my <= py[i] + h[i] + 6) {
                    dragging = i;
                    dx = mx - lx[i];
                    dy = my - py[i];
                    return true;
                }
            }
            return false;
        }

        @Override
        public boolean mouseDragged(Click click, double offsetX, double offsetY) {
            if (dragEffect != null) {
                effPos.put(dragEffect, new int[]{
                        Math.max(0, Math.min(width - 26, (int) (click.x() - dx))),
                        Math.max(0, Math.min(height - 37, (int) (click.y() - dy)))});
                return true;
            }
            if (dragging < 0) return super.mouseDragged(click, offsetX, offsetY);
            px[dragging] = Math.max(0, Math.min(width - 20, (int) (click.x() - dx)));
            py[dragging] = Math.max(0, Math.min(height - 10, (int) (click.y() - dy)));
            return true;
        }

        @Override
        public boolean mouseReleased(Click click) {
            dragging = -1;
            dragEffect = null;
            return super.mouseReleased(click);
        }

        @Override
        public void removed() {
            save();
        }

        @Override
        public boolean shouldPause() {
            return false;
        }
    }
}
