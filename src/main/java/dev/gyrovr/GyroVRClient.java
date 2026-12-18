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
        SplitScreenRenderer.setEnabled(readSetting());

        toggleKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.gyrovr.toggle",
                InputUtil.Type.KEYSYM,
                GLFW.GLFW_KEY_V,
                "category.gyrovr"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleKey.wasPressed()) {
                boolean enabled = SplitScreenRenderer.toggle();
                saveSetting(enabled);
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
            ButtonWidget button = ButtonWidget.builder(
                    settingLabel(),
                    widget -> {
                        boolean enabled = SplitScreenRenderer.toggle();
                        saveSetting(enabled);
                        widget.setMessage(settingLabel());
                    }
            ).dimensions(x, y, 200, 20).build();

            ((ScreenAccessor) screen).gyrovr$addDrawableChild(button);
        });
    }

    private static Text settingLabel() {
        return Text.translatable("gui.gyrovr.multiview",
                SplitScreenRenderer.isEnabled()
                        ? Text.translatable("options.on")
                        : Text.translatable("options.off"));
    }

    private static boolean readSetting() {
        try {
            if (!Files.exists(CONFIG)) return false;
            String json = Files.readString(CONFIG);
            return json.contains("\"multiView\": true");
        } catch (IOException ignored) {
            return false;
        }
    }

    private static void saveSetting(boolean enabled) {
        try {
            Files.createDirectories(CONFIG.getParent());
            Files.writeString(CONFIG, "{\n  \"multiView\": " + enabled + "\n}\n");
        } catch (IOException ignored) {
            // The current session still works if the setting cannot be saved.
        }
    }
}
