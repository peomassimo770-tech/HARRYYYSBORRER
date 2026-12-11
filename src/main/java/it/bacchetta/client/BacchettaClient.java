package it.bacchetta.client;

import it.bacchetta.BacchettaMod;
import it.bacchetta.item.WandItem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class BacchettaClient implements ClientModInitializer {
    private static KeyBinding menuKey;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(BacchettaMod.SPELL, SpellRenderer::new);

        menuKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.bacchetta.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G, "category.bacchetta"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (menuKey.wasPressed()) {
                if (client.player != null && WandItem.findWand(client.player) != null) {
                    client.setScreen(new SpellMenuScreen());
                }
            }
        });
    }
}
