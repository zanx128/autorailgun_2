package com.autorailgun;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BowItem;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Auto Railgun (client side only).
 *
 * Hold right click with a normal bow. When the bow reaches full draw the mod releases it
 * (like you letting go of the button), and because you are still holding right click the
 * game starts drawing again by itself. Result: one full-power arrow every ~1 second
 * without clicking.
 *
 * It only sends the same packets a real player would, so it works on any server, but
 * some servers ban macros / auto-clickers: check the server rules.
 *
 * Toggle on/off in game with the client command  /autobow
 */
public class AutoRailgunClient implements ClientModInitializer {
	public static final String MOD_ID = "autorailgun";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	/** Bow draw time (ticks) before the mod releases. 20 = full power (1 arrow/sec).
	 *  Lower (e.g. 10) = faster but weaker arrows. */
	public static final int RELEASE_AT_TICKS = 20;

	private static boolean enabled = true;

	@Override
	public void onInitializeClient() {
		ClientTickEvents.END_CLIENT_TICK.register(AutoRailgunClient::onTick);

		ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
				dispatcher.register(ClientCommandManager.literal("autobow").executes(context -> {
					enabled = !enabled;
					context.getSource().sendFeedback(Component.literal(
							"Auto Railgun: " + (enabled ? "ON" : "OFF")));
					return 1;
				})));

		LOGGER.info("[Auto Railgun] Loaded! Hold right click with a bow. Toggle with /autobow");
	}

	private static void onTick(Minecraft mc) {
		if (!enabled) return;
		LocalPlayer player = mc.player;
		if (player == null || mc.gameMode == null || mc.screen != null) return;

		// only while you are physically holding right click
		if (!mc.options.keyUse.isDown()) return;
		if (!player.isUsingItem()) return;
		if (!(player.getUseItem().getItem() instanceof BowItem)) return;

		if (player.getTicksUsingItem() >= RELEASE_AT_TICKS) {
			mc.gameMode.releaseUsingItem(player);
			// keyUse is still held, so the game starts drawing the bow again on its own
		}
	}
}
