package justfatlard.emerald_armor.gametest;

import justfatlard.emerald_armor.Main;
import justfatlard.pandorical.gametest.CreativePlacing;
import justfatlard.pandorical.gametest.Smoke;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;

/**
 * The emerald armour ranks above diamond and below netherite, so it sits straight after the
 * diamond set in Combat.
 */
public final class CreativeTabPlacing implements FabricClientGameTest {
	private static final String MOD_ID = "emerald-armor-justfatlard";

	@Override
	public void runTest(ClientGameTestContext context) {
		Smoke.run(context, MOD_ID, session -> CreativePlacing.check(session, MOD_ID)
			.after(CreativeModeTabs.COMBAT, Items.DIAMOND_BOOTS, Main.EMERALD_HELMET, Main.EMERALD_CHESTPLATE, Main.EMERALD_LEGGINGS, Main.EMERALD_BOOTS)
			.verify());
		System.out.println("[emerald-armor test] PASSED CreativeTabPlacing");
	}
}
