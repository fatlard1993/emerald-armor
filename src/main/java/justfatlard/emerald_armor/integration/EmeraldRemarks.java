package justfatlard.emerald_armor.integration;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import justfatlard.emerald_armor.Main;
import justfatlard.village_quests.api.DialogueRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a village says to somebody wearing its money.
 *
 * <p>Registered with Village Quests when that mod is present. The joke is
 * structural rather than written: that mod's whole argument is that standing is
 * not a currency and cannot be bought, and this mod lets a player put on two
 * hundred and sixteen emeralds. So the village looks at the most expensive
 * thing anyone has ever worn through it and is not moved, because the thing it
 * measures was never for sale. Nobody here is impressed and nobody is rude
 * about it either. They are tradespeople looking at a material.
 *
 * <p>The numbers are the mods' own. A full set is twenty-four emerald blocks,
 * which is two hundred and sixteen emeralds, for exactly the twenty points of
 * protection diamond gives. What it actually buys is enchantability of twenty
 * against diamond's ten, which is the armorer's and the toolsmith's point and
 * the only honest defence of the stuff.
 *
 * <p>Emerald tools are reached by registry id rather than by compiling against
 * them: one optional mod noticing another is not worth a second soft
 * dependency, and the same trick is how useful-hoe reaches the emerald hoe.
 *
 * <p>This class must only be touched behind a mod-loaded check. It refers to
 * Village Quests types directly, so loading it without that mod present throws.
 */
public final class EmeraldRemarks {
	private EmeraldRemarks() {}

	private static final org.slf4j.Logger LOGGER = org.slf4j.LoggerFactory.getLogger(Main.MOD_ID);

	private static final String TOOLS_MOD = "emerald-tools-justfatlard";

	/** Sometimes. A village that says this every single time is a village with one joke. */
	private static final double REMARK_CHANCE = 0.3;

	private static final EquipmentSlot[] WORN = {
		EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private static boolean isOurArmor(ItemStack stack) {
		return stack.is(Main.EMERALD_HELMET) || stack.is(Main.EMERALD_CHESTPLATE)
			|| stack.is(Main.EMERALD_LEGGINGS) || stack.is(Main.EMERALD_BOOTS);
	}

	/** Anything out of the tools mod, by id, since it may not be installed at all. */
	private static boolean isTheirTool(ItemStack stack) {
		Item item = stack.getItem();
		Identifier id = BuiltInRegistries.ITEM.getKey(item);
		return id != null && id.getNamespace().equals(TOOLS_MOD);
	}

	/** How much of it they have on, and whether any of it is a tool. */
	private record Worn(int pieces, boolean tool) {
		boolean any() {
			return pieces > 0 || tool;
		}

		boolean fullSet() {
			return pieces >= 4;
		}
	}

	private static Worn worn(ServerPlayer player) {
		int pieces = 0;
		for (EquipmentSlot slot : WORN) {
			if (isOurArmor(player.getItemBySlot(slot))) pieces++;
		}

		boolean tool = isTheirTool(player.getMainHandItem()) || isTheirTool(player.getOffhandItem());
		return new Worn(pieces, tool);
	}

	private record Node(String text, String walkAway, List<Branch> branches) {}

	private record Branch(String label, Node node) {}

	/** What the villager opens with, built from how much of it is actually on. */
	private interface Opening {
		Node build(Worn worn);
	}

	private record Topic(String id, int minReputation, boolean needsTool, String question, Opening opening) {}

	private static Node close(String text, String walkAway) {
		return new Node(text, walkAway, List.of());
	}

	private static Node node(String text, String walkAway, Branch... branches) {
		return new Node(text, walkAway, List.of(branches));
	}

	private static Branch then(String label, Node node) {
		return new Branch(label, node);
	}

	/** "the whole set", or "that helmet", because the specific thing is the funnier thing. */
	private static String much(Worn worn) {
		if (worn.fullSet()) return "a full set of it";
		if (worn.pieces() > 1) return "what you've got on";
		if (worn.pieces() == 1) return "that piece";
		return "that tool";
	}

	public static void register() {
		topics("armorer", List.of(
			new Topic("ea_protection", 0, false, "Is emerald armor any good?", worn ->
				node("It stops exactly as much damage as diamond armor does. People ask me that a lot. So " + much(worn) + " protects you just as well as diamond would.",
					"Good to know.",
					then("Then why would anyone make it?",
						close("Because it's much better for enchanting than diamond, so you get better enchantments from the "
							+ "table. If you're going to enchant it, it's worth making. If you're not, diamond does "
							+ "the same job.",
							"I'll enchant it, then.")),
					then("It lasts longer, at least.",
						close("Only a little longer. You'd hardly notice the difference.",
							"A hair, then.")))),

			new Topic("ea_cost", 20, false, "Do you know what emerald armor costs?", worn ->
				node("A full set takes 24 blocks of emerald, which is 216 emeralds. I worked it out the first time I saw "
					+ "somebody wearing it.",
					"That's about right.",
					then("Do you think it's worth it?",
						close("It's too expensive for me, because I work with iron. But it's very well made, and it takes "
							+ "enchantments well.",
							"Thank you."))))));

		topics("toolsmith", List.of(
			new Topic("ea_tool", 0, true, "Have you seen an emerald tool before?", worn ->
				node("I've seen a few. They're as fast as diamond ones and hit just as hard, and they last a bit longer.",
					"It works well.",
					then("So is it worth making?",
						close("Yes, if you enchant it. You get better enchantments on emerald than on diamond. If you don't, a "
							+ "diamond one is nearly as good and costs less.",
							"I'll enchant it, then."))))));

		topics("cleric", List.of(
			new Topic("ea_wearing", 15, false, "Is it wrong to wear emeralds?", worn ->
				node("Not at all. You came by them honestly, I hope! It's very green, and it suits you. A lot of people here "
					+ "have never owned that many emeralds.",
					"I came by them honestly.",
					then("Nobody here seems impressed by it.",
						close("We like you for how you treat us, not for what you wear. If you took " + much(worn) + " off, I'd think just as well of you.",
							"That's kind of you."))))));

		LOGGER.info("Registered emerald remarks with Village Quests");

		topics("farmer", List.of(
			new Topic("ea_plain", 0, false, "Do you like my armor?", worn ->
				node("It's very shiny! I can see you coming from the other side of the field.",
					"Thank you.",
					then("Would you wear it?",
						close("Not for farming. I'd be frightened of losing it. And if you jumped on my crops in " + much(worn) + ", you'd still squash them.",
							"I'll stay off the crops."))))));
	}

	/**
	 * One profession's remarks, offered only while the player actually has some
	 * of it on, and only sometimes even then.
	 */
	private static void topics(String profession, List<Topic> topics) {
		for (Topic topic : topics) {
			DialogueRegistry.registerRichDialogueHandler(topic.id(), (villager, player, id) -> {
				Worn seen = worn(player);
				// Taken off between the screen opening and the click, which is a
				// thing people do, and there is nothing to talk about now.
				if (!seen.any()) {
					return DialogueRegistry.Reply.of("Oh, you've taken the emerald off. Never mind.")
						.walkAway("Never mind.");
				}
				return reply(topic.opening().build(seen));
			});
		}

		DialogueRegistry.registerProfessionDialogue(profession, (villager, player, reputation) -> {
			ThreadLocalRandom rng = ThreadLocalRandom.current();
			if (rng.nextDouble() >= REMARK_CHANCE) return List.of();

			Worn seen = worn(player);
			if (!seen.any()) return List.of();

			List<Topic> fitting = new ArrayList<>();
			for (Topic topic : topics) {
				if (reputation < topic.minReputation()) continue;
				// The toolsmith's remark is about the thing in your hand, so it needs
				// one there; everything else is about what you have on.
				if (topic.needsTool() && !seen.tool()) continue;
				if (!topic.needsTool() && seen.pieces() == 0) continue;
				fitting.add(topic);
			}
			if (fitting.isEmpty()) return List.of();

			Topic picked = fitting.get(rng.nextInt(fitting.size()));
			return List.of(new DialogueRegistry.DialogueOption(picked.id(),
				Component.literal(picked.question()), picked.minReputation(), Integer.MAX_VALUE));
		});
	}

	private static DialogueRegistry.Reply reply(Node node) {
		DialogueRegistry.Reply reply = DialogueRegistry.Reply.of(node.text());
		if (node.walkAway() != null) reply.walkAway(node.walkAway());
		for (Branch branch : node.branches()) {
			reply.option(branch.label(), (villager, player, id) -> reply(branch.node()));
		}
		return reply;
	}
}
