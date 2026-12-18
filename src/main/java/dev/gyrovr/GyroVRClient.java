package dev.gyrovr;

import dev.gyrovr.mixin.ScreenAccessor;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.gui.screen.option.GameOptionsScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import net.fabricmc.loader.api.FabricLoader;

public final class GyroVRClient implements ClientModInitializer {
    private static KeyBinding toggleKey;
    private static final Path CONFIG = FabricLoader.getInstance().getConfigDir().resolve("gyrovr.json");

    @Override
    public void onInitializeClient() {
        readSettings();

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gyrovr.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "category.gyrovr"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                boolean enabled = SplitScreenRenderer.toggle();
                saveSettings();
                if (client.player != null) {
                    client.player.sendMessage(
                            Text.literal("GyroVR multi-view: " + (enabled ? "ON" : "OFF")),
                            true
                    );
                }
            }
        });

        ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
            if (!(screen instanceof GameOptionsScreen)) return;

            int x = scaledWidth / 2 - 100;
            int y = scaledHeight - 52;

            ButtonWidget toggleButton = ButtonWidget.builder(
                    settingLabel(),
                    widget -> {
                        SplitScreenRenderer.toggle();
                        saveSettings();
                        widget.setMessage(settingLabel());
                    }
            ).dimensions(x, y - 24, 200, 20).build();

            ButtonWidget sizeButton = ButtonWidget.builder(
                    sizeLabel(),
                    widget -> {
                        SplitScreenRenderer.cycleSize();
                        saveSettings();
                        widget.setMessage(sizeLabel());
                    }
            ).dimensions(x, y, 200, 20).build();

            ((ScreenAccessor) screen).gyrovr$addDrawableChild(toggleButton);
            ((ScreenAccessor) screen).gyrovr$addDrawableChild(sizeButton);
        });
    }

    private static Text settingLabel() {
        return Text.translatable("gui.gyrovr.multiview",
                SplitScreenRenderer.isEnabled()
                        ? Text.translatable("options.on")
                        : Text.translatable("options.off"));
    }

    private static Text sizeLabel() {
        return Text.literal("VR panel size: " + SplitScreenRenderer.getSizePercent() + "%");
    }

    private static void readSettings() {
        try {
            if (!Files.exists(CONFIG)) return;
            String json = Files.readString(CONFIG);
            SplitScreenRenderer.setEnabled(json.contains("\"multiView\": true"));
            java.util.regex.Matcher matcher =
                    java.util.regex.Pattern.compile("\"sizeLevel\"\\s*:\\s*(\\d+)").matcher(json);
            if (matcher.find()) {
                SplitScreenRenderer.setSizeLevel(Integer.parseInt(matcher.group(1)));
            }
        } catch (Exception ignored) {
            // Keep default settings if the config is missing or invalid.
        }
    }

    private static void saveSettings() {
        try {
            Files.createDirectories(CONFIG.getParent());
            Files.writeString(CONFIG, "{\n  \"multiView\": " + SplitScreenRenderer.isEnabled()
                    + ",\n  \"sizeLevel\": " + SplitScreenRenderer.getSizeLevel() + "\n}\n");
        } catch (IOException ignored) {
            // The current session still works if the setting cannot be saved.
        }
    }
}
