package nl.fpshub;

import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class HubScreen extends Screen {
    private static final String[] TITLES = {"Render", "HUD", "Game"};
    private static final String[][] ITEMS = {
            {"Itemgrootte", "Crosshair", "CPvP effecten", "Motion blur", "Shaders"},
            {"HUD editor", "Totem teller"},
            {"Video / FPS", "Toetsen", "Alle mods"}};
    private static final String[] THEMES = {"Pink", "Blauw", "Paars", "Groen"};
    private static final int[] COLORS = {0xFFF077D8, 0xFF38C8FF, 0xFFA97BFF, 0xFF5BE89A};
    private static final int W = 100, GAP = 8, ROW = 22;
    private static int theme = 0;
    private String message = "";

    public HubScreen() {
        super(Component.literal("ttzyrso hub"));
    }

    private int left() { return width / 2 - (3 * W + 2 * GAP) / 2; }
    private int top() { return height / 2 - 70; }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int accent = COLORS[theme];
        g.drawCenteredString(font, "ttzyrso  |  " + minecraft.getFps() + " FPS", width / 2, top() - 16, accent);
        for (int c = 0; c < TITLES.length; c++) {
            int x = left() + c * (W + GAP);
            panel(g, x, top(), W, 26 + 5 * ROW + 4);
            g.drawCenteredString(font, TITLES[c], x + W / 2, top() + 9, 0xFFFFFFFF);
            g.fill(x + 8, top() + 21, x + W - 8, top() + 22, accent);
            for (int r = 0; r < ITEMS[c].length; r++) {
                int y = top() + 26 + r * ROW;
                boolean hover = inside(mouseX, mouseY, x + 4, y, W - 8, ROW - 2);
                g.fill(x + 4, y, x + W - 4, y + ROW - 2, hover ? 0xFF2E2440 : 0xFF1D1828);
                g.drawCenteredString(font, ITEMS[c][r], x + W / 2, y + 6, hover ? accent : 0xFFB8B0C8);
            }
        }
        int tx = width - 74, ty = height - 74;
        panel(g, tx, ty, 68, 68);
        for (int i = 0; i < THEMES.length; i++) {
            int y = ty + 6 + i * 15;
            g.fill(tx + 6, y, tx + 15, y + 9, COLORS[i]);
            g.drawString(font, THEMES[i], tx + 20, y + 1, i == theme ? accent : 0xFFFFFFFF);
        }
        g.drawCenteredString(font, message, width / 2, top() + 148, 0xFFFF7777);
        super.render(g, mouseX, mouseY, delta);
    }

    /** Dark panel with cut corners. */
    private void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x + 2, y, x + w - 2, y + h, 0xE6120F1A);
        g.fill(x, y + 2, x + 2, y + h - 2, 0xE6120F1A);
        g.fill(x + w - 2, y + 2, x + w, y + h - 2, 0xE6120F1A);
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == 0) {
            for (int c = 0; c < ITEMS.length; c++) {
                for (int r = 0; r < ITEMS[c].length; r++) {
                    if (inside(event.x(), event.y(), left() + c * (W + GAP) + 4, top() + 26 + r * ROW, W - 8, ROW - 2)) {
                        open(ITEMS[c][r]);
                        return true;
                    }
                }
            }
            for (int i = 0; i < THEMES.length; i++) {
                if (inside(event.x(), event.y(), width - 74, height - 68 + i * 15, 68, 15)) {
                    theme = i;
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    private void open(String item) {
        switch (item) {
            case "Itemgrootte" -> openConfig("viewmodel");
            case "Crosshair" -> openConfig("crosshair");
            case "CPvP effecten" -> openConfig("cpvp", "wtzo");
            case "Motion blur" -> openConfig("motionblur");
            case "Shaders" -> openConfig("iris");
            case "HUD editor" -> openConfig("tenite");
            case "Totem teller" -> openConfig("totemhud");
            case "Video / FPS" -> minecraft.setScreen(new VideoSettingsScreen(this, minecraft, minecraft.options));
            case "Toetsen" -> minecraft.setScreen(new KeyBindsScreen(this, minecraft.options));
            default -> openModList();
        }
    }

    /** Opens the Mod Menu settings screen of the first mod whose id or name contains one of the words. */
    private void openConfig(String... words) {
        try {
            Class<?> modMenu = Class.forName("com.terraformersmc.modmenu.ModMenu");
            for (ModContainer mod : FabricLoader.getInstance().getAllMods()) {
                String id = mod.getMetadata().getId();
                if (!matches(id + "|" + mod.getMetadata().getName(), words)) continue;
                Object screen = modMenu.getMethod("getConfigScreen", String.class, Screen.class).invoke(null, id, this);
                if (screen != null) {
                    minecraft.setScreen((Screen) screen);
                    return;
                }
            }
            openModList();
        } catch (ReflectiveOperationException e) {
            message = "Mod Menu niet gevonden.";
        }
    }

    private static boolean matches(String text, String[] words) {
        String plain = text.toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z|]", "");
        for (String word : words) {
            if (plain.contains(word)) return true;
        }
        return false;
    }

    private void openModList() {
        try {
            Class<?> api = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi");
            minecraft.setScreen((Screen) api.getMethod("createModsScreen", Screen.class).invoke(null, this));
        } catch (ReflectiveOperationException e) {
            message = "Mod Menu niet gevonden.";
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
