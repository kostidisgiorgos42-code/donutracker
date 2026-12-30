package dev.giorgos.donuttracker;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class TrackerScreen extends Screen {
    private static final int W = 300, ROWS = 5;
    private final String[] values = {"", "", "", ""}; // item, qty, buy, now
    private Store.Entry selected;
    private int page;
    private String error = "";

    public TrackerScreen() { super(Component.literal("Donut Investment Tracker")); }

    @Override
    protected void init() {
        int x = (width - W) / 2;
        String[] hints = {"Item", "Qty", "Buy each", "Now each"};
        int[] widths = {120, 54, 57, 57};
        int fx = x;
        for (int i = 0; i < 4; i++) {
            final int n = i;
            EditBox box = new EditBox(font, fx, 40, widths[i], 18, Component.literal(hints[i]));
            box.setHint(Component.literal(hints[i]));
            box.setValue(values[i]);
            box.setResponder(s -> values[n] = s);
            addRenderableWidget(box);
            fx += widths[i] + 4;
        }

        button("Add", x, 62, 72, () -> apply(new Store.Entry()));
        button("Update", x + 76, 62, 72, () -> { if (need()) apply(selected); });
        button("Mark sold", x + 152, 62, 72, () -> {
            if (need() && apply(selected)) { selected.sold = true; Store.save(); clear(); }
        });
        button("Delete", x + 228, 62, 72, () -> {
            if (need()) { Store.data.entries.remove(selected); Store.save(); clear(); }
        });

        var list = Store.data.entries;
        int pages = Math.max(1, (list.size() + ROWS - 1) / ROWS);
        page = Math.min(page, pages - 1);
        for (int i = 0; i < ROWS && page * ROWS + i < list.size(); i++) {
            Store.Entry e = list.get(page * ROWS + i);
            String label = (e == selected ? "> " : "") + (e.sold ? "[SOLD] " : "") + e.name
                    + " x" + Store.money(e.qty).replace("$", "")
                    + "  " + (e.profit() >= 0 ? "§a+" : "§c") + Store.money(e.profit());
            button(label, x, 90 + i * 22, W, () -> {
                selected = e;
                values[0] = e.name;
                values[1] = plain(e.qty);
                values[2] = plain(e.buy);
                values[3] = plain(e.now);
                rebuildWidgets();
            });
        }
        button("<", x, 202, 20, () -> { page = Math.max(0, page - 1); rebuildWidgets(); });
        button(">", x + W - 20, 202, 20, () -> { page = Math.min(pages - 1, page + 1); rebuildWidgets(); });
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> action.run())
                .bounds(x, y, w, 20).build());
    }

    private static String plain(double v) {
        return new java.math.BigDecimal(Double.toString(v)).stripTrailingZeros().toPlainString();
    }

    private boolean need() {
        if (selected == null) error = "Click an entry first";
        return selected != null;
    }

    private boolean apply(Store.Entry e) {
        try {
            if (values[0].isBlank()) throw new NumberFormatException();
            double qty = Store.parse(values[1]);
            double buy = Store.parse(values[2]);
            double now = values[3].isBlank() ? buy : Store.parse(values[3]);
            e.name = values[0].trim();
            e.qty = qty;
            e.buy = buy;
            e.now = now;
        } catch (NumberFormatException ex) {
            error = "Need item, qty and buy price (500, 2k, 1.5m)";
            return false;
        }
        if (!Store.data.entries.contains(e)) Store.data.entries.add(e);
        Store.save();
        error = "";
        if (e != selected) clear(); else rebuildWidgets();
        return true;
    }

    private void clear() {
        selected = null;
        error = "";
        java.util.Arrays.fill(values, "");
        rebuildWidgets();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        super.extractRenderState(g, mouseX, mouseY, delta);
        double invested = 0, open = 0, realized = 0;
        for (Store.Entry e : Store.data.entries) {
            if (e.sold) realized += e.profit();
            else { invested += e.buy * e.qty; open += e.profit(); }
        }
        g.centeredText(font, title, width / 2, 10, 0xFFFFAA00);
        g.centeredText(font, "Invested " + Store.money(invested) + " | Open P/L " + Store.money(open)
                + " | Sold P/L " + Store.money(realized), width / 2, 25, 0xFFFFFFFF);
        g.centeredText(font, error.isEmpty() ? "Page " + (page + 1) : error, width / 2, 208,
                error.isEmpty() ? 0xFFAAAAAA : 0xFFFF5555);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
