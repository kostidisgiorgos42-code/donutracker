package dev.giorgos.donuttracker;

import com.google.gson.Gson;
import net.fabricmc.loader.api.FabricLoader;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;

public class Store {
    public static class Entry {
        String name;
        double qty, buy, now;
        boolean sold;
        double profit() { return (now - buy) * qty; }
    }
    static class Data { List<Entry> entries = new ArrayList<>(); }

    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("donuttracker.json");
    private static final Gson GSON = new Gson();
    static Data data = new Data();

    static void load() {
        if (!Files.exists(FILE)) return;
        try {
            Data d = GSON.fromJson(Files.readString(FILE), Data.class);
            if (d != null) data = d;
        } catch (Exception e) {
            // keep a copy of a broken file so the next save doesn't wipe it
            try { Files.copy(FILE, FILE.resolveSibling("donuttracker.broken.json"), StandardCopyOption.REPLACE_EXISTING); }
            catch (IOException ignored) {}
        }
    }

    static void save() {
        try { Files.writeString(FILE, GSON.toJson(data)); }
        catch (IOException e) { e.printStackTrace(); }
    }

    /** Accepts 1500, 1.5k, 2m, 1b, $3,000 */
    static double parse(String s) {
        s = s.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("$", "");
        double mult = 1;
        if (s.endsWith("k")) mult = 1e3;
        else if (s.endsWith("m")) mult = 1e6;
        else if (s.endsWith("b")) mult = 1e9;
        if (mult > 1) s = s.substring(0, s.length() - 1);
        double v = Double.parseDouble(s) * mult;
        if (!Double.isFinite(v) || v < 0) throw new NumberFormatException();
        return v;
    }

    static String money(double v) {
        String sign = v < 0 ? "-" : "";
        double a = Math.abs(v);
        String[] units = {"", "K", "M", "B", "T"};
        int i = 0;
        while (a >= 1000 && i < units.length - 1) { a /= 1000; i++; }
        String n = String.format(Locale.ROOT, "%.2f", a).replaceAll("\\.?0+$", "");
        return sign + "$" + n + units[i];
    }
}
