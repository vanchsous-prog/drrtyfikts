package emberfx;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

public class MenuScreen extends Screen {
    private static final String[] TABS = {"Render", "Display", "World", "Themes", "Extras"};
    private static int tab = 0;

    private record Setting(String name, Supplier<String> value, java.util.function.IntConsumer change) {}
    private record Row(String label, String info, Supplier<Object> value, Runnable click, List<Setting> settings) {}
    private final List<Row> rows = new ArrayList<>();
    private Row opened;

    public MenuScreen() { super(Text.literal("EmberFX")); }

    private void add(String label, String info, Supplier<Object> value, Runnable click, Setting... settings) {
        rows.add(new Row(label, info, value, click, List.of(settings)));
    }

    private static int wrap(int v, int min, int max) { return v > max ? min : v < min ? max : v; }

    private static Setting num(String name, java.util.function.IntSupplier get, java.util.function.IntConsumer set,
            int min, int max, int step) {
        return new Setting(name, () -> "" + get.getAsInt(), d -> set.accept(wrap(get.getAsInt() + d * step, min, max)));
    }

    private static Setting type(java.util.function.IntSupplier get, java.util.function.IntConsumer set) {
        String[] names = {"огонь", "искры", "душа"};
        return new Setting("Вид", () -> names[get.getAsInt()], d -> set.accept(wrap(get.getAsInt() + d, 0, 2)));
    }

    @Override
    protected void init() {
        rows.clear();
        opened = null;
        switch (tab) {
            case 0 -> {
                add("Атмосфера", "Огненный дождь", () -> EmberFX.enabled, () -> EmberFX.enabled ^= true,
                    num("Густота", () -> EmberFX.density, v -> EmberFX.density = v, 5, 60, 5),
                    num("Длина полос", () -> EmberFX.length, v -> EmberFX.length = v, 2, 16, 2),
                    num("Скорость", () -> EmberFX.fall, v -> EmberFX.fall = v, 2, 16, 2),
                    num("Наклон", () -> EmberFX.slant, v -> EmberFX.slant = v, 0, 6, 1));
                add("Искры", "Вспышка после гибели", () -> EmberFX.sparks, () -> EmberFX.sparks ^= true,
                    num("Количество", () -> EmberFX.sparkCount, v -> EmberFX.sparkCount = v, 20, 120, 20));
                add("След", "За персонажем", () -> EmberFX.trail, () -> EmberFX.trail ^= true,
                    type(() -> EmberFX.trailType, v -> EmberFX.trailType = v));
                add("Круг прыжка", "Кольцо при прыжке", () -> EmberFX.jumpCircle, () -> EmberFX.jumpCircle ^= true,
                    type(() -> EmberFX.ringType, v -> EmberFX.ringType = v),
                    num("Размер", () -> EmberFX.ringSize, v -> EmberFX.ringSize = v, 4, 24, 4));
                add("Эффект удара", "Частицы при ударе", () -> EmberFX.hitFx, () -> EmberFX.hitFx ^= true,
                    type(() -> EmberFX.hitType, v -> EmberFX.hitType = v),
                    num("Количество", () -> EmberFX.hitCount, v -> EmberFX.hitCount = v, 10, 60, 10));
            }
            case 1 -> {
                add("Информация", "FPS, пинг, координаты", () -> EmberFX.hud, () -> EmberFX.hud ^= true);
                add("Клавиши", "Нажатые кнопки", () -> EmberFX.keys, () -> EmberFX.keys ^= true);
                add("Эффекты", "Зелья и таймеры", () -> EmberFX.effects, () -> EmberFX.effects ^= true);
            }
            case 2 -> add("FullBright", "Видно в темноте", () -> EmberFX.fullBright, () -> EmberFX.fullBright ^= true);
            case 4 -> {
                add("Нимб", "Кольцо над головой", () -> EmberFX.halo, () -> EmberFX.halo ^= true);
                add("Шляпа", "Конус на голове", () -> EmberFX.hat, () -> EmberFX.hat ^= true);
                add("Крылья", "За спиной", () -> EmberFX.wings, () -> EmberFX.wings ^= true);
            }
            default -> {
                String[] names = {"Магма", "Лёд", "Яд"};
                for (int i = 0; i < names.length; i++) {
                    final int id = i;
                    add(names[i], "Цвет меню", () -> EmberFX.theme == id, () -> EmberFX.theme = id);
                }
            }
        }
    }

    private int left() { return width / 2 - 205; }
    private int top() { return height / 2 - 100; }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        int x = left(), y = top(), accent = EmberFX.accent();
        ctx.fill(x, y, x + 410, y + 200, 0xF0120D0C);
        ctx.fill(x, y, x + 410, y + 2, accent);
        ctx.fill(x, y + 2, x + 100, y + 200, 0xFF1B1412);
        ctx.drawTextWithShadow(textRenderer, "EmberFX", x + 12, y + 14, accent);
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 36 + i * 22;
            if (i == tab) {
                ctx.fill(x + 6, ty, x + 94, ty + 18, 0xFF2E211C);
                ctx.fill(x + 6, ty, x + 8, ty + 18, accent);
            }
            ctx.drawTextWithShadow(textRenderer, TABS[i], x + 14, ty + 5, i == tab ? 0xFFFFFFFF : 0xFF9A8C86);
        }
        ctx.drawTextWithShadow(textRenderer, TABS[tab], x + 112, y + 14, 0xFFFFFFFF);
        if (opened != null) {
            ctx.drawTextWithShadow(textRenderer, "Настройки: " + opened.label(), x + 262, y + 36, accent);
            for (int i = 0; i < opened.settings().size(); i++) {
                Setting st = opened.settings().get(i);
                int sy = y + 52 + i * 24;
                ctx.fill(x + 262, sy, x + 402, sy + 21, 0xFF2A1F1B);
                ctx.drawTextWithShadow(textRenderer, st.name(), x + 268, sy + 7, 0xFFE8DDD8);
                String val = st.value().get();
                ctx.drawTextWithShadow(textRenderer, val, x + 396 - textRenderer.getWidth(val), sy + 7, accent);
            }
            ctx.drawTextWithShadow(textRenderer, "ЛКМ +   ПКМ -", x + 262, y + 182, 0xFF8A7C76);
        }
        for (int i = 0; i < rows.size(); i++) {
            Row r = rows.get(i);
            int cx = cardX(i), ry = cardY(i);
            ctx.fill(cx + 1, ry, cx + 147, ry + 30, r == opened || over(i, mx, my) ? 0xFF2E211C : 0xFF1F1715);
            ctx.fill(cx, ry + 1, cx + 148, ry + 29, r == opened || over(i, mx, my) ? 0xFF2E211C : 0xFF1F1715);
            ctx.drawTextWithShadow(textRenderer, r.label() + (r.settings().isEmpty() ? "" : "  ›"), cx + 8, ry + 5, 0xFFE8DDD8);
            ctx.drawText(textRenderer, r.info(), cx + 8, ry + 18, 0xFF8A7C76, false);
            Object v = r.value().get();
            if (v instanceof Boolean on) {
                ctx.fill(cx + 116, ry + 9, cx + 140, ry + 20, on ? accent : 0xFF4A3E39);
                int knob = on ? cx + 130 : cx + 118;
                ctx.fill(knob, ry + 11, knob + 8, ry + 18, 0xFFFFFFFF);
            } else {
                String s = v.toString();
                ctx.drawTextWithShadow(textRenderer, s, cx + 140 - textRenderer.getWidth(s), ry + 11, accent);
            }
        }
    }

    private int cardX(int i) { return left() + 106; }
    private int cardY(int i) { return top() + 36 + i * 32; }

    private boolean over(int i, double mx, double my) {
        return mx >= cardX(i) && mx < cardX(i) + 148 && my >= cardY(i) && my < cardY(i) + 30;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        double mx = click.x(), my = click.y();
        int x = left(), y = top(), b = click.button();
        for (int i = 0; i < TABS.length; i++) {
            int ty = y + 36 + i * 22;
            if (b == 0 && mx >= x + 6 && mx < x + 94 && my >= ty && my < ty + 18) {
                tab = i;
                init();
                return true;
            }
        }
        for (int i = 0; i < rows.size(); i++)
            if (over(i, mx, my)) {
                Row r = rows.get(i);
                if (b == 0) r.click().run();
                else if (b == 1) opened = opened == r || r.settings().isEmpty() ? null : r;
                return true;
            }
        if (opened != null && (b == 0 || b == 1))
            for (int i = 0; i < opened.settings().size(); i++) {
                int sy = y + 52 + i * 24;
                if (mx >= x + 262 && mx < x + 402 && my >= sy && my < sy + 21) {
                    opened.settings().get(i).change().accept(b == 0 ? 1 : -1);
                    return true;
                }
            }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean shouldPause() { return false; }
}
